package com.gruporicardo.ferreteriaricardo.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.gruporicardo.ferreteriaricardo.model.Cliente;

public interface ClienteRepository extends JpaRepository<Cliente, Integer> {
    java.util.List<Cliente> findAllByEstadoOrderByNombreAsc(String estado);
    boolean existsByDocumento(String documento);
    boolean existsByDocumentoAndIdclienteNot(String documento, Integer idcliente);
}
