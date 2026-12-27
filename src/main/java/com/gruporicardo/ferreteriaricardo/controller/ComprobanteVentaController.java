package com.gruporicardo.ferreteriaricardo.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.gruporicardo.ferreteriaricardo.model.Pago;
import com.gruporicardo.ferreteriaricardo.model.Pedido;
import com.gruporicardo.ferreteriaricardo.repository.PagoRepository;
import com.gruporicardo.ferreteriaricardo.repository.PedidoRepository;
import com.gruporicardo.ferreteriaricardo.service.ComprobantePdfService;

@Controller
@RequestMapping("/ventas/comprobante/{id}")
public class ComprobanteVentaController {
    private final PedidoRepository pedidoRepository;
    private final PagoRepository pagoRepository;
    private final ComprobantePdfService comprobantePdfService;

    public ComprobanteVentaController(PedidoRepository pedidoRepository, PagoRepository pagoRepository,
            ComprobantePdfService comprobantePdfService) {
        this.pedidoRepository = pedidoRepository;
        this.pagoRepository = pagoRepository;
        this.comprobantePdfService = comprobantePdfService;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public String ver(@PathVariable Integer id, Model model, RedirectAttributes redirectAttributes) {
        Pedido pedido = pedidoRepository.findById(id).orElse(null);
        Pago pago = pagoRepository.findByPedido_Idpedido(id).orElse(null);
        if (pedido == null || pago == null) {
            redirectAttributes.addFlashAttribute("error", "El comprobante solo está disponible para una venta pagada");
            return "redirect:/ventas";
        }
        model.addAttribute("pedido", pedido);
        model.addAttribute("pago", pago);
        return "pedidos/comprobante";
    }

    @GetMapping("/pdf")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> imprimir(@PathVariable Integer id) {
        return pdf(id, false);
    }

    @GetMapping("/descargar")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> descargar(@PathVariable Integer id) {
        return pdf(id, true);
    }

    private ResponseEntity<byte[]> pdf(Integer id, boolean descargar) {
        Pedido pedido = pedidoRepository.findById(id).orElse(null);
        Pago pago = pagoRepository.findByPedido_Idpedido(id).orElse(null);
        if (pedido == null || pago == null) return ResponseEntity.notFound().build();
        byte[] archivo = comprobantePdfService.generar(pedido, pago);
        String disposicion = (descargar ? "attachment" : "inline")
                + "; filename=\"recibo-" + pedido.getIdpedido() + ".pdf\"";
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposicion).body(archivo);
    }
}
