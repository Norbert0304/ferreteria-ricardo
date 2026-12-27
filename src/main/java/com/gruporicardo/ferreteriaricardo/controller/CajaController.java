package com.gruporicardo.ferreteriaricardo.controller;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.gruporicardo.ferreteriaricardo.model.Pago;
import com.gruporicardo.ferreteriaricardo.model.Pedido;
import com.gruporicardo.ferreteriaricardo.repository.PagoRepository;
import com.gruporicardo.ferreteriaricardo.repository.PedidoRepository;
import com.gruporicardo.ferreteriaricardo.service.ComprobantePdfService;

import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/caja")
public class CajaController {
    private static final Set<String> METODOS_PAGO = Set.of("Efectivo", "Tarjeta", "Transferencia", "Otro");
    private final PedidoRepository pedidoRepository;
    private final PagoRepository pagoRepository;
    private final ComprobantePdfService comprobantePdfService;

    public CajaController(PedidoRepository pedidoRepository, PagoRepository pagoRepository,
            ComprobantePdfService comprobantePdfService) {
        this.pedidoRepository = pedidoRepository;
        this.pagoRepository = pagoRepository;
        this.comprobantePdfService = comprobantePdfService;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("pedidos", pedidoRepository.findAll());
        Map<Integer, Pago> pagos = new HashMap<>();
        for (Pago pago : pagoRepository.findAll()) pagos.put(pago.getPedido().getIdpedido(), pago);
        model.addAttribute("pagos", pagos);
        return "caja/lista";
    }

    @GetMapping("/pagar/{id}")
    @Transactional(readOnly = true)
    public String formularioPago(@PathVariable Integer id, Model model, RedirectAttributes redirectAttributes) {
        Pedido pedido = pedidoRepository.findById(id).orElse(null);
        if (pedido == null) {
            redirectAttributes.addFlashAttribute("error", "No se encontró la venta");
            return "redirect:/caja";
        }
        if (pagoRepository.existsByPedido_Idpedido(id)) return "redirect:/ventas/comprobante/" + id;
        if (!"Pendiente de pago".equals(pedido.getEstado())) {
            redirectAttributes.addFlashAttribute("error", "Esta venta no está pendiente de pago");
            return "redirect:/caja";
        }
        if (pedido.isRequiereEntrega() && !"Preparado".equals(pedido.getEstadoEntrega())) {
            redirectAttributes.addFlashAttribute("error", "El pedido debe estar preparado desde el seguimiento de delivery antes de cobrarlo");
            return "redirect:/caja";
        }
        model.addAttribute("pedido", pedido);
        model.addAttribute("metodosPago", METODOS_PAGO);
        return "caja/pagar";
    }

    @PostMapping("/pagar")
    @Transactional
    public String registrarPago(@RequestParam Integer idpedido, @RequestParam String metodoPago,
            RedirectAttributes redirectAttributes, HttpSession session) {
        Pedido pedido = pedidoRepository.findByIdForUpdate(idpedido).orElse(null);
        if (pedido == null) {
            redirectAttributes.addFlashAttribute("error", "No se encontró la venta");
            return "redirect:/caja";
        }
        if (pagoRepository.existsByPedido_Idpedido(idpedido)) {
            redirectAttributes.addFlashAttribute("mensaje", "Esta venta ya fue cobrada");
            return "redirect:/ventas/comprobante/" + idpedido;
        }
        if (!"Pendiente de pago".equals(pedido.getEstado())) {
            redirectAttributes.addFlashAttribute("error", "Esta venta no está pendiente de pago");
            return "redirect:/caja";
        }
        if (!METODOS_PAGO.contains(metodoPago)) {
            redirectAttributes.addFlashAttribute("error", "Seleccione un método de pago válido");
            return "redirect:/caja/pagar/" + idpedido;
        }
        if (pedido.isRequiereEntrega() && !"Preparado".equals(pedido.getEstadoEntrega())) {
            redirectAttributes.addFlashAttribute("error", "El pedido debe estar preparado desde el seguimiento de delivery antes de cobrarlo");
            return "redirect:/caja";
        }
        Pago pago = new Pago();
        pago.setPedido(pedido);
        pago.setMetodoPago(metodoPago);
        pago.setImporte(pedido.getTotal());
        pago.setFechaPago(LocalDateTime.now());
        Object nombreUsuario = session.getAttribute("usuarioNombre");
        pago.setUsuarioCaja(nombreUsuario == null ? "Usuario" : nombreUsuario.toString());
        pagoRepository.save(pago);
        pedido.setEstado(pedido.isRequiereEntrega() ? "Pagado, pendiente de entrega" : "Completada");
        if (pedido.isRequiereEntrega()) pedido.setEstadoEntrega("Pendiente de programación");
        pedidoRepository.save(pedido);
        redirectAttributes.addFlashAttribute("mensaje", "Pago registrado correctamente");
        return "redirect:/ventas/comprobante/" + idpedido;
    }

    @GetMapping("/comprobante/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> verComprobante(@PathVariable Integer id) {
        return generarComprobante(id, false);
    }

    @GetMapping("/descargar/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> descargarComprobante(@PathVariable Integer id) {
        return generarComprobante(id, true);
    }

    private ResponseEntity<byte[]> generarComprobante(Integer id, boolean descargar) {
        Pedido pedido = pedidoRepository.findById(id).orElse(null);
        Pago pago = pagoRepository.findByPedido_Idpedido(id).orElse(null);
        if (pedido == null || pago == null) return ResponseEntity.notFound().build();
        byte[] pdf = comprobantePdfService.generar(pedido, pago);
        String disposition = (descargar ? "attachment" : "inline") + "; filename=\"recibo-"
                + pedido.getIdpedido() + ".pdf\"";
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition).body(pdf);
    }
}
