package com.gruporicardo.ferreteriaricardo.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.gruporicardo.ferreteriaricardo.model.Kardex;
import com.gruporicardo.ferreteriaricardo.repository.KardexRepository;
import com.gruporicardo.ferreteriaricardo.repository.ProductoRepository;

@Controller
@RequestMapping("/kardex")
public class KardexController {

    private final KardexRepository kardexRepository;
    private final ProductoRepository productoRepository;

    public KardexController(KardexRepository kardexRepository, ProductoRepository productoRepository) {
        this.kardexRepository = kardexRepository;
        this.productoRepository = productoRepository;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) Integer productoId,
            @RequestParam(required = false) String fechaInicio,
            @RequestParam(required = false) String fechaFin, Model model) {

        List<Kardex> movimientos = new ArrayList<>();
        boolean busquedaRealizada = productoId != null;

        if (busquedaRealizada) {
            LocalDateTime inicio = null;
            LocalDateTime fin = null;

            if (fechaInicio != null && !fechaInicio.isBlank()) {
                inicio = LocalDate.parse(fechaInicio).atStartOfDay();
            }

            if (fechaFin != null && !fechaFin.isBlank()) {
                fin = LocalDate.parse(fechaFin).atTime(23, 59, 59);
            }

            for (Kardex movimiento : kardexRepository.findAll()) {
                boolean coincide = productoId != null
                        && movimiento.getProducto() != null
                        && productoId.equals(movimiento.getProducto().getIdproducto());

                if (inicio != null && movimiento.getFecha().isBefore(inicio)) {
                    coincide = false;
                }

                if (fin != null && movimiento.getFecha().isAfter(fin)) {
                    coincide = false;
                }

                if (coincide) {
                    movimientos.add(movimiento);
                }
            }
        }

        model.addAttribute("movimientos", movimientos);
        model.addAttribute("productos", productoRepository.findAll());
        model.addAttribute("productoId", productoId);
        model.addAttribute("fechaInicio", fechaInicio);
        model.addAttribute("fechaFin", fechaFin);
        model.addAttribute("busquedaRealizada", busquedaRealizada);
        return "kardex/lista";
    }
}