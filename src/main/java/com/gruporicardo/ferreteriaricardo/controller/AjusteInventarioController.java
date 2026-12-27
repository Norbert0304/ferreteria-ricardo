package com.gruporicardo.ferreteriaricardo.controller;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.gruporicardo.ferreteriaricardo.model.Kardex;
import com.gruporicardo.ferreteriaricardo.model.Producto;
import com.gruporicardo.ferreteriaricardo.repository.KardexRepository;
import com.gruporicardo.ferreteriaricardo.repository.ProductoRepository;

import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/almacen/ajustes")
public class AjusteInventarioController {
    private final ProductoRepository productoRepository;
    private final KardexRepository kardexRepository;

    public AjusteInventarioController(ProductoRepository productoRepository, KardexRepository kardexRepository) {
        this.productoRepository = productoRepository;
        this.kardexRepository = kardexRepository;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public String listar(Model model) {
        model.addAttribute("productos", productoRepository.findAll());
        return "almacen/ajustes";
    }

    @GetMapping("/producto/{id}")
    @Transactional(readOnly = true)
    public String formulario(@PathVariable Integer id, Model model, RedirectAttributes redirectAttributes) {
        Optional<Producto> producto = productoRepository.findById(id);
        if (producto.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Producto no encontrado");
            return "redirect:/almacen/ajustes";
        }
        model.addAttribute("producto", producto.get());
        return "almacen/ajustar";
    }

    @PostMapping("/producto/{id}")
    @Transactional
    public String guardar(@PathVariable Integer id, @RequestParam String tipo, @RequestParam Double cantidad,
            @RequestParam String motivo, RedirectAttributes redirectAttributes, HttpSession session) {
        Optional<Producto> productoBuscado = productoRepository.findByIdForUpdate(id);
        if (productoBuscado.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Producto no encontrado");
            return "redirect:/almacen/ajustes";
        }
        if (!Set.of("Entrada", "Salida").contains(tipo) || cantidad == null || !Double.isFinite(cantidad)
                || cantidad <= 0 || cantidad != Math.rint(cantidad) || motivo == null || motivo.isBlank()
                || motivo.trim().length() > 250) {
            redirectAttributes.addFlashAttribute("error", "Indique un tipo, una cantidad positiva y un motivo (máximo 250 caracteres)");
            return "redirect:/almacen/ajustes/producto/" + id;
        }

        Producto producto = productoBuscado.get();
        double nuevoStock = "Entrada".equals(tipo)
                ? producto.getStock() + cantidad
                : producto.getStock() - cantidad;
        if (!Double.isFinite(nuevoStock) || nuevoStock < 0) {
            redirectAttributes.addFlashAttribute("error", "La salida supera el stock disponible");
            return "redirect:/almacen/ajustes/producto/" + id;
        }

        producto.setStock(nuevoStock);
        productoRepository.save(producto);

        Kardex movimiento = new Kardex();
        movimiento.setProducto(producto);
        movimiento.setFecha(LocalDateTime.now());
        movimiento.setTipo(tipo);
        movimiento.setCantidad(cantidad);
        movimiento.setStockActual(nuevoStock);
        Object nombreUsuario = session.getAttribute("usuarioNombre");
        String descripcion = "Ajuste de inventario | Motivo: " + motivo.trim() + " | Usuario: "
                + (nombreUsuario == null ? "Usuario" : nombreUsuario);
        movimiento.setDescripcion(descripcion.length() <= 400 ? descripcion : descripcion.substring(0, 400));
        kardexRepository.save(movimiento);

        redirectAttributes.addFlashAttribute("mensaje", "Stock ajustado y movimiento registrado en Kardex");
        return "redirect:/almacen/ajustes";
    }
}
