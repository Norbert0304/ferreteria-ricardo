package com.gruporicardo.ferreteriaricardo;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.gruporicardo.ferreteriaricardo.security.PermisosSistema;

class PermisosSistemaTest {
    @Test
    void perfilesRecibenPermisosDeVentasDeliveryYComprasEsperados() {
        assertTrue(PermisosSistema.porPerfil("vendedor").contains("caja_editar"));
        assertTrue(PermisosSistema.porPerfil("vendedor").contains("ventas_entregas_editar"));
        assertFalse(PermisosSistema.porPerfil("vendedor").contains("logistica_editar"));
        assertTrue(PermisosSistema.porPerfil("almacen").equals(java.util.Set.of("kardex")));
        assertTrue(PermisosSistema.porPerfil("logistico").contains("compras"));
        assertTrue(PermisosSistema.porPerfil("logistico").contains("proveedores"));
        assertFalse(PermisosSistema.porPerfil("logistico").contains("ventas"));
        assertFalse(PermisosSistema.porPerfil("logistico").contains("logistica_editar"));
        assertFalse(PermisosSistema.porPerfil("almacen").contains("ventas_editar"));
        assertTrue("redirect:/panel".equals(PermisosSistema.inicio("logistico", java.util.Set.of("dashboard"))));
        assertTrue(new java.util.ArrayList<>(PermisosSistema.modulos().keySet())
                .equals(java.util.List.of("GERENCIA", "VENTAS", "LOGÍSTICA", "ALMACÉN", "CAJA")));
        assertTrue(PermisosSistema.normalizar(java.util.Set.of("logistica", "logistica_editar")).isEmpty());
    }

    @Test
    void permisoDeEdicionIncluyeAccesoAlModulo() {
        var permisos = PermisosSistema.normalizar(java.util.Set.of("caja_editar", "ventas_entregas_editar"));
        assertTrue(permisos.contains("caja"));
        assertTrue(permisos.contains("ventas"));
    }

    @Test
    void rutasDeComprasYAliasDeVentasExigenPermisoDeEdicion() {
        assertTrue("compras_editar".equals(PermisosSistema.requerido("/facturas/nueva", "GET")));
        assertTrue("compras".equals(PermisosSistema.requerido("/facturas", "GET")));
        assertTrue("compras_editar".equals(PermisosSistema.requerido("/facturas/eliminar/5", "GET")));
        assertTrue("ventas_editar".equals(PermisosSistema.requerido("/pedidos/guardar", "POST")));
        assertTrue("ventas_editar".equals(PermisosSistema.requerido("/pedidos/nuevo", "GET")));
        assertTrue("productos_editar".equals(PermisosSistema.requerido("/productos/nuevo", "GET")));
        assertTrue("caja_editar".equals(PermisosSistema.requerido("/caja/pagar/5", "GET")));
        assertTrue("ventas".equals(PermisosSistema.requerido("/ventas/entregas", "GET")));
        assertTrue("ventas_entregas_editar".equals(PermisosSistema.requerido("/ventas/entregas/entregar", "POST")));
        assertTrue("comprobante_venta".equals(PermisosSistema.requerido("/ventas/comprobante/5/pdf", "GET")));
        assertTrue(PermisosSistema.requerido("/logistica", "GET") == null);
    }
}
