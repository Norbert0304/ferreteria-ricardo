package com.gruporicardo.ferreteriaricardo.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Controller;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.gruporicardo.ferreteriaricardo.model.FacturaCompra;
import com.gruporicardo.ferreteriaricardo.model.FacturaCompraDetalle;
import com.gruporicardo.ferreteriaricardo.model.Kardex;
import com.gruporicardo.ferreteriaricardo.model.Producto;
import com.gruporicardo.ferreteriaricardo.model.Proveedor;
import com.gruporicardo.ferreteriaricardo.repository.FacturaCompraRepository;
import com.gruporicardo.ferreteriaricardo.repository.FacturaCompraDetalleRepository;
import com.gruporicardo.ferreteriaricardo.repository.KardexRepository;
import com.gruporicardo.ferreteriaricardo.repository.ProductoRepository;
import com.gruporicardo.ferreteriaricardo.repository.ProveedorRepository;

import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/facturas")
public class FacturaCompraController {

    private final FacturaCompraRepository facturaCompraRepository;
    private final FacturaCompraDetalleRepository facturaCompraDetalleRepository;
    private final ProductoRepository productoRepository;
    private final KardexRepository kardexRepository;
    private final ProveedorRepository proveedorRepository;

    public FacturaCompraController(FacturaCompraRepository facturaCompraRepository,
            FacturaCompraDetalleRepository facturaCompraDetalleRepository, ProductoRepository productoRepository,
            KardexRepository kardexRepository, ProveedorRepository proveedorRepository) {
        this.facturaCompraRepository = facturaCompraRepository;
        this.facturaCompraDetalleRepository = facturaCompraDetalleRepository;
        this.productoRepository = productoRepository;
        this.kardexRepository = kardexRepository;
        this.proveedorRepository = proveedorRepository;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("facturas", facturaCompraRepository.findAll());
        return "facturas/lista";
    }

    @GetMapping("/nueva")
    public String nueva(@RequestParam(required = false) String numeroFactura,
            @RequestParam(required = false) Integer proveedorId,
            @RequestParam(required = false) String fechaFactura, @RequestParam(required = false) Integer[] productoIds,
            @RequestParam(required = false) Integer[] cantidades, @RequestParam(required = false) Double[] costos,
            @RequestParam(required = false) Double[] preciosVenta, Model model) {
        Optional<Proveedor> proveedor = proveedorId == null ? Optional.empty() : proveedorRepository.findById(proveedorId);
        prepararFormulario(model, numeroFactura, proveedorId,
                proveedor.map(proveedorActual -> proveedorActual == null ? "" : proveedorActual.getRazonSocial())
                        .orElse(""),
                proveedor.map(proveedorActual -> proveedorActual == null ? "" : proveedorActual.getRuc())
                        .orElse(""),
                fechaFactura, productoIds, cantidades,
                mapaDecimales(productoIds, costos), mapaDecimales(productoIds, preciosVenta), false);
        return "facturas/formulario";
    }

    @PostMapping("/precios")
    public String precios(@RequestParam String numeroFactura, @RequestParam Integer proveedorId,
            @RequestParam String fechaFactura,
            @RequestParam("productoIds") Integer[] productoIds, @RequestParam("cantidades") Integer[] cantidades,
            Model model, RedirectAttributes redirectAttributes) {

        Optional<Proveedor> proveedorBuscado = proveedorActivo(proveedorId);
        if (numeroFactura.isBlank() || proveedorBuscado.isEmpty() || fechaFactura.isBlank()) {
            redirectAttributes.addFlashAttribute("error", "Complete los datos de la factura de compra");
            return "redirect:/facturas/nueva";
        }
        Proveedor proveedorSeleccionado = proveedorBuscado.orElseThrow();
        numeroFactura = numeroFactura.trim();
        if (facturaDuplicada(proveedorSeleccionado.getRuc(), numeroFactura, null)) {
            prepararFormulario(model, numeroFactura, proveedorId, proveedorSeleccionado.getRazonSocial(),
                    proveedorSeleccionado.getRuc(), fechaFactura, productoIds, cantidades,
                    new HashMap<Integer, Double>(), new HashMap<Integer, Double>(), false);
            model.addAttribute("error", "Ya existe una factura con ese número para el proveedor seleccionado");
            return "facturas/formulario";
        }

        List<Producto> seleccionados = productosSeleccionados(productoIds, cantidades);

        if (seleccionados.isEmpty()) {
            prepararFormulario(model, numeroFactura, proveedorId, proveedorSeleccionado.getRazonSocial(),
                    proveedorSeleccionado.getRuc(), fechaFactura, productoIds, cantidades,
                    new HashMap<Integer, Double>(), new HashMap<Integer, Double>(), false);
            model.addAttribute("error", "Seleccione al menos un producto enlistado con cantidad mayor a cero");
            return "facturas/formulario";
        }

        model.addAttribute("numeroFactura", numeroFactura);
        model.addAttribute("proveedorId", proveedorId);
        model.addAttribute("proveedor", proveedorSeleccionado.getRazonSocial());
        model.addAttribute("rucProveedor", proveedorSeleccionado.getRuc());
        model.addAttribute("fechaFactura", fechaFactura);
        model.addAttribute("productosSeleccionados", seleccionados);
        model.addAttribute("cantidadMap", mapaCantidades(productoIds, cantidades));
        model.addAttribute("costoMap", new HashMap<Integer, Double>());
        model.addAttribute("precioMap", new HashMap<Integer, Double>());
        return "facturas/precios";
    }

    @PostMapping("/confirmar-precios")
    public String confirmarPrecios(@RequestParam String numeroFactura, @RequestParam Integer proveedorId,
            @RequestParam String fechaFactura,
            @RequestParam("productoIds") Integer[] productoIds, @RequestParam("cantidades") Integer[] cantidades,
            @RequestParam("costos") Double[] costos, @RequestParam("preciosVenta") Double[] preciosVenta,
            Model model) {

        Optional<Proveedor> proveedorBuscado = proveedorRepository.findById(proveedorId);
        numeroFactura = numeroFactura.trim();
        boolean duplicada = proveedorBuscado.isPresent()
                && facturaDuplicada(proveedorBuscado.get().getRuc(), numeroFactura, null);
        boolean preciosValidos = preciosCompletos(productoIds, cantidades, costos, preciosVenta);
        if (proveedorBuscado.isEmpty() || !preciosValidos || duplicada) {
            if (proveedorBuscado.isEmpty()) {
                model.addAttribute("error", "Seleccione un proveedor válido");
            } else if (duplicada) {
                model.addAttribute("error", "Ya existe una factura con ese número para el proveedor seleccionado");
            }
            model.addAttribute("proveedorId", proveedorId);
            model.addAttribute("numeroFactura", numeroFactura);
            model.addAttribute("proveedor", proveedorBuscado
                    .map(proveedorActual -> proveedorActual == null ? "" : proveedorActual.getRazonSocial())
                    .orElse(""));
            model.addAttribute("rucProveedor", proveedorBuscado
                    .map(proveedorActual -> proveedorActual == null ? "" : proveedorActual.getRuc()).orElse(""));
            model.addAttribute("fechaFactura", fechaFactura);
            model.addAttribute("productosSeleccionados", productosSeleccionados(productoIds, cantidades));
            model.addAttribute("cantidadMap", mapaCantidades(productoIds, cantidades));
            model.addAttribute("costoMap", mapaDecimales(productoIds, costos));
            model.addAttribute("precioMap", mapaDecimales(productoIds, preciosVenta));
            if (proveedorBuscado.isPresent() && !duplicada && !preciosValidos) {
                model.addAttribute("error", "Complete el costo de compra y precio de venta de todos los productos");
            }
            return "facturas/precios";
        }

        Proveedor proveedorSeleccionado = proveedorBuscado.orElseThrow();
        prepararFormulario(model, numeroFactura, proveedorId, proveedorSeleccionado.getRazonSocial(),
                proveedorSeleccionado.getRuc(), fechaFactura, productoIds, cantidades,
                mapaDecimales(productoIds, costos), mapaDecimales(productoIds, preciosVenta), true);
        return "facturas/formulario";
    }

    @PostMapping("/guardar")
    @Transactional
    public String guardar(@RequestParam String numeroFactura, @RequestParam Integer proveedorId,
            @RequestParam String fechaFactura,
            @RequestParam("productoIds") Integer[] productoIds, @RequestParam("cantidades") Integer[] cantidades,
            @RequestParam("costos") Double[] costos, @RequestParam("preciosVenta") Double[] preciosVenta,
            RedirectAttributes redirectAttributes) {

        Optional<Proveedor> proveedorBuscado = proveedorRepository.findByIdForUpdate(proveedorId)
                .filter(proveedor -> "Activo".equals(proveedor.getEstado()));
        if (numeroFactura.isBlank() || proveedorBuscado.isEmpty() || fechaFactura.isBlank()) {
            redirectAttributes.addFlashAttribute("error", "Complete los datos de la factura de compra");
            return "redirect:/facturas/nueva";
        }
        Proveedor proveedorSeleccionado = proveedorBuscado.orElseThrow();
        numeroFactura = numeroFactura.trim();
        if (facturaDuplicada(proveedorSeleccionado.getRuc(), numeroFactura, null)) {
            redirectAttributes.addFlashAttribute("error", "Ya existe una factura con ese número para el proveedor seleccionado");
            return "redirect:/facturas/nueva";
        }

        if (!preciosCompletos(productoIds, cantidades, costos, preciosVenta)) {
            redirectAttributes.addFlashAttribute("error", "Antes de guardar debe setear precios de todos los productos");
            return "redirect:/facturas/nueva";
        }

        LocalDate fechaFacturaValidada;
        try {
            fechaFacturaValidada = LocalDate.parse(fechaFactura);
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("error", "Ingrese una fecha de factura válida");
            return "redirect:/facturas/nueva";
        }

        Map<Integer, Producto> productosBloqueados = new HashMap<>();
        for (Integer productoId : new java.util.TreeSet<>(java.util.Arrays.asList(productoIds))) {
            Optional<Producto> productoBuscado = productoRepository.findByIdForUpdate(productoId);
            if (productoBuscado.isEmpty()) {
                redirectAttributes.addFlashAttribute("error", "Uno de los productos seleccionados ya no existe");
                return "redirect:/facturas/nueva";
            }
            Producto producto = productoBuscado.orElseThrow();
            productosBloqueados.put(productoId, producto);
        }

        FacturaCompra factura = new FacturaCompra();
        factura.setNumeroFactura(numeroFactura);
        factura.setProveedor(proveedorSeleccionado.getRazonSocial());
        factura.setRucProveedor(proveedorSeleccionado.getRuc());
        factura.setProveedorEntidad(proveedorSeleccionado);
        factura.setFechaFactura(fechaFacturaValidada);
        factura.setFecha(LocalDateTime.now());
        factura.setEstado("Activa");

        double total = 0;

        for (int i = 0; i < productoIds.length; i++) {
            int cantidad = cantidades[i] == null ? 0 : cantidades[i];
            double costo = costos[i] == null ? 0 : costos[i];
            double precioVenta = preciosVenta[i] == null ? 0 : preciosVenta[i];

            if (productoIds[i] != null && cantidad > 0 && costo > 0 && precioVenta > 0) {
                Producto producto = productosBloqueados.get(productoIds[i]);

                    FacturaCompraDetalle detalle = new FacturaCompraDetalle();
                    detalle.setFacturaCompra(factura);
                    detalle.setProducto(producto);
                    detalle.setCantidad(cantidad);
                    detalle.setPrecio(costo);
                    detalle.setPrecioVenta(precioVenta);
                    detalle.setSubtotal(redondearDinero(costo * cantidad));
                    factura.getDetalles().add(detalle);

                    producto.setCosto(costo);
                    producto.setPrecio(precioVenta);
                    producto.setStock(producto.getStock() + cantidad);
                    productoRepository.save(producto);

                    Kardex kardex = new Kardex();
                    kardex.setProducto(producto);
                    kardex.setFecha(LocalDateTime.now());
                    kardex.setTipo("Entrada");
                    kardex.setCantidad(cantidad);
                    kardex.setStockActual(producto.getStock());
                    kardex.setDescripcion("Compra factura " + numeroFactura);
                    kardexRepository.save(kardex);

                    total = redondearDinero(total + detalle.getSubtotal());
            }
        }

        if (factura.getDetalles().isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Agregue producto, cantidad, costo y precio de venta");
            return "redirect:/facturas/nueva";
        }

        factura.setTotal(total);
        facturaCompraRepository.save(factura);
        redirectAttributes.addFlashAttribute("mensaje", "Compra registrada correctamente");
        return "redirect:/facturas";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Integer id, Model model, RedirectAttributes redirectAttributes) {
        Optional<FacturaCompra> buscada = facturaCompraRepository.findById(id);

        if (buscada.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Compra no encontrada");
            return "redirect:/facturas";
        }

        if ("Anulada".equals(buscada.get().getEstado())) {
            redirectAttributes.addFlashAttribute("error", "Una compra anulada no se puede editar");
            return "redirect:/facturas";
        }

        model.addAttribute("factura", buscada.get());
        List<Proveedor> proveedores = proveedorRepository.findAll();
        model.addAttribute("proveedores", proveedores);
        Integer proveedorId = null;
        if (buscada.get().getProveedorEntidad() != null) {
            proveedorId = buscada.get().getProveedorEntidad().getIdproveedor();
        } else {
            for (Proveedor proveedor : proveedores) {
                if (proveedor.getRuc().equals(buscada.get().getRucProveedor())) {
                    proveedorId = proveedor.getIdproveedor();
                    break;
                }
            }
        }
        model.addAttribute("proveedorSeleccionado", proveedorId);
        return "facturas/editar";
    }

    @PostMapping("/actualizar")
    @Transactional
    public String actualizar(@RequestParam Integer idfactura, @RequestParam String numeroFactura,
            @RequestParam Integer proveedorId, @RequestParam String fechaFactura,
            RedirectAttributes redirectAttributes) {
        Optional<FacturaCompra> buscada = facturaCompraRepository.findByIdForUpdate(idfactura);
        Optional<Proveedor> proveedorBuscado = proveedorRepository.findByIdForUpdate(proveedorId);
        if (buscada.isEmpty() || proveedorBuscado.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "No se encontró la compra o el proveedor seleccionado");
            return "redirect:/facturas";
        }
        FacturaCompra factura = buscada.orElseThrow();
        if ("Anulada".equals(factura.getEstado())) {
            redirectAttributes.addFlashAttribute("error", "Una compra anulada no se puede editar");
            return "redirect:/facturas";
        }
        Proveedor proveedorSeleccionado = proveedorBuscado.orElseThrow();
        String numeroNormalizado = numeroFactura == null ? "" : numeroFactura.trim();
        if (numeroNormalizado.isBlank() || numeroNormalizado.length() > 30) {
            redirectAttributes.addFlashAttribute("error", "Ingrese un número de factura válido (máximo 30 caracteres)");
            return "redirect:/facturas/editar/" + idfactura;
        }
        if (facturaDuplicada(proveedorSeleccionado.getRuc(), numeroNormalizado, idfactura)) {
            redirectAttributes.addFlashAttribute("error", "Ya existe una factura con ese número para el proveedor seleccionado");
            return "redirect:/facturas/editar/" + idfactura;
        }
        LocalDate fechaValidada;
        try {
            fechaValidada = LocalDate.parse(fechaFactura);
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("error", "Ingrese una fecha de factura válida");
            return "redirect:/facturas/editar/" + idfactura;
        }
        factura.setNumeroFactura(numeroNormalizado);
        factura.setProveedor(proveedorSeleccionado.getRazonSocial());
        factura.setRucProveedor(proveedorSeleccionado.getRuc());
        factura.setProveedorEntidad(proveedorSeleccionado);
        factura.setFechaFactura(fechaValidada);
        facturaCompraRepository.save(factura);
        redirectAttributes.addFlashAttribute("mensaje", "Compra actualizada correctamente");

        return "redirect:/facturas";
    }

    @PostMapping("/anular/{id}")
    @Transactional
    public String anular(@PathVariable Integer id, @RequestParam String motivo,
            RedirectAttributes redirectAttributes, HttpSession session) {
        Optional<FacturaCompra> buscada = facturaCompraRepository.findByIdForUpdate(id);
        if (buscada.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Compra no encontrada");
            return "redirect:/facturas";
        }

        FacturaCompra factura = buscada.get();
        if ("Anulada".equals(factura.getEstado())) {
            redirectAttributes.addFlashAttribute("error", "La compra ya se encuentra anulada");
            return "redirect:/facturas";
        }
        if (factura.getEstado() != null && !"Activa".equals(factura.getEstado())) {
            redirectAttributes.addFlashAttribute("error", "La compra no tiene un estado que permita anularla");
            return "redirect:/facturas";
        }
        if (motivo == null || motivo.isBlank() || motivo.trim().length() > 250) {
            redirectAttributes.addFlashAttribute("error", "Indique el motivo de anulación (máximo 250 caracteres)");
            return "redirect:/facturas";
        }

        Map<Integer, Integer> cantidadesPorProducto = new HashMap<>();
        Map<Integer, FacturaCompraDetalle> detallesPorProducto = new HashMap<>();
        for (FacturaCompraDetalle detalle : factura.getDetalles()) {
            Integer idProducto = detalle.getProducto().getIdproducto();
            Integer cantidadAnterior = cantidadesPorProducto.get(idProducto);
            int cantidadAcumulada = cantidadAnterior == null ? 0 : cantidadAnterior.intValue();
            cantidadesPorProducto.put(idProducto, cantidadAcumulada + detalle.getCantidad());
            detallesPorProducto.put(idProducto, detalle);
        }
        if (cantidadesPorProducto.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "La compra no tiene productos para revertir");
            return "redirect:/facturas";
        }

        Map<Integer, Producto> productosBloqueados = new HashMap<>();
        for (Integer idProducto : new java.util.TreeSet<>(cantidadesPorProducto.keySet())) {
            Optional<Producto> productoEncontrado = productoRepository.findByIdForUpdate(idProducto);
            if (productoEncontrado.isEmpty()) {
                redirectAttributes.addFlashAttribute("error", "No se puede anular porque falta un producto de la compra");
                return "redirect:/facturas";
            }
            productosBloqueados.put(idProducto, productoEncontrado.get());
        }

        for (Map.Entry<Integer, Integer> entrada : cantidadesPorProducto.entrySet()) {
            Producto producto = productosBloqueados.get(entrada.getKey());
            if (producto.getStock() < entrada.getValue()) {
                redirectAttributes.addFlashAttribute("error",
                        "No se puede anular porque ya se vendió stock de " + producto.getDescripcion());
                return "redirect:/facturas";
            }
        }

        LocalDateTime fechaAnulacion = LocalDateTime.now();
        String usuario = nombreUsuario(session);
        for (FacturaCompraDetalle detalle : factura.getDetalles()) {
            Producto producto = productosBloqueados.get(detalle.getProducto().getIdproducto());
            producto.setStock(producto.getStock() - detalle.getCantidad());
            productoRepository.save(producto);

            Kardex kardex = new Kardex();
            kardex.setProducto(producto);
            kardex.setFecha(fechaAnulacion);
            kardex.setTipo("Salida");
            kardex.setCantidad(detalle.getCantidad());
            kardex.setStockActual(producto.getStock());
            kardex.setDescripcion(textoMovimiento("Anulación compra " + factura.getNumeroFactura()
                    + " | Motivo: " + motivo.trim() + " | Usuario: " + usuario));
            kardexRepository.save(kardex);
        }

        factura.setEstado("Anulada");
        factura.setFechaAnulacion(fechaAnulacion);
        factura.setMotivoAnulacion(motivo.trim());
        factura.setUsuarioAnulo(usuario);
        facturaCompraRepository.saveAndFlush(factura);

        List<String> avisosPrecio = new ArrayList<>();
        for (Integer idProducto : cantidadesPorProducto.keySet()) {
            Producto producto = productosBloqueados.get(idProducto);
            FacturaCompraDetalle detalleAnulado = detallesPorProducto.get(idProducto);
            List<FacturaCompraDetalle> comprasVigentes = facturaCompraDetalleRepository
                    .ultimasComprasActivasPorProducto(idProducto, PageRequest.of(0, 1));
            FacturaCompraDetalle ultimaCompra = comprasVigentes.isEmpty() ? null : comprasVigentes.get(0);
            boolean existeCompraPosterior = ultimaCompra != null
                    && ultimaCompra.getFacturaCompra().getIdfactura() > factura.getIdfactura();
            if (!existeCompraPosterior) {
                if (Double.compare(producto.getCosto(), detalleAnulado.getPrecio()) == 0) {
                    producto.setCosto(ultimaCompra == null ? 0 : ultimaCompra.getPrecio());
                }
                if (detalleAnulado.getPrecioVenta() == null) {
                    avisosPrecio.add(producto.getDescripcion()
                            + " requiere revisar su precio: la compra anulada no guardaba el precio de venta histórico");
                } else if (Double.compare(producto.getPrecio(), detalleAnulado.getPrecioVenta()) == 0) {
                    if (ultimaCompra == null) {
                        producto.setPrecio(0);
                    } else if (ultimaCompra.getPrecioVenta() == null) {
                        producto.setPrecio(0);
                        avisosPrecio.add(producto.getDescripcion()
                                + " requiere volver a configurar su precio de venta histórico");
                    } else {
                        producto.setPrecio(ultimaCompra.getPrecioVenta());
                    }
                }
            }
            productoRepository.save(producto);
        }

        redirectAttributes.addFlashAttribute("mensaje", "Compra anulada. Se conservó el registro y se revirtió el stock en Kardex");
        if (!avisosPrecio.isEmpty()) {
            redirectAttributes.addFlashAttribute("advertencia", String.join("; ", avisosPrecio));
        }
        return "redirect:/facturas";
    }

    private Optional<Proveedor> proveedorActivo(Integer proveedorId) {
        if (proveedorId == null) return Optional.empty();
        return proveedorRepository.findById(proveedorId).filter(proveedor -> "Activo".equals(proveedor.getEstado()));
    }

    private boolean facturaDuplicada(String ruc, String numeroFactura, Integer idExcluir) {
        if (ruc == null || ruc.isBlank() || numeroFactura == null || numeroFactura.isBlank()) return false;
        return facturaCompraRepository.contarPorProveedorYNumero(ruc.trim(), numeroFactura.trim(), idExcluir) > 0;
    }

    private String nombreUsuario(HttpSession session) {
        Object usuario = session.getAttribute("usuarioNombre");
        String nombre = usuario == null ? "Usuario" : usuario.toString();
        return nombre.length() <= 100 ? nombre : nombre.substring(0, 100);
    }

    private String textoMovimiento(String descripcion) {
        return descripcion.length() <= 400 ? descripcion : descripcion.substring(0, 400);
    }

    private void prepararFormulario(Model model, String numeroFactura, Integer proveedorId, String proveedor,
            String rucProveedor,
            String fechaFactura, Integer[] productoIds, Integer[] cantidades, Map<Integer, Double> costoMap,
            Map<Integer, Double> precioMap, boolean preciosSeteados) {
        model.addAttribute("productosCatalogo", productoRepository.findAll());
        model.addAttribute("proveedores", proveedorRepository.findByEstadoOrderByRazonSocialAsc("Activo"));
        model.addAttribute("productos", productosPorIds(productoIds));
        model.addAttribute("numeroFactura", numeroFactura);
        model.addAttribute("proveedor", proveedor);
        model.addAttribute("proveedorId", proveedorId);
        model.addAttribute("rucProveedor", rucProveedor);
        model.addAttribute("fechaFactura", fechaFactura);
        model.addAttribute("cantidadMap", mapaCantidades(productoIds, cantidades));
        model.addAttribute("costoMap", costoMap == null ? new HashMap<Integer, Double>() : costoMap);
        model.addAttribute("precioMap", precioMap == null ? new HashMap<Integer, Double>() : precioMap);
        model.addAttribute("preciosSeteados", preciosSeteados);
    }

    private List<Producto> productosSeleccionados(Integer[] productoIds, Integer[] cantidades) {
        List<Producto> seleccionados = new ArrayList<>();

        if (productoIds == null || cantidades == null) {
            return seleccionados;
        }

        for (int i = 0; i < productoIds.length; i++) {
            int cantidad = cantidades[i] == null ? 0 : cantidades[i];
            if (productoIds[i] != null && cantidad > 0) {
                productoRepository.findById(productoIds[i]).ifPresent(seleccionados::add);
            }
        }

        return seleccionados;
    }

    private List<Producto> productosPorIds(Integer[] productoIds) {
        List<Producto> productos = new ArrayList<>();

        if (productoIds == null) {
            return productos;
        }

        for (Integer productoId : productoIds) {
            if (productoId != null) {
                productoRepository.findById(productoId).ifPresent(productos::add);
            }
        }

        return productos;
    }

    private Map<Integer, Integer> mapaCantidades(Integer[] productoIds, Integer[] cantidades) {
        Map<Integer, Integer> mapa = new HashMap<>();

        if (productoIds == null || cantidades == null) {
            return mapa;
        }

        for (int i = 0; i < productoIds.length; i++) {
            if (productoIds[i] != null) {
                mapa.put(productoIds[i], cantidades[i] == null ? 0 : cantidades[i]);
            }
        }

        return mapa;
    }

    private Map<Integer, Double> mapaDecimales(Integer[] productoIds, Double[] valores) {
        Map<Integer, Double> mapa = new HashMap<>();

        if (productoIds == null || valores == null) {
            return mapa;
        }

        for (int i = 0; i < productoIds.length; i++) {
            if (productoIds[i] != null) {
                mapa.put(productoIds[i], valores[i] == null ? 0 : valores[i]);
            }
        }

        return mapa;
    }

    private boolean preciosCompletos(Integer[] productoIds, Integer[] cantidades, Double[] costos, Double[] preciosVenta) {
        boolean tieneProductos = false;

        if (productoIds == null || cantidades == null || costos == null || preciosVenta == null) {
            return false;
        }
        if (productoIds.length == 0 || productoIds.length != cantidades.length || productoIds.length != costos.length
                || productoIds.length != preciosVenta.length) return false;

        java.util.Set<Integer> productosUnicos = new java.util.HashSet<>();

        for (int i = 0; i < productoIds.length; i++) {
            int cantidad = cantidades[i] == null ? 0 : cantidades[i];
            double costo = costos[i] == null ? 0 : costos[i];
            double precio = preciosVenta[i] == null ? 0 : preciosVenta[i];

            if (productoIds[i] == null || !productosUnicos.add(productoIds[i]) || cantidad <= 0
                    || !Double.isFinite(costo) || !Double.isFinite(precio) || costo <= 0 || precio <= 0) return false;
            tieneProductos = true;
        }

        return tieneProductos;
    }

    private double redondearDinero(double monto) {
        return Math.round(monto * 100.0) / 100.0;
    }
}
