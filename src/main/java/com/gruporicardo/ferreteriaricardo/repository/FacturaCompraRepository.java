package com.gruporicardo.ferreteriaricardo.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.gruporicardo.ferreteriaricardo.model.FacturaCompra;

import jakarta.persistence.LockModeType;

public interface FacturaCompraRepository extends JpaRepository<FacturaCompra, Integer> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select f from FacturaCompra f where f.idfactura = :id")
    Optional<FacturaCompra> findByIdForUpdate(@Param("id") Integer id);

    @Query("select count(f) from FacturaCompra f where upper(trim(f.rucProveedor)) = upper(trim(:ruc)) and upper(trim(f.numeroFactura)) = upper(trim(:numeroFactura)) and (:idExcluir is null or f.idfactura <> :idExcluir)")
    long contarPorProveedorYNumero(@Param("ruc") String ruc, @Param("numeroFactura") String numeroFactura,
            @Param("idExcluir") Integer idExcluir);

    @Query("select count(f) from FacturaCompra f where f.estado is null or f.estado = 'Activa'")
    long countActivas();

    @Query("select coalesce(sum(f.total), 0.0) from FacturaCompra f where f.estado is null or f.estado = 'Activa'")
    double sumarTotalesActivos();

    @Query("select coalesce(sum(f.total), 0.0) from FacturaCompra f where (f.estado is null or f.estado = 'Activa') and f.fechaFactura = :fecha")
    double sumarTotalesActivosPorFecha(@Param("fecha") LocalDate fecha);

    @Query("select f from FacturaCompra f where f.estado is null or f.estado = 'Activa' order by f.fecha desc")
    List<FacturaCompra> ultimasActivas(Pageable pageable);
}
