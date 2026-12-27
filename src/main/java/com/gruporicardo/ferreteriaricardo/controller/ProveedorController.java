package com.gruporicardo.ferreteriaricardo.controller;

import java.util.Set;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import com.gruporicardo.ferreteriaricardo.model.Proveedor;
import com.gruporicardo.ferreteriaricardo.repository.ProveedorRepository;

@Controller
@RequestMapping("/proveedores")
public class ProveedorController {
    private final ProveedorRepository proveedorRepository;

    public ProveedorController(ProveedorRepository proveedorRepository) {
        this.proveedorRepository = proveedorRepository;
    }

    @GetMapping
    public String listar(Model model) {
        prepararLista(model);
        model.addAttribute("proveedorForm", new Proveedor());
        model.addAttribute("modoEdicion", false);
        model.addAttribute("mostrarFormulario", false);
        return "proveedores/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        prepararLista(model);
        model.addAttribute("proveedorForm", new Proveedor());
        model.addAttribute("modoEdicion", false);
        model.addAttribute("mostrarFormulario", true);
        return "proveedores/lista";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Integer id, Model model, RedirectAttributes redirectAttributes) {
        Proveedor proveedor = proveedorRepository.findById(id).orElse(null);
        if (proveedor == null) {
            redirectAttributes.addFlashAttribute("error", "Proveedor no encontrado");
            return "redirect:/proveedores";
        }
        prepararLista(model);
        model.addAttribute("proveedorForm", proveedor);
        model.addAttribute("modoEdicion", true);
        model.addAttribute("mostrarFormulario", true);
        return "proveedores/lista";
    }

    @PostMapping("/guardar")
    public String guardar(@RequestParam String razonSocial, @RequestParam String ruc,
            @RequestParam(required = false) String telefono, @RequestParam(required = false) String email,
            RedirectAttributes redirectAttributes) {
        String rucLimpio = ruc.trim();
        if (razonSocial.isBlank() || !rucLimpio.matches("\\d{11}")) {
            redirectAttributes.addFlashAttribute("error", "Ingrese la razón social y un RUC de 11 dígitos");
            return "redirect:/proveedores/nuevo";
        }
        if (proveedorRepository.existsByRuc(rucLimpio)) {
            redirectAttributes.addFlashAttribute("error", "Ya existe un proveedor con ese RUC");
            return "redirect:/proveedores/nuevo";
        }
        Proveedor proveedor = new Proveedor();
        aplicarDatos(proveedor, razonSocial, rucLimpio, telefono, email);
        proveedorRepository.save(proveedor);
        redirectAttributes.addFlashAttribute("mensaje", "Proveedor registrado correctamente");
        return "redirect:/proveedores";
    }

    @PostMapping("/actualizar")
    public String actualizar(@RequestParam Integer idproveedor, @RequestParam String razonSocial,
            @RequestParam String ruc, @RequestParam(required = false) String telefono,
            @RequestParam(required = false) String email, @RequestParam String estado,
            RedirectAttributes redirectAttributes) {
        Proveedor proveedor = proveedorRepository.findById(idproveedor).orElse(null);
        String rucLimpio = ruc.trim();
        if (proveedor == null || razonSocial.isBlank() || !rucLimpio.matches("\\d{11}")
                || !Set.of("Activo", "Inactivo").contains(estado)) {
            redirectAttributes.addFlashAttribute("error", "Revise los datos del proveedor");
            return "redirect:/proveedores";
        }
        if (proveedorRepository.existsByRucAndIdproveedorNot(rucLimpio, idproveedor)) {
            redirectAttributes.addFlashAttribute("error", "Ese RUC ya pertenece a otro proveedor");
            return "redirect:/proveedores";
        }
        aplicarDatos(proveedor, razonSocial, rucLimpio, telefono, email);
        proveedor.setEstado(estado);
        proveedorRepository.save(proveedor);
        redirectAttributes.addFlashAttribute("mensaje", "Proveedor actualizado correctamente");
        return "redirect:/proveedores";
    }

    @PostMapping("/estado/{id}")
    public String cambiarEstado(@PathVariable Integer id, @RequestParam String estado,
            RedirectAttributes redirectAttributes) {
        Proveedor proveedor = proveedorRepository.findById(id).orElse(null);
        if (proveedor == null || !Set.of("Activo", "Inactivo").contains(estado)) {
            redirectAttributes.addFlashAttribute("error", "No se pudo actualizar el proveedor");
        } else {
            proveedor.setEstado(estado);
            proveedorRepository.save(proveedor);
            redirectAttributes.addFlashAttribute("mensaje", "Estado del proveedor actualizado");
        }
        return "redirect:/proveedores";
    }

    private void prepararLista(Model model) {
        model.addAttribute("proveedores", proveedorRepository.findAll());
    }

    private void aplicarDatos(Proveedor proveedor, String razonSocial, String ruc, String telefono, String email) {
        proveedor.setRazonSocial(razonSocial.trim());
        proveedor.setRuc(ruc);
        proveedor.setTelefono(telefono == null ? null : telefono.trim());
        proveedor.setEmail(email == null ? null : email.trim());
    }
}
