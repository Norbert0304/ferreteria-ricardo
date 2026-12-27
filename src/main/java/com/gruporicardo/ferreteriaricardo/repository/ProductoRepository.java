package com.gruporicardo.ferreteriaricardo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

import com.gruporicardo.ferreteriaricardo.model.Producto;

public interface ProductoRepository extends JpaRepository<Producto, Integer> {

    List<Producto> findByDescripcionContainingIgnoreCase(String descripcion);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Producto p where p.idproducto = :id")
    java.util.Optional<Producto> findByIdForUpdate(@Param("id") Integer id);
}
