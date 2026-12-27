package com.gruporicardo.ferreteriaricardo;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.gruporicardo.ferreteriaricardo.model.Pago;
import com.gruporicardo.ferreteriaricardo.model.Pedido;
import com.gruporicardo.ferreteriaricardo.model.PedidoDetalle;
import com.gruporicardo.ferreteriaricardo.model.Producto;
import com.gruporicardo.ferreteriaricardo.service.ComprobantePdfService;

class ComprobantePdfServiceTest {
    @Test
    void generaReciboConDetalleYDatosDelPago() {
        Producto producto = new Producto();
        producto.setDescripcion("Martillo");
        PedidoDetalle detalle = new PedidoDetalle();
        detalle.setProducto(producto);
        detalle.setCantidad(2);
        detalle.setPrecio(12.5);
        detalle.setSubtotal(25);
        Pedido pedido = new Pedido();
        pedido.setIdpedido(42);
        pedido.setClienteHistorico("Ana Pérez");
        pedido.setVendedorHistorico("Luis Rojas");
        pedido.getDetalles().add(detalle);
        Pago pago = new Pago();
        pago.setImporte(25);
        pago.setMetodoPago("Efectivo");
        pago.setUsuarioCaja("Luis Rojas");
        pago.setFechaPago(LocalDateTime.of(2026, 11, 13, 10, 30));

        String pdf = new String(new ComprobantePdfService().generar(pedido, pago), StandardCharsets.ISO_8859_1);

        assertTrue(pdf.startsWith("%PDF-1.4"));
        assertTrue(pdf.contains("RECIBO"));
        assertTrue(pdf.contains("FV-00000042"));
        assertTrue(pdf.contains("Martillo"));
        assertTrue(pdf.contains("Efectivo"));
        assertTrue(pdf.contains("25.00"));
        int inicioDatoXref = pdf.lastIndexOf("startxref\n") + 10;
        int finDatoXref = pdf.indexOf('\n', inicioDatoXref);
        int inicioXref = Integer.parseInt(pdf.substring(inicioDatoXref, finDatoXref).trim());
        assertTrue(pdf.startsWith("xref\n", inicioXref));
    }
}
