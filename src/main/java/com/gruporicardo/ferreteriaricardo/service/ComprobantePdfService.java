package com.gruporicardo.ferreteriaricardo.service;

import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;

import com.gruporicardo.ferreteriaricardo.model.Pago;
import com.gruporicardo.ferreteriaricardo.model.Pedido;
import com.gruporicardo.ferreteriaricardo.model.PedidoDetalle;

@Service
public class ComprobantePdfService {
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final String NEGRO = "0 0 0";

    public byte[] generar(Pedido pedido, Pago pago) {
        String numero = "FV-" + String.format(Locale.ROOT, "%08d", pedido.getIdpedido());
        List<String> paginas = new ArrayList<>();
        StringBuilder contenido = encabezado(pedido, pago, numero, true);
        int y = 574;

        for (PedidoDetalle detalle : pedido.getDetalles()) {
            String descripcion = valor(detalle.getProducto() == null ? null : detalle.getProducto().getDescripcion());
            List<String> renglones = ajustar(descripcion, 58);
            int alto = renglones.size() * 12 + 8;
            if (y - alto < 145) {
                paginas.add(contenido.toString());
                contenido = encabezado(pedido, pago, numero, false);
                y = 661;
            }
            int inferiorFila = y - alto;
            marco(contenido, 36, inferiorFila, 540, alto + 14);
            linea(contenido, 340, inferiorFila, 340, y + 14, NEGRO, 0.5);
            linea(contenido, 390, inferiorFila, 390, y + 14, NEGRO, 0.5);
            linea(contenido, 480, inferiorFila, 480, y + 14, NEGRO, 0.5);
            texto(contenido, renglones.get(0), 46, y, 9, false, NEGRO);
            for (int i = 1; i < renglones.size(); i++) {
                texto(contenido, renglones.get(i), 46, y - i * 12, 9, false, NEGRO);
            }
            texto(contenido, String.valueOf(detalle.getCantidad()), 350, y, 9, false, NEGRO);
            texto(contenido, "S/ " + dinero(detalle.getPrecio()), 400, y, 9, false, NEGRO);
            texto(contenido, "S/ " + dinero(detalle.getSubtotal()), 492, y, 9, false, NEGRO);
            y -= alto;
            y -= 8;
        }

        pie(contenido, pago, Math.max(73, y - 75));
        paginas.add(contenido.toString());
        return crearPdf(paginas);
    }

    private StringBuilder encabezado(Pedido pedido, Pago pago, String numero, boolean primeraPagina) {
        StringBuilder contenido = new StringBuilder();
        if (primeraPagina) {
            marco(contenido, 36, 696, 540, 64);
            texto(contenido, "FERRETERÍA RICARDO", 50, 735, 17, true, NEGRO);
            texto(contenido, "Constancia de pago por venta", 50, 715, 9, false, NEGRO);
            texto(contenido, "RECIBO", 425, 739, 11, true, NEGRO);
            texto(contenido, numero, 425, 721, 10, true, NEGRO);

            marco(contenido, 36, 615, 540, 68);
            etiqueta(contenido, "CLIENTE", 46, 665);
            texto(contenido, recortar(valor(pedido.getCliente() == null ? pedido.getClienteHistorico()
                    : pedido.getCliente().getNombre()), 48), 46, 650, 10, false, NEGRO);
            etiqueta(contenido, "DOCUMENTO", 315, 665);
            texto(contenido, valor(pedido.getCliente() == null ? null : pedido.getCliente().getDocumento()),
                    315, 650, 10, false, NEGRO);
            etiqueta(contenido, "VENDEDOR", 46, 636);
            texto(contenido, recortar(valor(pedido.getVendedor() == null ? pedido.getVendedorHistorico()
                    : pedido.getVendedor().getNombres() + " " + pedido.getVendedor().getApellidos()), 48),
                    46, 621, 10, false, NEGRO);
            etiqueta(contenido, "FECHA DE PAGO", 315, 636);
            String fecha = pago.getFechaPago() == null ? "No registrada" : pago.getFechaPago().format(FECHA);
            texto(contenido, fecha, 315, 621, 10, false, NEGRO);
            tablaEncabezado(contenido, 588);
        } else {
            marco(contenido, 36, 716, 540, 42);
            texto(contenido, "FERRETERÍA RICARDO · RECIBO", 48, 740, 12, true, NEGRO);
            texto(contenido, numero + " · Continuación", 48, 724, 9, false, NEGRO);
            tablaEncabezado(contenido, 689);
        }
        return contenido;
    }

    private void tablaEncabezado(StringBuilder contenido, int y) {
        marco(contenido, 36, y, 540, 22);
        linea(contenido, 340, y, 340, y + 22, NEGRO, 0.5);
        linea(contenido, 390, y, 390, y + 22, NEGRO, 0.5);
        linea(contenido, 480, y, 480, y + 22, NEGRO, 0.5);
        texto(contenido, "Producto", 46, y + 7, 9, true, NEGRO);
        texto(contenido, "Cant.", 350, y + 7, 9, true, NEGRO);
        texto(contenido, "P. unitario", 400, y + 7, 9, true, NEGRO);
        texto(contenido, "Subtotal", 492, y + 7, 9, true, NEGRO);
    }

    private void pie(StringBuilder contenido, Pago pago, int y) {
        linea(contenido, 36, y + 53, 576, y + 53, NEGRO, 0.8);
        texto(contenido, "Método de pago: " + valor(pago.getMetodoPago()), 46, y + 35, 9, false, NEGRO);
        texto(contenido, "Cobrado por: " + valor(pago.getUsuarioCaja()), 46, y + 18, 9, false, NEGRO);
        marco(contenido, 365, y, 211, 49);
        texto(contenido, "TOTAL PAGADO", 378, y + 31, 9, true, NEGRO);
        texto(contenido, "S/ " + dinero(pago.getImporte()), 378, y + 11, 14, true, NEGRO);
    }

    private void etiqueta(StringBuilder contenido, String texto, int x, int y) {
        texto(contenido, texto, x, y, 8, true, NEGRO);
    }

    private byte[] crearPdf(List<String> paginasContenido) {
        int cantidadPaginas = paginasContenido.size();
        int cantidadObjetos = 4 + cantidadPaginas * 2;
        String[] objetos = new String[cantidadObjetos + 1];
        objetos[1] = "<< /Type /Catalog /Pages 2 0 R >>";
        StringBuilder hijos = new StringBuilder();
        for (int indice = 0; indice < cantidadPaginas; indice++) {
            hijos.append(5 + indice * 2).append(" 0 R ");
        }
        objetos[2] = "<< /Type /Pages /Kids [" + hijos + "] /Count " + cantidadPaginas + " >>";
        objetos[3] = "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>";
        objetos[4] = "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>";

        for (int indice = 0; indice < cantidadPaginas; indice++) {
            int idPagina = 5 + indice * 2;
            int idContenido = idPagina + 1;
            String contenido = paginasContenido.get(indice);
            int longitud = contenido.getBytes(StandardCharsets.ISO_8859_1).length;
            objetos[idPagina] = "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] "
                    + "/Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> /Contents " + idContenido + " 0 R >>";
            objetos[idContenido] = "<< /Length " + longitud + " >>\nstream\n" + contenido + "endstream";
        }

        StringBuilder pdf = new StringBuilder("%PDF-1.4\n");
        long[] posiciones = new long[cantidadObjetos + 1];
        for (int id = 1; id <= cantidadObjetos; id++) {
            posiciones[id] = pdf.length();
            pdf.append(id).append(" 0 obj\n").append(objetos[id]).append("\nendobj\n");
        }
        long inicioXref = pdf.length();
        pdf.append("xref\n0 ").append(cantidadObjetos + 1).append("\n0000000000 65535 f \n");
        for (int id = 1; id <= cantidadObjetos; id++) {
            pdf.append(String.format(Locale.ROOT, "%010d 00000 n \n", posiciones[id]));
        }
        pdf.append("trailer\n<< /Size ").append(cantidadObjetos + 1)
                .append(" /Root 1 0 R >>\nstartxref\n").append(inicioXref).append("\n%%EOF");
        return pdf.toString().getBytes(StandardCharsets.ISO_8859_1);
    }

    private void texto(StringBuilder contenido, String texto, int x, int y, int tamano, boolean negrita,
            String color) {
        contenido.append(color).append(" rg\nBT /F").append(negrita ? "2" : "1").append(" ")
                .append(tamano).append(" Tf ").append(x).append(" ").append(y).append(" Td (")
                .append(escapar(texto)).append(") Tj ET\n");
    }

    private void marco(StringBuilder contenido, int x, int y, int ancho, int alto) {
        contenido.append("0 G 0.7 w\n").append(x).append(" ").append(y).append(" ")
                .append(ancho).append(" ").append(alto).append(" re S\n0 G\n");
    }

    private void linea(StringBuilder contenido, int x1, int y1, int x2, int y2, String gris, double grosor) {
        contenido.append(gris).append("\n").append(grosor).append(" w ")
                .append(x1).append(" ").append(y1).append(" m ").append(x2).append(" ").append(y2)
                .append(" l S\n0 G\n");
    }

    private List<String> ajustar(String texto, int ancho) {
        List<String> partes = new ArrayList<>();
        String restante = texto;
        while (restante.length() > ancho) {
            int corte = restante.lastIndexOf(' ', ancho);
            if (corte < 1) corte = ancho;
            partes.add(restante.substring(0, corte));
            restante = restante.substring(corte).stripLeading();
        }
        partes.add(restante);
        return partes;
    }

    private String recortar(String texto, int ancho) {
        return texto.length() <= ancho ? texto : texto.substring(0, ancho - 3) + "...";
    }

    private String escapar(String texto) {
        String normalizado = Normalizer.normalize(texto, Normalizer.Form.NFC);
        StringBuilder resultado = new StringBuilder();
        for (int i = 0; i < normalizado.length(); i++) {
            char caracter = normalizado.charAt(i);
            if (caracter > 255 || Character.isISOControl(caracter)) caracter = '?';
            if (caracter == '\\' || caracter == '(' || caracter == ')') resultado.append('\\');
            resultado.append(caracter);
        }
        return resultado.toString();
    }

    private String valor(String texto) {
        return texto == null || texto.isBlank() ? "No registrado" : texto;
    }

    private String dinero(double valor) {
        return String.format(Locale.ROOT, "%.2f", valor);
    }
}
