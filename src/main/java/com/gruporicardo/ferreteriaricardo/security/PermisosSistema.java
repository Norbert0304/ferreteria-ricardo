package com.gruporicardo.ferreteriaricardo.security;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public final class PermisosSistema {
    private static final Map<String, Map<String, String>> MODULOS = new LinkedHashMap<>();

    static {
        MODULOS.put("GERENCIA", opciones("dashboard", "Dashboard"));
        MODULOS.put("VENTAS", opciones("ventas_editar", "Registrar ventas", "ventas", "Ver historial de ventas",
                "ventas_entregas_editar", "Gestionar delivery", "clientes", "Consultar clientes",
                "clientes_editar", "Gestionar clientes"));
        MODULOS.put("LOGÍSTICA", opciones("compras", "Consultar compras", "compras_editar", "Registrar compras",
                "proveedores", "Consultar proveedores", "proveedores_editar", "Gestionar proveedores"));
        MODULOS.put("ALMACÉN", opciones("catalogo", "Consultar catálogo", "productos_editar", "Gestionar productos",
                "kardex", "Consultar Kardex", "inventario_ajustes", "Registrar ajustes de inventario"));
        MODULOS.put("CAJA", opciones("caja", "Consultar cobros", "caja_editar", "Registrar cobros"));
    }

    private PermisosSistema() { }

    private static Map<String, String> opciones(String... pares) {
        Map<String, String> opciones = new LinkedHashMap<>();
        for (int i = 0; i < pares.length; i += 2) opciones.put(pares[i], pares[i + 1]);
        return opciones;
    }

    public static Map<String, Map<String, String>> modulos() {
        return new LinkedHashMap<>(MODULOS);
    }

    public static Set<String> todos() {
        Set<String> permisos = new LinkedHashSet<>();
        MODULOS.values().forEach(opciones -> permisos.addAll(opciones.keySet()));
        return permisos;
    }

    public static Set<String> porPerfil(String perfil) {
        Set<String> permisos = new LinkedHashSet<>();
        if ("administrador".equals(perfil)) return todos();
        if ("vendedor".equals(perfil)) {
            permisos.addAll(Set.of("dashboard", "ventas", "ventas_editar", "ventas_entregas_editar",
                    "clientes", "clientes_editar", "caja", "caja_editar"));
        } else if ("logistico".equals(perfil)) {
            permisos.addAll(Set.of("dashboard", "catalogo", "productos_editar", "compras", "compras_editar",
                    "proveedores", "proveedores_editar", "kardex"));
        } else if ("almacen".equals(perfil)) {
            permisos.addAll(Set.of("kardex", "inventario_ajustes"));
        }
        return permisos;
    }

    public static Set<String> normalizar(Set<String> permisos) {
        Set<String> resultado = new LinkedHashSet<>();
        if (permisos != null) {
            Set<String> permitidos = todos();
            for (String permiso : permisos) if (permitidos.contains(permiso)) resultado.add(permiso);
        }
        if (resultado.contains("productos_editar")) resultado.add("catalogo");
        if (resultado.contains("ventas_editar")) resultado.add("ventas");
        if (resultado.contains("ventas_entregas_editar")) resultado.add("ventas");
        if (resultado.contains("compras_editar")) resultado.add("compras");
        if (resultado.contains("proveedores_editar")) resultado.add("proveedores");
        if (resultado.contains("clientes_editar")) resultado.add("clientes");
        if (resultado.contains("caja_editar")) resultado.add("caja");
        return resultado;
    }

    public static String requerido(String ruta, String metodo) {
        if (ruta.equals("/logout") || ruta.equals("/acceso-denegado")) return "sesion";
        if (ruta.startsWith("/usuarios")) return "usuarios";
        if (ruta.equals("/panel")) return "dashboard";
        if (ruta.startsWith("/almacen/ajustes")) return "inventario_ajustes";
        if (ruta.startsWith("/ventas/comprobante") || ruta.startsWith("/caja/comprobante")
                || ruta.startsWith("/caja/descargar")) return "comprobante_venta";
        if (ruta.startsWith("/ventas/entregas")) {
            return "GET".equalsIgnoreCase(metodo) ? "ventas" : "ventas_entregas_editar";
        }
        if (ruta.startsWith("/catalogo") || ruta.startsWith("/productos")) {
            String rutaCatalogo = ruta.startsWith("/productos") ? ruta.replaceFirst("^/productos", "/catalogo") : ruta;
            return requiereEdicion(rutaCatalogo, metodo, "catalogo") ? "productos_editar" : "catalogo";
        }
        if (ruta.startsWith("/ventas") || ruta.startsWith("/pedidos")) {
            String rutaVenta = ruta.startsWith("/pedidos") ? ruta.replaceFirst("^/pedidos", "/ventas") : ruta;
            return requiereEdicion(rutaVenta, metodo, "ventas") ? "ventas_editar" : "ventas";
        }
        if (ruta.startsWith("/facturas")) {
            boolean edicion = !"GET".equalsIgnoreCase(metodo)
                    || ruta.matches("/facturas/(nueva|editar|anular)(/.*)?");
            return edicion ? "compras_editar" : "compras";
        }
        if (ruta.startsWith("/proveedores")) {
            return requiereEdicion(ruta, metodo, "proveedores") ? "proveedores_editar" : "proveedores";
        }
        if (ruta.startsWith("/clientes")) {
            return requiereEdicion(ruta, metodo, "clientes") ? "clientes_editar" : "clientes";
        }
        if (ruta.startsWith("/kardex")) return "kardex";
        if (ruta.startsWith("/caja")) return requiereEdicion(ruta, metodo, "caja") ? "caja_editar" : "caja";
        return null;
    }

    public static String inicio(String perfil, Set<String> permisos) {
        if ("administrador".equals(perfil)) return "redirect:/panel";
        if ("vendedor".equals(perfil) && permisos.contains("ventas")) {
            return permisos.contains("ventas_editar") ? "redirect:/ventas/nuevo" : "redirect:/ventas";
        }
        if ("almacen".equals(perfil) && permisos.contains("kardex")) return "redirect:/kardex";
        if ("logistico".equals(perfil) && permisos.contains("dashboard")) return "redirect:/panel";
        if (permisos.contains("dashboard")) return "redirect:/panel";
        if (permisos.contains("ventas")) return permisos.contains("ventas_editar")
                ? "redirect:/ventas/nuevo" : "redirect:/ventas";
        if (permisos.contains("catalogo")) return "redirect:/catalogo";
        if (permisos.contains("compras")) return "redirect:/facturas";
        if (permisos.contains("proveedores")) return "redirect:/proveedores";
        if (permisos.contains("kardex")) return "redirect:/kardex";
        if (permisos.contains("caja")) return "redirect:/caja";
        return "redirect:/acceso-denegado";
    }

    private static boolean requiereEdicion(String ruta, String metodo, String modulo) {
        if (!"GET".equalsIgnoreCase(metodo)) return true;
        if ("caja".equals(modulo)) return ruta.matches("/caja/pagar(/.*)?");
        return ruta.matches("/" + modulo + "/(nuevo|nueva|editar|eliminar)(/.*)?");
    }
}
