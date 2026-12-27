package com.gruporicardo.ferreteriaricardo.security;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import com.gruporicardo.ferreteriaricardo.model.Usuario;
import com.gruporicardo.ferreteriaricardo.repository.UsuarioRepository;
import com.gruporicardo.ferreteriaricardo.repository.PerfilRepository;
import com.gruporicardo.ferreteriaricardo.model.Perfil;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@Component
public class AutenticacionInterceptor implements HandlerInterceptor {
    private final UsuarioRepository usuarioRepository;
    private final PerfilRepository perfilRepository;

    public AutenticacionInterceptor(UsuarioRepository usuarioRepository, PerfilRepository perfilRepository) {
        this.usuarioRepository = usuarioRepository;
        this.perfilRepository = perfilRepository;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        HttpSession session = request.getSession(false);
        Object id = session == null ? null : session.getAttribute("usuarioId");
        if (!(id instanceof Integer)) {
            response.sendRedirect("/login");
            return false;
        }
        Integer usuarioId = (Integer) id;
        Usuario usuario = usuarioRepository.findById(usuarioId).orElse(null);
        if (usuario == null || !"Activo".equals(usuario.getEstado())) {
            if (session != null) session.invalidate();
            response.sendRedirect("/login?inactivo");
            return false;
        }
        request.setAttribute("usuarioActual", usuario);
        HttpSession sesionActiva = request.getSession(true);
        boolean administrador = "administrador".equals(usuario.getPerfil());
        java.util.Set<String> permisos;
        if (administrador) {
            permisos = PermisosSistema.todos();
        } else {
            java.util.Optional<Perfil> perfilActual = perfilRepository.findById(usuario.getPerfil());
            permisos = perfilActual.isPresent() ? perfilActual.get().getPermisos()
                    : java.util.Collections.emptySet();
        }
        sesionActiva.setAttribute("usuarioPermisos", permisos);
        sesionActiva.setAttribute("usuarioPerfil", usuario.getPerfil());
        sesionActiva.setAttribute("usuarioInicio", PermisosSistema.inicio(usuario.getPerfil(), permisos)
                .replace("redirect:", ""));
        String requerido = PermisosSistema.requerido(request.getRequestURI(), request.getMethod());
        boolean permitido;
        if ("usuarios".equals(requerido)) {
            permitido = administrador;
        } else if ("comprobante_venta".equals(requerido)) {
            permitido = administrador || permisos.contains("ventas") || permisos.contains("caja");
        } else {
            permitido = administrador || "sesion".equals(requerido)
                    || (requerido != null && permisos.contains(requerido));
        }
        if (!permitido) {
            response.sendRedirect("/acceso-denegado");
            return false;
        }
        return true;
    }
}
