package com.gruporicardo.ferreteriaricardo.controller;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.gruporicardo.ferreteriaricardo.model.Kardex;
import com.gruporicardo.ferreteriaricardo.model.Cliente;
import com.gruporicardo.ferreteriaricardo.model.Pedido;
import com.gruporicardo.ferreteriaricardo.model.PedidoDetalle;
import com.gruporicardo.ferreteriaricardo.model.Producto;
import com.gruporicardo.ferreteriaricardo.model.Usuario;
import com.gruporicardo.ferreteriaricardo.repository.ClienteRepository;
import com.gruporicardo.ferreteriaricardo.repository.KardexRepository;
import com.gruporicardo.ferreteriaricardo.repository.PedidoRepository;
import com.gruporicardo.ferreteriaricardo.repository.PagoRepository;
import com.gruporicardo.ferreteriaricardo.repository.ProductoRepository;
import com.gruporicardo.ferreteriaricardo.repository.UsuarioRepository;

import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping({"/pedidos", "/ventas"})
public class PedidoController {

    private final PedidoRepository pedidoRepository;
    private final ProductoRepository productoRepository;
    private final KardexRepository kardexRepository;
    private final ClienteRepository clienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final PagoRepository pagoRepository;

    public PedidoController(PedidoRepository pedidoRepository, ProductoRepository productoRepository,
            KardexRepository kardexRepository, ClienteRepository clienteRepository,
            UsuarioRepository usuarioRepository, PagoRepository pagoRepository) {
        this.pedidoRepository = pedidoRepository;
        this.productoRepository = productoRepository;
        this.kardexRepository = kardexRepository;
        this.clienteRepository = clienteRepository;
        this.usuarioRepository = usuarioRepository;
        this.pagoRepository = pagoRepository;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public String listar(Model model) {
        List<Pedido> pedidos = pedidoRepository.findAll();
        model.addAttribute("pedidos", pedidos);
        Map<Integer, com.gruporicardo.ferreteriaricardo.model.Pago> pagos = new HashMap<>();
        for (com.gruporicardo.ferreteriaricardo.model.Pago pago : pagoRepository.findAll()) {
            pagos.put(pago.getPedido().getIdpedido(), pago);
        }
        model.addAttribute("pagos", pagos);
        return "pedidos/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(@RequestParam(required = false) Integer clienteId,
            @RequestParam(required = false) Integer[] productoIds, @RequestParam(required = false) Integer[] cantidades,
            Model model, HttpSession session) {
        model.addAttribute("productosCatalogo", productosDisponibles());
        model.addAttribute("productos", productosPorIds(productoIds));
        model.addAttribute("clientes", clienteRepository.findAllByEstadoOrderByNombreAsc("Activo"));
        model.addAttribute("clienteId", clienteId);
        Cliente clienteSeleccionado = clienteId == null ? null : clienteRepository.findById(clienteId).orElse(null);
        model.addAttribute("clienteSeleccionadoNombre", clienteSeleccionado == null ? "" : clienteSeleccionado.getNombre());
        model.addAttribute("vendedor", session.getAttribute("usuarioNombre"));
        model.addAttribute("cantidadMap", mapaCantidades(productoIds, cantidades));
        model.addAttribute("codigoOperacion", UUID.randomUUID().toString());
        return "pedidos/formulario";
    }

    @PostMapping("/guardar")
    @Transactional
    public String guardar(@RequestParam Integer clienteId,
            @RequestParam("productoIds") Integer[] productoIds, @RequestParam("cantidades") Integer[] cantidades,
            @RequestParam String codigoOperacion, @RequestParam(defaultValue = "false") boolean requiereEntrega,
            @RequestParam(required = false) String direccionEntrega,
            @RequestParam(required = false) String telefonoEntrega,
            RedirectAttributes redirectAttributes, HttpSession session) {

        if (codigoOperacion == null || !codigoOperacion.matches("[0-9a-fA-F-]{36}")) {
            redirectAttributes.addFlashAttribute("error", "No se pudo validar el formulario. Vuelva a cargar la venta");
            return "redirect:/ventas/nuevo";
        }
        Optional<Pedido> operacionExistente = pedidoRepository.findByCodigoOperacion(codigoOperacion);
        if (operacionExistente.isPresent()) {
            redirectAttributes.addFlashAttribute("mensaje", "La venta ya había sido registrada");
            return "redirect:/ventas";
        }
        if (clienteId == null) {
            redirectAttributes.addFlashAttribute("error", "Seleccione un cliente");
            return "redirect:/ventas/nuevo";
        }
        Object permisosSesion = session.getAttribute("usuarioPermisos");
        boolean puedeGestionarDelivery = "administrador".equals(session.getAttribute("usuarioPerfil"))
                || (permisosSesion instanceof java.util.Set<?>
                        && ((java.util.Set<?>) permisosSesion).contains("ventas_entregas_editar"));
        if (requiereEntrega && !puedeGestionarDelivery) {
            redirectAttributes.addFlashAttribute("error", "No tiene permiso para registrar ventas con delivery");
            return "redirect:/ventas/nuevo";
        }
        Cliente cliente = clienteRepository.findById(clienteId).filter(c -> "Activo".equals(c.getEstado())).orElse(null);
        Object usuarioId = session.getAttribute("usuarioId");
        Usuario vendedor = usuarioId instanceof Integer
                ? usuarioRepository.findById((Integer) usuarioId).orElse(null) : null;
        if (cliente == null || vendedor == null) {
            redirectAttributes.addFlashAttribute("error", "Seleccione un cliente activo e inicie sesión nuevamente");
            return "redirect:/ventas/nuevo";
        }
        if (productoIds == null || cantidades == null || productoIds.length != cantidades.length) {
            redirectAttributes.addFlashAttribute("error", "Revise los productos y cantidades seleccionados");
            return "redirect:/ventas/nuevo";
        }
        if (requiereEntrega && (direccionEntrega == null || direccionEntrega.isBlank())) {
            redirectAttributes.addFlashAttribute("error", "Ingrese la dirección de entrega");
            return "redirect:/ventas/nuevo";
        }
        java.util.Set<Integer> productosRepetidos = new java.util.HashSet<>();
        for (int i = 0; i < productoIds.length; i++) {
            if (productoIds[i] == null || cantidades[i] == null || cantidades[i] <= 0
                    || !productosRepetidos.add(productoIds[i])) {
                redirectAttributes.addFlashAttribute("error", "Cada producto debe aparecer una sola vez con cantidad mayor que cero");
                return "redirect:/ventas/nuevo";
            }
        }

        java.util.Map<Integer, Producto> productosBloqueados = new java.util.HashMap<>();
        for (Integer productoId : new java.util.TreeSet<>(java.util.Arrays.asList(productoIds))) {
            int indiceProducto = java.util.Arrays.asList(productoIds).indexOf(productoId);
            Producto producto = productoRepository.findByIdForUpdate(productoId).orElse(null);
            if (producto == null) {
                redirectAttributes.addFlashAttribute("error", "Uno de los productos seleccionados ya no existe");
                return "redirect:/ventas/nuevo";
            }
            if (!"Activo".equals(producto.getEstado()) || !Double.isFinite(producto.getStock())
                    || !Double.isFinite(producto.getPrecio()) || producto.getStock() <= 0 || producto.getPrecio() <= 0) {
                redirectAttributes.addFlashAttribute("error", "El producto " + producto.getDescripcion() + " no está disponible para venta");
                return "redirect:/ventas/nuevo";
            }
            if (producto.getStock() < cantidades[indiceProducto]) {
                redirectAttributes.addFlashAttribute("error", "No hay stock suficiente para " + producto.getDescripcion());
                return "redirect:/ventas/nuevo";
            }
            productosBloqueados.put(productoId, producto);
        }
        List<Producto> productosVenta = java.util.Arrays.stream(productoIds)
                .map(productosBloqueados::get).toList();

        Pedido pedido = new Pedido();
        pedido.setCliente(cliente);
        pedido.setVendedor(vendedor);
        pedido.setClienteHistorico(recortar(cliente.getNombre(), 100));
        pedido.setVendedorHistorico(recortar(nombreCompleto(vendedor), 100));
        pedido.setFecha(LocalDateTime.now());
        pedido.setCodigoOperacion(codigoOperacion);
        pedido.setRequiereEntrega(requiereEntrega);
        pedido.setDireccionEntrega(requiereEntrega ? direccionEntrega.trim() : null);
        pedido.setTelefonoEntrega(requiereEntrega && telefonoEntrega != null ? telefonoEntrega.trim() : null);
        pedido.setEstado(requiereEntrega ? "Pendiente de preparación" : "Pendiente de pago");
        pedido.setEstadoEntrega(requiereEntrega ? "Pendiente de preparación" : "No requiere delivery");

        double total = 0;

        for (int i = 0; i < productosVenta.size(); i++) {
            int cantidad = cantidades[i];
            Producto producto = productosVenta.get(i);
            PedidoDetalle detalle = new PedidoDetalle();
            detalle.setPedido(pedido);
            detalle.setProducto(producto);
            detalle.setCantidad(cantidad);
            detalle.setPrecio(producto.getPrecio());
            detalle.setSubtotal(redondearDinero(producto.getPrecio() * cantidad));
            pedido.getDetalles().add(detalle);

            producto.setStock(producto.getStock() - cantidad);
            productoRepository.save(producto);

            Kardex kardex = new Kardex();
            kardex.setProducto(producto);
            kardex.setFecha(LocalDateTime.now());
            kardex.setTipo("Salida");
            kardex.setCantidad(cantidad);
            kardex.setStockActual(producto.getStock());
            kardex.setDescripcion("Venta | Vendedor: " + nombreCompleto(vendedor) + " | Cliente: " + cliente.getNombre());
            kardexRepository.save(kardex);

            total = redondearDinero(total + detalle.getSubtotal());
        }

        if (pedido.getDetalles().isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Seleccione al menos un producto con cantidad");
            return "redirect:/ventas/nuevo";
        }

        pedido.setTotal(total);
        pedidoRepository.save(pedido);
        redirectAttributes.addFlashAttribute("mensaje", "Venta registrada. El stock y el Kardex se actualizaron una sola vez");
        return requiereEntrega ? "redirect:/ventas/entregas" : "redirect:/caja";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Integer id, Model model, RedirectAttributes redirectAttributes) {
        Optional<Pedido> buscado = pedidoRepository.findById(id);

        if (buscado.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Venta no encontrada");
            return "redirect:/ventas";
        }

        model.addAttribute("pedido", buscado.get());
        return "pedidos/editar";
    }

    @PostMapping("/actualizar")
    @Transactional
    public String actualizar(@RequestParam Integer idpedido, @RequestParam String estado,
            @RequestParam(required = false) String motivo, RedirectAttributes redirectAttributes, HttpSession session) {
        Optional<Pedido> buscado = pedidoRepository.findByIdForUpdate(idpedido);

        if (buscado.isPresent()) {
            Pedido pedido = buscado.get();
            if (pagoRepository.existsByPedido_Idpedido(idpedido) || pedido.isRequiereEntrega()
                    || "Cancelado".equals(pedido.getEstado())) {
                redirectAttributes.addFlashAttribute("error", "Las ventas pagadas o con delivery no se pueden editar desde aquí");
            } else if (!"Pendiente de pago".equals(pedido.getEstado())) {
                redirectAttributes.addFlashAttribute("error", "Solo se pueden editar o cancelar ventas nuevas pendientes de pago");
            } else if (!java.util.Set.of("Pendiente de pago", "Cancelado").contains(estado)) {
                redirectAttributes.addFlashAttribute("error", "Seleccione un estado válido");
            } else if ("Cancelado".equals(estado)
                    && (motivo == null || motivo.isBlank() || motivo.trim().length() > 250)) {
                redirectAttributes.addFlashAttribute("error", "Indique el motivo de anulación (máximo 250 caracteres)");
            } else {
                if ("Cancelado".equals(estado)) {
                    java.util.Set<Integer> idsProductos = pedido.getDetalles().stream()
                            .map(detalle -> detalle.getProducto().getIdproducto())
                            .collect(java.util.stream.Collectors.toCollection(java.util.TreeSet::new));
                    java.util.Map<Integer, Producto> productosBloqueados = new java.util.HashMap<>();
                    for (Integer idProducto : idsProductos) {
                        Producto producto = productoRepository.findByIdForUpdate(idProducto).orElse(null);
                        if (producto == null) {
                            redirectAttributes.addFlashAttribute("error", "No se pudo anular porque falta un producto de la venta");
                            return "redirect:/ventas";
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
                        String descripcion = "Anulación venta " + idpedido + " | Motivo: " + motivo.trim()
                                + " | Usuario: " + usuario;
                        movimiento.setDescripcion(descripcion.length() <= 400 ? descripcion : descripcion.substring(0, 400));
                        kardexRepository.save(movimiento);
                    }
                    pedido.setFechaAnulacion(fechaAnulacion);
                    pedido.setMotivoAnulacion(motivo.trim());
                    pedido.setUsuarioAnulo(usuario);
                }
                pedido.setEstado(estado);
                pedidoRepository.save(pedido);
                redirectAttributes.addFlashAttribute("mensaje", "Venta actualizada correctamente");
            }
        }

        return "redirect:/ventas";
    }

    private List<Producto> productosDisponibles() {
        List<Producto> productos = new ArrayList<>();

        for (Producto producto : productoRepository.findAll()) {
            if ("Activo".equals(producto.getEstado()) && producto.getStock() > 0 && producto.getPrecio() > 0) {
                productos.add(producto);
            }
        }

        return productos;
    }

    private double redondearDinero(double monto) {
        return Math.round(monto * 100.0) / 100.0;
    }

    private List<Producto> productosPorIds(Integer[] productoIds) {
        List<Producto> productos = new ArrayList<>();

        if (productoIds == null) {
            return productos;
        }

        for (Integer productoId : productoIds) {
            if (productoId != null) {
                productoRepository.findById(productoId).ifPresent(productos::add);
            }
        }

        return productos;
    }

    private Map<Integer, Integer> mapaCantidades(Integer[] productoIds, Integer[] cantidades) {
        Map<Integer, Integer> mapa = new HashMap<>();

        if (productoIds == null || cantidades == null) {
            return mapa;
        }

        for (int i = 0; i < productoIds.length; i++) {
            if (productoIds[i] != null) {
                mapa.put(productoIds[i], cantidades[i] == null ? 0 : cantidades[i]);
            }
        }

        return mapa;
    }

    private String nombreCompleto(Usuario usuario) {
        return usuario.getNombres() + " " + usuario.getApellidos();
    }

    private String recortar(String valor, int maximo) {
        return valor.length() <= maximo ? valor : valor.substring(0, maximo);
    }
}
