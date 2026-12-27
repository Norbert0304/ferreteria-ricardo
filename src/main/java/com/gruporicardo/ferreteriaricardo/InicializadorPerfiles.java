package com.gruporicardo.ferreteriaricardo;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import com.gruporicardo.ferreteriaricardo.model.Perfil;
import com.gruporicardo.ferreteriaricardo.model.Usuario;
import com.gruporicardo.ferreteriaricardo.repository.PerfilRepository;
import com.gruporicardo.ferreteriaricardo.security.PermisosSistema;

@Configuration
public class InicializadorPerfiles {
    @Bean
    CommandLineRunner cargarPerfiles(PerfilRepository perfiles,
            com.gruporicardo.ferreteriaricardo.repository.UsuarioRepository usuarios, JdbcTemplate jdbcTemplate) {
        return args -> {
            permitirPerfilCompartido(jdbcTemplate);
            eliminarPermisosIndividualesObsoletos(jdbcTemplate);
            migrarDatosDelivery(jdbcTemplate);
            migrarEstadosCompras(jdbcTemplate);
            for (String nombre : new String[] {"vendedor", "almacen", "logistico", "administrador"}) {
                if (!perfiles.existsById(nombre)) perfiles.save(new Perfil(nombre));
            }
            for (Usuario usuario : usuarios.findAll()) {
                if ("cliente".equals(usuario.getPerfil())) {
                    usuario.setPerfil("vendedor");
                    usuarios.save(usuario);
                }
            }
            if (perfiles.existsById("cliente")) perfiles.deleteById("cliente");
            for (Perfil perfil : perfiles.findAll()) {
                if (!perfil.isPermisosConfigurados()) {
                    perfil.setPermisos(PermisosSistema.porPerfil(perfil.getNombre()));
                    perfil.setPermisosConfigurados(true);
                }
                if (perfil.getVersionPermisos() < 1) {
                    if ("vendedor".equals(perfil.getNombre())) {
                        perfil.getPermisos().addAll(java.util.Set.of("caja", "caja_editar"));
                    }
                    perfil.setPermisos(PermisosSistema.normalizar(perfil.getPermisos()));
                    perfil.setVersionPermisos(1);
                }
                if (perfil.getVersionPermisos() < 2) {
                    if ("vendedor".equals(perfil.getNombre())) {
                        perfil.getPermisos().add("ventas_entregas_editar");
                    }
                    perfil.getPermisos().remove("logistica_editar");
                    if ("almacen".equals(perfil.getNombre())) perfil.getPermisos().remove("logistica");
                    perfil.setPermisos(PermisosSistema.normalizar(perfil.getPermisos()));
                    perfil.setVersionPermisos(2);
                }
                if (perfil.getVersionPermisos() < 3) {
                    perfil.getPermisos().remove("logistica");
                    perfil.getPermisos().remove("logistica_editar");
                    perfil.setPermisos(PermisosSistema.normalizar(perfil.getPermisos()));
                    perfil.setVersionPermisos(3);
                }
                if (perfil.getVersionPermisos() < 4) {
                    if ("almacen".equals(perfil.getNombre())) perfil.getPermisos().add("inventario_ajustes");
                    perfil.setVersionPermisos(4);
                }
                perfiles.save(perfil);
            }
        };
    }

    private void permitirPerfilCompartido(JdbcTemplate jdbcTemplate) {
        Integer indiceNoUnico = jdbcTemplate.queryForObject(
                "SELECT COUNT(DISTINCT INDEX_NAME) FROM INFORMATION_SCHEMA.STATISTICS "
                        + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'usuarios' "
                        + "AND COLUMN_NAME = 'perfil' AND SEQ_IN_INDEX = 1 AND NON_UNIQUE = 1",
                Integer.class);
        if (indiceNoUnico == null || indiceNoUnico == 0) {
            jdbcTemplate.execute("CREATE INDEX idx_usuarios_perfil ON usuarios (perfil)");
        }
        var indicesUnicos = jdbcTemplate.queryForList(
                "SELECT INDEX_NAME FROM INFORMATION_SCHEMA.STATISTICS "
                        + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'usuarios' AND NON_UNIQUE = 0 "
                        + "GROUP BY INDEX_NAME HAVING COUNT(*) = 1 AND MAX(COLUMN_NAME) = 'perfil'",
                String.class);
        for (String indice : indicesUnicos) {
            String nombreSeguro = indice.replace("`", "``");
            jdbcTemplate.execute("ALTER TABLE usuarios DROP INDEX `" + nombreSeguro + "`");
        }
    }

    private void eliminarPermisosIndividualesObsoletos(JdbcTemplate jdbcTemplate) {
        Integer columnasObsoletas = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS "
                        + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'usuarios' "
                        + "AND COLUMN_NAME = 'permisos_configurados'",
                Integer.class);
        if (columnasObsoletas != null && columnasObsoletas > 0) {
            jdbcTemplate.execute("ALTER TABLE usuarios DROP COLUMN permisos_configurados");
        }
    }

    private void migrarDatosDelivery(JdbcTemplate jdbcTemplate) {
        if (columnaExiste(jdbcTemplate, "requiere_transporte") && columnaExiste(jdbcTemplate, "requiere_entrega")) {
            jdbcTemplate.execute("UPDATE pedidos SET requiere_entrega = TRUE WHERE requiere_transporte = TRUE");
        }
        if (columnaExiste(jdbcTemplate, "transportista") && columnaExiste(jdbcTemplate, "repartidor")) {
            jdbcTemplate.execute("UPDATE pedidos SET repartidor = transportista WHERE repartidor IS NULL AND transportista IS NOT NULL");
        }
        if (columnaExiste(jdbcTemplate, "placa_transporte") && columnaExiste(jdbcTemplate, "vehiculo_entrega")) {
            jdbcTemplate.execute("UPDATE pedidos SET vehiculo_entrega = placa_transporte WHERE vehiculo_entrega IS NULL AND placa_transporte IS NOT NULL");
        }
        if (columnaExiste(jdbcTemplate, "estado_logistico") && columnaExiste(jdbcTemplate, "estado_entrega")) {
            jdbcTemplate.execute("UPDATE pedidos SET estado_entrega = estado_logistico WHERE estado_entrega IS NULL AND estado_logistico IS NOT NULL");
            jdbcTemplate.execute("UPDATE pedidos SET estado_entrega = 'Pendiente de programación' "
                    + "WHERE estado_entrega = 'Preparado' AND EXISTS "
                    + "(SELECT 1 FROM pagos WHERE pagos.idpedido = pedidos.idpedido)");
        }
    }

    private boolean columnaExiste(JdbcTemplate jdbcTemplate, String columna) {
        return columnaExiste(jdbcTemplate, "pedidos", columna);
    }

    private void migrarEstadosCompras(JdbcTemplate jdbcTemplate) {
        if (columnaExiste(jdbcTemplate, "facturas_compra", "estado")) {
            jdbcTemplate.execute("UPDATE facturas_compra SET estado = 'Activa' WHERE estado IS NULL OR estado = ''");
        }
    }

    private boolean columnaExiste(JdbcTemplate jdbcTemplate, String tabla, String columna) {
        Integer cantidad = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() "
                        + "AND TABLE_NAME = ? AND COLUMN_NAME = ?",
                Integer.class, tabla, columna);
        return cantidad != null && cantidad > 0;
    }
}
