package com.gruporicardo.ferreteriaricardo.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

import com.gruporicardo.ferreteriaricardo.model.Pedido;

public interface PedidoRepository extends JpaRepository<Pedido, Integer> {
    java.util.List<Pedido> findTop5ByOrderByFechaDesc();
    java.util.Optional<Pedido> findByCodigoOperacion(String codigoOperacion);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Pedido p where p.idpedido = :id")
    java.util.Optional<Pedido> findByIdForUpdate(@Param("id") Integer id);

}
