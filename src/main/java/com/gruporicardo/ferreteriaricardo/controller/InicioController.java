package com.gruporicardo.ferreteriaricardo.controller;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.dao.DataIntegrityViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.gruporicardo.ferreteriaricardo.model.Usuario;
import com.gruporicardo.ferreteriaricardo.model.Perfil;
import com.gruporicardo.ferreteriaricardo.repository.UsuarioRepository;
import com.gruporicardo.ferreteriaricardo.repository.PerfilRepository;
import com.gruporicardo.ferreteriaricardo.security.ClaveSegura;
import com.gruporicardo.ferreteriaricardo.security.PermisosSistema;

import com.gruporicardo.ferreteriaricardo.model.Pedido;
import com.gruporicardo.ferreteriaricardo.model.Producto;
import com.gruporicardo.ferreteriaricardo.repository.FacturaCompraRepository;
import com.gruporicardo.ferreteriaricardo.repository.KardexRepository;
import com.gruporicardo.ferreteriaricardo.repository.PedidoRepository;
import com.gruporicardo.ferreteriaricardo.repository.ProductoRepository;
import org.springframework.data.domain.PageRequest;

@Controller
public class InicioController {
    private static final Logger LOGGER = LoggerFactory.getLogger(InicioController.class);

    private final ProductoRepository productoRepository;
    private final PedidoRepository pedidoRepository;
    private final KardexRepository kardexRepository;
    private final FacturaCompraRepository facturaCompraRepository;
    private final UsuarioRepository usuarioRepository;
    private final PerfilRepository perfilRepository;

    public InicioController(ProductoRepository productoRepository, PedidoRepository pedidoRepository,
            KardexRepository kardexRepository, FacturaCompraRepository facturaCompraRepository,
            UsuarioRepository usuarioRepository, PerfilRepository perfilRepository) {
        this.productoRepository = productoRepository;
        this.pedidoRepository = pedidoRepository;
        this.kardexRepository = kardexRepository;
        this.facturaCompraRepository = facturaCompraRepository;
        this.usuarioRepository = usuarioRepository;
        this.perfilRepository = perfilRepository;
    }

    @GetMapping("/")
    public String inicio() {
        return "redirect:/login";
    }

    @GetMapping("/login")
    public String login(@RequestParam(required = false) String inactivo, Model model) {
        if (inactivo != null) model.addAttribute("error", "La cuenta está inactiva o ya no existe");
        return "index";
    }

    @PostMapping("/login")
    public String validarLogin(@RequestParam String username, @RequestParam String password,
            jakarta.servlet.http.HttpServletRequest request, Model model) {
        if (username.isBlank() || password.isBlank()) {
            model.addAttribute("error", "Ingrese usuario y contraseña");
            return "index";
        }
        Usuario usuario = usuarioRepository.findByUsuarioIgnoreCase(username.trim()).orElse(null);
        if (usuario == null || !"Activo".equals(usuario.getEstado()) || !ClaveSegura.coincide(password, usuario.getClave())) {
            model.addAttribute("error", "Usuario o contraseña incorrectos");
            return "index";
        }
        if (request.getSession(false) != null) request.getSession(false).invalidate();
        var session = request.getSession(true);
        session.setAttribute("usuarioId", usuario.getIdusuario());
        session.setAttribute("usuarioNombre", usuario.getNombres() + " " + usuario.getApellidos());
        session.setAttribute("usuarioPerfil", usuario.getPerfil());
        Set<String> permisos = PermisosSistema.porPerfil(usuario.getPerfil());
        java.util.Optional<Perfil> perfilActual = perfilRepository.findById(usuario.getPerfil());
        if (perfilActual.isPresent()) permisos = perfilActual.get().getPermisos();
        return PermisosSistema.inicio(usuario.getPerfil(), permisos);
    }

    @GetMapping("/registro")
    public String registro(Model model) {
        model.addAttribute("perfiles", perfilesDisponiblesRegistro());
        return "registro";
    }

    @PostMapping("/registro")
    public String registrar(@RequestParam String dni, @RequestParam String nombres,
            @RequestParam String apellidos, @RequestParam String usuario, @RequestParam String clave,
            @RequestParam String perfil, RedirectAttributes redirectAttributes, Model model) {
        String dniLimpio = dni.trim();
        String usuarioLimpio = usuario.trim();
        if (!dniLimpio.matches("\\d{8}")) {
            model.addAttribute("error", "El DNI debe tener exactamente 8 dígitos");
            model.addAttribute("perfiles", perfilesDisponiblesRegistro());
            return "registro";
        }
        if (nombres.isBlank() || apellidos.isBlank() || usuarioLimpio.isBlank() || clave.length() < 8) {
            model.addAttribute("error", "Complete todos los campos y use una contraseña de al menos 8 caracteres");
            model.addAttribute("perfiles", perfilesDisponiblesRegistro());
            return "registro";
        }
        if ("cliente".equals(perfil) || "administrador".equals(perfil) || !perfilRepository.existsById(perfil)) {
            model.addAttribute("error", "Seleccione un perfil válido");
            model.addAttribute("perfiles", perfilesDisponiblesRegistro());
            return "registro";
        }
        if (usuarioRepository.existsByDni(dniLimpio)) {
            model.addAttribute("error", "Ya existe una cuenta registrada con ese DNI");
            model.addAttribute("perfiles", perfilesDisponiblesRegistro());
            return "registro";
        }
        if (usuarioRepository.existsByUsuarioIgnoreCase(usuarioLimpio)) {
            model.addAttribute("error", "Ese nombre de usuario ya está registrado");
            model.addAttribute("perfiles", perfilesDisponiblesRegistro());
            return "registro";
        }
        Usuario nuevo = new Usuario();
        nuevo.setDni(dniLimpio);
        nuevo.setNombres(nombres.trim());
        nuevo.setApellidos(apellidos.trim());
        nuevo.setUsuario(usuarioLimpio);
        nuevo.setClave(ClaveSegura.codificar(clave));
        nuevo.setPerfil(perfil);
        nuevo.setEstado("Activo");
        try {
            usuarioRepository.save(nuevo);
        } catch (DataIntegrityViolationException ex) {
            LOGGER.error("No se pudo registrar la cuenta con usuario {}", usuarioLimpio, ex);
            model.addAttribute("dniRegistro", dniLimpio);
            model.addAttribute("nombresRegistro", nombres.trim());
            model.addAttribute("apellidosRegistro", apellidos.trim());
            model.addAttribute("usuarioRegistro", usuarioLimpio);
            model.addAttribute("perfilRegistro", perfil);
            model.addAttribute("error", "No se pudo guardar el usuario. Revise los datos y la configuración de la base de datos");
            model.addAttribute("perfiles", perfilesDisponiblesRegistro());
            return "registro";
        }
        redirectAttributes.addFlashAttribute("mensaje", "Cuenta creada. Inicie sesión con sus credenciales");
        return "redirect:/login";
    }

    @GetMapping("/logout")
    public String cerrarSesion(jakarta.servlet.http.HttpServletRequest request) {
        if (request.getSession(false) != null) request.getSession(false).invalidate();
        return "redirect:/login";
    }

    @GetMapping("/acceso-denegado")
    public String accesoDenegado() { return "acceso-denegado"; }

    private java.util.List<Perfil> perfilesDisponiblesRegistro() {
        return perfilRepository.findAll().stream()
                .filter(perfil -> !"administrador".equals(perfil.getNombre()) && !"cliente".equals(perfil.getNombre()))
                .toList();
    }

    @GetMapping("/panel")
    public String panel(Model model) {
        long totalProductos = productoRepository.count();
        List<Pedido> pedidos = pedidoRepository.findAll();
        long totalVentas = pedidos.stream().filter(pedido -> !"Cancelado".equals(pedido.getEstado())).count();
        long totalCompras = facturaCompraRepository.countActivas();
        long totalMovimientos = kardexRepository.count();
        long stockBajo = 0;
        long sinStock = 0;
        long sinPrecioVenta = 0;
        double montoVentas = 0;
        double montoCompras = facturaCompraRepository.sumarTotalesActivos();
        double valorInventario = 0;
        double ventasHoy = 0;
        double comprasHoy = facturaCompraRepository.sumarTotalesActivosPorFecha(LocalDate.now());
        LocalDate hoy = LocalDate.now();

        for (Producto producto : productoRepository.findAll()) {
            if (producto.getStock() <= 5) {
                stockBajo++;
            }
            if (producto.getStock() <= 0) {
                sinStock++;
            }
            if (producto.getPrecio() <= 0) {
                sinPrecioVenta++;
            }
            valorInventario = valorInventario + (producto.getCosto() * producto.getStock());
        }

        for (Pedido pedido : pedidos) {
            if ("Cancelado".equals(pedido.getEstado())) continue;
            montoVentas = montoVentas + pedido.getTotal();
            if (pedido.getFecha() != null && pedido.getFecha().toLocalDate().equals(hoy)) {
                ventasHoy = ventasHoy + pedido.getTotal();
            }
        }

        model.addAttribute("totalProductos", totalProductos);
        model.addAttribute("totalVentas", totalVentas);
        model.addAttribute("totalCompras", totalCompras);
        model.addAttribute("totalMovimientos", totalMovimientos);
        model.addAttribute("stockBajo", stockBajo);
        model.addAttribute("sinStock", sinStock);
        model.addAttribute("sinPrecioVenta", sinPrecioVenta);
        model.addAttribute("montoVentas", montoVentas);
        model.addAttribute("montoCompras", montoCompras);
        model.addAttribute("valorInventario", valorInventario);
        model.addAttribute("ventasHoy", ventasHoy);
        model.addAttribute("comprasHoy", comprasHoy);
        model.addAttribute("ultimasVentas", pedidoRepository.findTop5ByOrderByFechaDesc());
        model.addAttribute("ultimasCompras", facturaCompraRepository.ultimasActivas(PageRequest.of(0, 5)));
        return "dashboard";
    }
}
