package com.gruporicardo.ferreteriaricardo;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

import com.gruporicardo.ferreteriaricardo.model.Pedido;
import com.gruporicardo.ferreteriaricardo.model.Pago;
import com.gruporicardo.ferreteriaricardo.model.Producto;

class InterfacesFlujoTest {
    @Test
    void interfacesNuevasSeProcesanConThymeleaf() {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setTemplateMode(TemplateMode.HTML);
        resolver.setCacheable(false);
        TemplateEngine engine = new SpringTemplateEngine();
        engine.setTemplateResolver(resolver);

        Context contexto = new Context();
        contexto.setVariable("session", Map.of("usuarioPerfil", "vendedor", "usuarioNombre", "Usuario de prueba",
                "usuarioInicio", "/ventas/nuevo",
                "usuarioPermisos", Set.of("dashboard", "ventas", "ventas_editar", "clientes", "caja", "caja_editar")));
        contexto.setVariable("pedidos", List.of());
        contexto.setVariable("pagos", Map.of());
        contexto.setVariable("clientes", List.of());
        contexto.setVariable("productos", List.of());
        contexto.setVariable("productosCatalogo", List.of());
        contexto.setVariable("cantidadMap", Map.of());
        contexto.setVariable("clienteId", "");
        contexto.setVariable("clienteSeleccionadoNombre", "");
        contexto.setVariable("vendedor", "Usuario de prueba");
        contexto.setVariable("codigoOperacion", "00000000-0000-0000-0000-000000000001");
        contexto.setVariable("numeroFactura", "F001-1");
        contexto.setVariable("fechaFactura", "2026-11-13");
        contexto.setVariable("proveedorId", 1);
        contexto.setVariable("proveedor", "Proveedor");
        contexto.setVariable("rucProveedor", "20123456789");
        contexto.setVariable("productosSeleccionados", List.of());
        contexto.setVariable("costoMap", Map.of());
        contexto.setVariable("precioMap", Map.of());
        Pedido pedido = new Pedido();
        pedido.setIdpedido(1);
        pedido.setClienteHistorico("Cliente");
        pedido.setVendedorHistorico("Vendedor");
        pedido.setEstado("Completada");
        pedido.setTotal(20);
        pedido.setDetalles(List.of());
        contexto.setVariable("pedido", pedido);
        Pago pago = new Pago();
        pago.setFechaPago(LocalDateTime.now());
        pago.setImporte(20);
        pago.setMetodoPago("Efectivo");
        contexto.setVariable("pago", pago);
        contexto.setVariable("metodosPago", Set.of("Efectivo", "Tarjeta", "Transferencia", "Otro"));
        contexto.setVariable("productosL", List.of());
        contexto.setVariable("buscar", "");
        contexto.setVariable("productoForm", new Producto());
        contexto.setVariable("modoEdicion", false);

        for (String plantilla : List.of("caja/lista", "caja/pagar", "pedidos/formulario",
                "pedidos/lista", "pedidos/entregas", "pedidos/comprobante", "facturas/precios",
                "productos/listar", "productos/formulario")) {
            String html = engine.process(plantilla, contexto);
            assertTrue(html.contains("</html>"), plantilla);
        }
    }
}
