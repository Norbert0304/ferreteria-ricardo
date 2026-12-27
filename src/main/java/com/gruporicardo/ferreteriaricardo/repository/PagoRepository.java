package com.gruporicardo.ferreteriaricardo.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.gruporicardo.ferreteriaricardo.model.Pago;

public interface PagoRepository extends JpaRepository<Pago, Integer> {
    boolean existsByPedido_Idpedido(Integer pedidoId);
    Optional<Pago> findByPedido_Idpedido(Integer pedidoId);
}
