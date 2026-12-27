package com.gruporicardo.ferreteriaricardo.controller;

import java.util.Set;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.gruporicardo.ferreteriaricardo.model.Usuario;
import com.gruporicardo.ferreteriaricardo.repository.UsuarioRepository;
import com.gruporicardo.ferreteriaricardo.repository.PerfilRepository;
import com.gruporicardo.ferreteriaricardo.security.ClaveSegura;
import com.gruporicardo.ferreteriaricardo.security.PermisosSistema;
import com.gruporicardo.ferreteriaricardo.model.Perfil;

@Controller
@RequestMapping("/usuarios")
public class UsuarioController {
    private final UsuarioRepository usuarioRepository;
    private final PerfilRepository perfilRepository;

    public UsuarioController(UsuarioRepository usuarioRepository, PerfilRepository perfilRepository) {
        this.usuarioRepository = usuarioRepository;
        this.perfilRepository = perfilRepository;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("usuarios", usuarioRepository.findAll());
        return "usuarios/lista";
    }

    @GetMapping("/editar/{id}")
    public String editar(@org.springframework.web.bind.annotation.PathVariable Integer id, Model model,
            RedirectAttributes redirectAttributes) {
        Usuario usuario = usuarioRepository.findById(id).orElse(null);
        if (usuario == null) {
            redirectAttributes.addFlashAttribute("error", "Usuario no encontrado");
            return "redirect:/usuarios";
        }
        model.addAttribute("usuarioForm", usuario);
        model.addAttribute("perfiles", perfilRepository.findAll());
        return "usuarios/editar";
    }

    @GetMapping("/perfiles")
    public String listarPerfiles(Model model) {
        model.addAttribute("perfiles", perfilRepository.findAll());
        return "usuarios/perfiles";
    }

    @GetMapping("/perfiles/{nombre}/permisos")
    public String permisosPerfil(@org.springframework.web.bind.annotation.PathVariable String nombre, Model model,
            RedirectAttributes redirectAttributes) {
        Perfil perfil = perfilRepository.findById(nombre).orElse(null);
        if (perfil == null) {
            redirectAttributes.addFlashAttribute("error", "Perfil no encontrado");
            return "redirect:/usuarios/perfiles";
        }
        model.addAttribute("perfil", perfil);
        model.addAttribute("modulos", PermisosSistema.modulos());
        model.addAttribute("permisos", "administrador".equals(perfil.getNombre())
                ? PermisosSistema.todos() : perfil.getPermisos());
        return "usuarios/permisos";
    }

    @PostMapping("/actualizar")
    public String actualizar(@RequestParam Integer idusuario, @RequestParam String dni,
            @RequestParam String nombres, @RequestParam String apellidos, @RequestParam String usuario,
            @RequestParam String perfil, @RequestParam String estado, @RequestParam(required = false) String clave,
            RedirectAttributes redirectAttributes) {
        Usuario existente = usuarioRepository.findById(idusuario).orElse(null);
        if (existente == null) {
            redirectAttributes.addFlashAttribute("error", "Usuario no encontrado");
            return "redirect:/usuarios";
        }
        String dniLimpio = dni.trim();
        String usuarioLimpio = usuario.trim();
        if (!dniLimpio.matches("\\d{8}") || nombres.isBlank() || apellidos.isBlank() || usuarioLimpio.isBlank()
                || "cliente".equals(perfil) || !perfilRepository.existsById(perfil) || !Set.of("Activo", "Inactivo").contains(estado)) {
            redirectAttributes.addFlashAttribute("error", "Revise los datos del usuario");
            return "redirect:/usuarios";
        }
        if (usuarioRepository.existsByDniAndIdusuarioNot(dniLimpio, idusuario)
                || usuarioRepository.existsByUsuarioIgnoreCaseAndIdusuarioNot(usuarioLimpio, idusuario)) {
            redirectAttributes.addFlashAttribute("error", "El DNI o nombre de usuario ya pertenece a otra cuenta");
            return "redirect:/usuarios";
        }
        if (clave != null && !clave.isBlank() && clave.length() < 8) {
            redirectAttributes.addFlashAttribute("error", "La nueva contraseña debe tener al menos 8 caracteres");
            return "redirect:/usuarios";
        }
        existente.setDni(dniLimpio);
        existente.setNombres(nombres.trim());
        existente.setApellidos(apellidos.trim());
        existente.setUsuario(usuarioLimpio);
        existente.setPerfil(perfil);
        existente.setEstado(estado);
        if (clave != null && !clave.isBlank()) existente.setClave(ClaveSegura.codificar(clave));
        usuarioRepository.save(existente);
        redirectAttributes.addFlashAttribute("mensaje", "Usuario actualizado correctamente");
        return "redirect:/usuarios";
    }

    @PostMapping("/perfiles/permisos")
    public String guardarPermisos(@RequestParam String nombrePerfil,
            @RequestParam(required = false) String[] permisos, RedirectAttributes redirectAttributes) {
        Perfil perfil = perfilRepository.findById(nombrePerfil).orElse(null);
        if (perfil == null) {
            redirectAttributes.addFlashAttribute("error", "Perfil no encontrado");
            return "redirect:/usuarios/perfiles";
        }
        if ("administrador".equals(perfil.getNombre())) {
            redirectAttributes.addFlashAttribute("error", "El administrador conserva todos los permisos");
            return "redirect:/usuarios/perfiles";
        }
        Set<String> seleccionados = new java.util.LinkedHashSet<>();
        if (permisos != null) seleccionados.addAll(java.util.Arrays.asList(permisos));
        perfil.setPermisos(PermisosSistema.normalizar(seleccionados));
        perfil.setPermisosConfigurados(true);
        perfilRepository.save(perfil);
        redirectAttributes.addFlashAttribute("mensaje", "Permisos del perfil actualizados");
        return "redirect:/usuarios/perfiles";
    }

    @PostMapping("/estado")
    public String cambiarEstado(@RequestParam Integer idusuario, @RequestParam String estado,
            RedirectAttributes redirectAttributes) {
        Usuario usuario = usuarioRepository.findById(idusuario).orElse(null);
        if (usuario == null || !Set.of("Activo", "Inactivo").contains(estado)) {
            redirectAttributes.addFlashAttribute("error", "No se pudo actualizar el estado del usuario");
        } else {
            usuario.setEstado(estado);
            usuarioRepository.save(usuario);
            redirectAttributes.addFlashAttribute("mensaje", "Estado del usuario actualizado");
        }
        return "redirect:/usuarios";
    }
}
