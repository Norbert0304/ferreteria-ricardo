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

import com.gruporicardo.ferreteriaricardo.model.Cliente;
import com.gruporicardo.ferreteriaricardo.repository.ClienteRepository;

@Controller
@RequestMapping("/clientes")
public class ClienteController {
    private final ClienteRepository clienteRepository;

    public ClienteController(ClienteRepository clienteRepository) {
        this.clienteRepository = clienteRepository;
    }

    @GetMapping
    public String listar(Model model) {
        prepararLista(model);
        model.addAttribute("clienteForm", new Cliente());
        model.addAttribute("modoEdicion", false);
        model.addAttribute("mostrarFormulario", false);
        return "clientes/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        prepararLista(model);
        model.addAttribute("clienteForm", new Cliente());
        model.addAttribute("modoEdicion", false);
        model.addAttribute("mostrarFormulario", true);
        return "clientes/lista";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Integer id, Model model, RedirectAttributes attributes) {
        Cliente cliente = clienteRepository.findById(id).orElse(null);
        if (cliente == null) {
            attributes.addFlashAttribute("error", "Cliente no encontrado");
            return "redirect:/clientes";
        }
        prepararLista(model);
        model.addAttribute("clienteForm", cliente);
        model.addAttribute("modoEdicion", true);
        model.addAttribute("mostrarFormulario", true);
        return "clientes/lista";
    }

    @PostMapping("/guardar")
    public String guardar(@RequestParam String nombre, @RequestParam String documento,
            @RequestParam(required = false) String telefono, @RequestParam(required = false) String email,
            RedirectAttributes attributes) {
        String documentoLimpio = documento.trim();
        if (nombre.isBlank() || !documentoLimpio.matches("(?:\\d{8}|\\d{11})")) {
            attributes.addFlashAttribute("error", "Ingrese el nombre y un DNI de 8 dígitos o RUC de 11 dígitos");
            return "redirect:/clientes/nuevo";
        }
        if (clienteRepository.existsByDocumento(documentoLimpio)) {
            attributes.addFlashAttribute("error", "Ya existe un cliente con ese documento");
            return "redirect:/clientes/nuevo";
        }
        Cliente cliente = new Cliente();
        aplicarDatos(cliente, nombre, documentoLimpio, telefono, email);
        clienteRepository.save(cliente);
        attributes.addFlashAttribute("mensaje", "Cliente registrado correctamente");
        return "redirect:/clientes";
    }

    @PostMapping("/actualizar")
    public String actualizar(@RequestParam Integer idcliente, @RequestParam String nombre,
            @RequestParam String documento, @RequestParam(required = false) String telefono,
            @RequestParam(required = false) String email, @RequestParam String estado,
            RedirectAttributes attributes) {
        Cliente cliente = clienteRepository.findById(idcliente).orElse(null);
        String documentoLimpio = documento.trim();
        if (cliente == null || nombre.isBlank() || !documentoLimpio.matches("(?:\\d{8}|\\d{11})")
                || !Set.of("Activo", "Inactivo").contains(estado)) {
            attributes.addFlashAttribute("error", "Revise los datos del cliente");
            return "redirect:/clientes";
        }
        if (clienteRepository.existsByDocumentoAndIdclienteNot(documentoLimpio, idcliente)) {
            attributes.addFlashAttribute("error", "Ese documento ya pertenece a otro cliente");
            return "redirect:/clientes";
        }
        aplicarDatos(cliente, nombre, documentoLimpio, telefono, email);
        cliente.setEstado(estado);
        clienteRepository.save(cliente);
        attributes.addFlashAttribute("mensaje", "Cliente actualizado correctamente");
        return "redirect:/clientes";
    }

    @PostMapping("/estado/{id}")
    public String cambiarEstado(@PathVariable Integer id, @RequestParam String estado,
            RedirectAttributes attributes) {
        Cliente cliente = clienteRepository.findById(id).orElse(null);
        if (cliente == null || !Set.of("Activo", "Inactivo").contains(estado)) {
            attributes.addFlashAttribute("error", "No se pudo actualizar el cliente");
        } else {
            cliente.setEstado(estado);
            clienteRepository.save(cliente);
            attributes.addFlashAttribute("mensaje", "Estado del cliente actualizado");
        }
        return "redirect:/clientes";
    }

    private void prepararLista(Model model) {
        model.addAttribute("clientes", clienteRepository.findAll());
    }

    private void aplicarDatos(Cliente cliente, String nombre, String documento, String telefono, String email) {
        cliente.setNombre(nombre.trim());
        cliente.setDocumento(documento);
        cliente.setTelefono(telefono == null ? null : telefono.trim());
        cliente.setEmail(email == null ? null : email.trim());
    }
}
