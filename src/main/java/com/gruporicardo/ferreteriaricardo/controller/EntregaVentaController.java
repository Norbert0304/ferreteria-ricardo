package com.gruporicardo.ferreteriaricardo.controller;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.gruporicardo.ferreteriaricardo.model.Kardex;
import com.gruporicardo.ferreteriaricardo.model.Pedido;
import com.gruporicardo.ferreteriaricardo.model.PedidoDetalle;
import com.gruporicardo.ferreteriaricardo.model.Producto;
import com.gruporicardo.ferreteriaricardo.repository.KardexRepository;
import com.gruporicardo.ferreteriaricardo.repository.PagoRepository;
import com.gruporicardo.ferreteriaricardo.repository.PedidoRepository;
import com.gruporicardo.ferreteriaricardo.repository.ProductoRepository;

import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/ventas/entregas")
public class EntregaVentaController {
    private final PedidoRepository pedidoRepository;
    private final PagoRepository pagoRepository;
    private final ProductoRepository productoRepository;
    private final KardexRepository kardexRepository;

    public EntregaVentaController(PedidoRepository pedidoRepository, PagoRepository pagoRepository,
            ProductoRepository productoRepository, KardexRepository kardexRepository) {
        this.pedidoRepository = pedidoRepository;
        this.pagoRepository = pagoRepository;
        this.productoRepository = productoRepository;
        this.kardexRepository = kardexRepository;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public String listar(Model model) {
        model.addAttribute("pedidos", pedidoRepository.findAll().stream()
                .filter(pedido -> pedido != null && pedido.isRequiereEntrega()).toList());
        model.addAttribute("pagos", pagoRepository.findAll().stream()
                .map(pago -> pago.getPedido().getIdpedido()).collect(java.util.stream.Collectors.toSet()));
        return "pedidos/entregas";
    }

    @PostMapping("/preparar")
    @Transactional
    public String preparar(@RequestParam Integer idpedido, RedirectAttributes redirectAttributes) {
        Optional<Pedido> entrega = buscarEntregaActiva(idpedido, redirectAttributes);
        if (entrega.isEmpty()) return "redirect:/ventas/entregas";
        Pedido pedido = entrega.orElseThrow();
        if (!"Pendiente de preparación".equals(pedido.getEstadoEntrega())
                || pagoRepository.existsByPedido_Idpedido(idpedido)) {
            redirectAttributes.addFlashAttribute("error", "El pedido no está pendiente de preparación");
        } else {
            pedido.setEstadoEntrega("Preparado");
            pedido.setEstado("Pendiente de pago");
            pedidoRepository.save(pedido);
            redirectAttributes.addFlashAttribute("mensaje", "Pedido preparado. Ya se puede registrar el cobro en Caja");
        }
        return "redirect:/ventas/entregas";
    }

    @PostMapping("/cancelar")
    @Transactional
    public String cancelar(@RequestParam Integer idpedido, @RequestParam String motivo,
            RedirectAttributes redirectAttributes, HttpSession session) {
        Optional<Pedido> entrega = pedidoRepository.findByIdForUpdate(idpedido);
        if (entrega.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "No se encontró la venta con delivery");
            return "redirect:/ventas/entregas";
        }

        Pedido pedido = entrega.get();
        if (!pedido.isRequiereEntrega() || "Cancelado".equals(pedido.getEstado())) {
            redirectAttributes.addFlashAttribute("error", "El delivery ya no se encuentra activo");
            return "redirect:/ventas/entregas";
        }
        if (pagoRepository.existsByPedido_Idpedido(idpedido)
                || !java.util.Set.of("Pendiente de preparación", "Preparado").contains(pedido.getEstadoEntrega())) {
            redirectAttributes.addFlashAttribute("error", "Solo se puede anular un delivery pendiente de pago y antes de iniciar la ruta");
            return "redirect:/ventas/entregas";
        }
        if (motivo == null || motivo.isBlank() || motivo.trim().length() > 250) {
            redirectAttributes.addFlashAttribute("error", "Indique el motivo de anulación (máximo 250 caracteres)");
            return "redirect:/ventas/entregas";
        }

        Map<Integer, Producto> productosBloqueados = new HashMap<>();
        java.util.Set<Integer> idsProductos = pedido.getDetalles().stream()
                .map(detalle -> detalle.getProducto().getIdproducto())
                .collect(java.util.stream.Collectors.toCollection(java.util.TreeSet::new));
        for (Integer idProducto : idsProductos) {
            Producto producto = productoRepository.findByIdForUpdate(idProducto).orElse(null);
            if (producto == null) {
                redirectAttributes.addFlashAttribute("error", "No se pudo anular porque falta un producto de la venta");
                return "redirect:/ventas/entregas";
            }
            productosBloqueados.put(idProducto, producto);
        }

        LocalDateTime fechaAnulacion = LocalDateTime.now();
        Object nombreUsuario = session.getAttribute("usuarioNombre");
        String usuario = nombreUsuario == null ? "Usuario" : nombreUsuario.toString();
        if (usuario.length() > 100) usuario = usuario.substring(0, 100);
        for (PedidoDetalle detalle : pedido.getDetalles()) {
            Producto producto = productosBloqueados.get(detalle.getProducto().getIdproducto());
            producto.setStock(producto.getStock() + detalle.getCantidad());
            productoRepository.save(producto);

            Kardex movimiento = new Kardex();
            movimiento.setProducto(producto);
            movimiento.setFecha(fechaAnulacion);
            movimiento.setTipo("Entrada");
            movimiento.setCantidad(detalle.getCantidad());
            movimiento.setStockActual(producto.getStock());
            String descripcion = "Anulación venta delivery " + idpedido + " | Motivo: " + motivo.trim()
                    + " | Usuario: " + usuario;
            movimiento.setDescripcion(descripcion.length() <= 400 ? descripcion : descripcion.substring(0, 400));
            kardexRepository.save(movimiento);
        }

        pedido.setEstado("Cancelado");
        pedido.setEstadoEntrega("Cancelado");
        pedido.setFechaAnulacion(fechaAnulacion);
        pedido.setMotivoAnulacion(motivo.trim());
        pedido.setUsuarioAnulo(usuario);
        pedidoRepository.save(pedido);
        redirectAttributes.addFlashAttribute("mensaje", "Venta anulada. Se conservó el registro y el Kardex registra la devolución al stock");
        return "redirect:/ventas/entregas";
    }

    @PostMapping("/programar")
    @Transactional
    public String programar(@RequestParam Integer idpedido, @RequestParam String repartidor,
            @RequestParam(required = false) String vehiculoEntrega, RedirectAttributes redirectAttributes) {
        Optional<Pedido> entrega = buscarEntregaActiva(idpedido, redirectAttributes);
        if (entrega.isEmpty()) return "redirect:/ventas/entregas";
        Pedido pedido = entrega.orElseThrow();
        if (!("Pendiente de programación".equals(pedido.getEstadoEntrega())
                || "Preparado".equals(pedido.getEstadoEntrega()))
                || !pagoRepository.existsByPedido_Idpedido(idpedido)) {
            redirectAttributes.addFlashAttribute("error", "El pedido debe estar preparado y pagado antes de programar el delivery");
        } else if (repartidor.isBlank()) {
            redirectAttributes.addFlashAttribute("error", "Ingrese el nombre del repartidor");
        } else if (repartidor.trim().length() > 100
                || (vehiculoEntrega != null && vehiculoEntrega.trim().length() > 30)) {
            redirectAttributes.addFlashAttribute("error", "Revise la longitud del repartidor o del vehículo");
        } else {
            pedido.setRepartidor(repartidor.trim());
            pedido.setVehiculoEntrega(vehiculoEntrega == null ? null : vehiculoEntrega.trim());
            pedido.setEstadoEntrega("Programado");
            pedidoRepository.save(pedido);
            redirectAttributes.addFlashAttribute("mensaje", "Delivery programado");
        }
        return "redirect:/ventas/entregas";
    }

    @PostMapping("/ruta")
    @Transactional
    public String iniciarRuta(@RequestParam Integer idpedido, RedirectAttributes redirectAttributes) {
        Optional<Pedido> entrega = buscarEntregaActiva(idpedido, redirectAttributes);
        if (entrega.isEmpty()) return "redirect:/ventas/entregas";
        Pedido pedido = entrega.orElseThrow();
        if (!("Programado".equals(pedido.getEstadoEntrega()) || "Incidencia".equals(pedido.getEstadoEntrega()))) {
            redirectAttributes.addFlashAttribute("error", "Solo se puede iniciar la ruta de un delivery programado o reanudado");
        } else {
            pedido.setEstadoEntrega("En ruta");
            pedidoRepository.save(pedido);
            redirectAttributes.addFlashAttribute("mensaje", "Delivery marcado en ruta");
        }
        return "redirect:/ventas/entregas";
    }

    @PostMapping("/entregar")
    @Transactional
    public String entregar(@RequestParam Integer idpedido, RedirectAttributes redirectAttributes) {
        Optional<Pedido> entrega = buscarEntregaActiva(idpedido, redirectAttributes);
        if (entrega.isEmpty()) return "redirect:/ventas/entregas";
        Pedido pedido = entrega.orElseThrow();
        if (!"En ruta".equals(pedido.getEstadoEntrega()) || !pagoRepository.existsByPedido_Idpedido(idpedido)) {
            redirectAttributes.addFlashAttribute("error", "El delivery debe estar en ruta y pagado");
        } else {
            pedido.setEstadoEntrega("ENTREGADO");
            pedido.setEstado("ENTREGADO");
            pedidoRepository.save(pedido);
            redirectAttributes.addFlashAttribute("mensaje", "Delivery confirmado como ENTREGADO");
        }
        return "redirect:/ventas/entregas";
    }

    @PostMapping("/incidencia")
    @Transactional
    public String incidencia(@RequestParam Integer idpedido, RedirectAttributes redirectAttributes) {
        Optional<Pedido> entrega = buscarEntregaActiva(idpedido, redirectAttributes);
        if (entrega.isEmpty()) return "redirect:/ventas/entregas";
        Pedido pedido = entrega.orElseThrow();
        if (!"En ruta".equals(pedido.getEstadoEntrega())) {
            redirectAttributes.addFlashAttribute("error", "Solo se puede registrar una incidencia durante la ruta");
        } else {
            pedido.setEstadoEntrega("Incidencia");
            pedidoRepository.save(pedido);
            redirectAttributes.addFlashAttribute("mensaje", "Incidencia registrada; puede reanudar la ruta cuando se resuelva");
        }
        return "redirect:/ventas/entregas";
    }

    private Optional<Pedido> buscarEntregaActiva(Integer idpedido, RedirectAttributes redirectAttributes) {
        Optional<Pedido> entrega = pedidoRepository.findByIdForUpdate(idpedido);
        if (entrega.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "No se encontró un delivery pendiente para esa venta");
            return Optional.empty();
        }
        Pedido pedido = entrega.orElseThrow();
        if (!pedido.isRequiereEntrega() || "ENTREGADO".equals(pedido.getEstadoEntrega())
                || "Cancelado".equals(pedido.getEstadoEntrega())) {
            redirectAttributes.addFlashAttribute("error", "No se encontró un delivery pendiente para esa venta");
            return Optional.empty();
        }
        return Optional.of(pedido);
    }
}
