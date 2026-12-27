package com.gruporicardo.ferreteriaricardo.controller;

import java.time.LocalDateTime;
import java.util.Optional;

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
@RequestMapping({"/productos", "/catalogo"})
public class ProductoController {

    private final ProductoRepository productoRepository;
    private final KardexRepository kardexRepository;

    public ProductoController(ProductoRepository productoRepository, KardexRepository kardexRepository) {
        this.productoRepository = productoRepository;
        this.kardexRepository = kardexRepository;
    }

    @GetMapping
    public String listarProductos(@RequestParam(required = false) String buscar, Model model) {
        cargarListado(buscar, model);
        return "productos/listar";
    }

    @GetMapping("/nuevo")
    public String nuevoProducto(Model model) {
        model.addAttribute("productoForm", new Producto());
        model.addAttribute("modoEdicion", false);
        return "productos/formulario";
    }

    @PostMapping("/guardar")
    @Transactional
    public String guardarProducto(@RequestParam String descripcion, @RequestParam Double costo,
            @RequestParam Double precio, @RequestParam(defaultValue = "0") Double stock,
            @RequestParam(required = false) String motivoStockInicial, RedirectAttributes redirectAttributes,
            HttpSession session) {

        if (!datosValidos(descripcion, costo, precio, stock) || stock != Math.rint(stock)) {
            redirectAttributes.addFlashAttribute("error", "Complete correctamente los datos del producto");
            return "redirect:/catalogo/nuevo";
        }
        if (stock > 0 && (motivoStockInicial == null || motivoStockInicial.isBlank()
                || motivoStockInicial.trim().length() > 250)) {
            redirectAttributes.addFlashAttribute("error", "Indique el motivo del stock inicial (máximo 250 caracteres)");
            return "redirect:/catalogo/nuevo";
        }

        Producto producto = new Producto();
        producto.setDescripcion(descripcion.trim());
        producto.setCosto(costo);
        producto.setPrecio(precio);
        producto.setStock(stock);
        productoRepository.save(producto);

        if (stock > 0) {
            guardarMovimiento(producto, "Entrada", stock,
                    "Stock inicial | Motivo: " + motivoStockInicial.trim(), session);
        }

        redirectAttributes.addFlashAttribute("mensaje", "Producto agregado al catálogo");
        return "redirect:/catalogo";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Integer id, Model model,
            RedirectAttributes redirectAttributes) {
        Optional<Producto> producto = productoRepository.findById(id);

        if (producto.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Producto no encontrado");
            return "redirect:/catalogo";
        }

        model.addAttribute("productoForm", producto.get());
        model.addAttribute("modoEdicion", true);
        return "productos/formulario";
    }

    @PostMapping("/actualizar")
    @Transactional
    public String actualizar(@RequestParam Integer idproducto, @RequestParam String descripcion,
            @RequestParam Double costo, @RequestParam Double precio,
            RedirectAttributes redirectAttributes) {
        Optional<Producto> buscado = productoRepository.findByIdForUpdate(idproducto);

        if (buscado.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Producto no encontrado");
            return "redirect:/catalogo";
        }

        Producto producto = buscado.get();
        if (!datosValidos(descripcion, costo, precio, producto.getStock())) {
            redirectAttributes.addFlashAttribute("error", "Complete correctamente los datos del producto");
            return "redirect:/catalogo/editar/" + idproducto;
        }

        producto.setDescripcion(descripcion.trim());
        producto.setCosto(costo);
        producto.setPrecio(precio);
        productoRepository.save(producto);

        redirectAttributes.addFlashAttribute("mensaje", "Producto actualizado correctamente");
        return "redirect:/catalogo";
    }

    @PostMapping("/estado/{id}")
    public String cambiarEstado(@PathVariable Integer id, @RequestParam String estado,
            RedirectAttributes redirectAttributes) {
        Producto producto = productoRepository.findById(id).orElse(null);
        if (producto == null || !java.util.Set.of("Activo", "Inactivo").contains(estado)) {
            redirectAttributes.addFlashAttribute("error", "No se pudo actualizar el estado del producto");
        } else {
            producto.setEstado(estado);
            productoRepository.save(producto);
            redirectAttributes.addFlashAttribute("mensaje", "Estado del producto actualizado");
        }
        return "redirect:/catalogo";
    }

    private void cargarListado(String buscar, Model model) {
        if (buscar != null && !buscar.isBlank()) {
            model.addAttribute("productosL", productoRepository.findByDescripcionContainingIgnoreCase(buscar));
        } else {
            model.addAttribute("productosL", productoRepository.findAll());
        }
        model.addAttribute("buscar", buscar);
    }

    private void guardarMovimiento(Producto producto, String tipo, double cantidad, String motivo, HttpSession session) {
        Kardex movimiento = new Kardex();
        movimiento.setProducto(producto);
        movimiento.setFecha(LocalDateTime.now());
        movimiento.setTipo(tipo);
        movimiento.setCantidad(cantidad);
        movimiento.setStockActual(producto.getStock());
        Object usuario = session.getAttribute("usuarioNombre");
        String descripcion = motivo + " | Usuario: " + (usuario == null ? "Usuario" : usuario);
        movimiento.setDescripcion(descripcion.length() <= 400 ? descripcion : descripcion.substring(0, 400));
        kardexRepository.save(movimiento);
    }

    private boolean datosValidos(String descripcion, Double costo, Double precio, Double stock) {
        return descripcion != null && !descripcion.isBlank() && descripcion.trim().length() <= 100
                && costo != null && Double.isFinite(costo) && costo >= 0
                && precio != null && Double.isFinite(precio) && precio >= 0
                && stock != null && Double.isFinite(stock) && stock >= 0;
    }
}
