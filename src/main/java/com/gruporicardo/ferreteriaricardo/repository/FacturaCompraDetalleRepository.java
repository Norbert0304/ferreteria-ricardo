package com.gruporicardo.ferreteriaricardo.repository;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.gruporicardo.ferreteriaricardo.model.FacturaCompraDetalle;

public interface FacturaCompraDetalleRepository extends JpaRepository<FacturaCompraDetalle, Integer> {

    @Query("select d from FacturaCompraDetalle d where d.producto.idproducto = :productoId and (d.facturaCompra.estado is null or d.facturaCompra.estado = 'Activa') order by d.facturaCompra.idfactura desc")
    List<FacturaCompraDetalle> ultimasComprasActivasPorProducto(@Param("productoId") Integer productoId, Pageable pageable);
}
