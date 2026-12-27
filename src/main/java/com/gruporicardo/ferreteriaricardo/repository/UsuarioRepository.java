package com.gruporicardo.ferreteriaricardo.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.gruporicardo.ferreteriaricardo.model.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {
    Optional<Usuario> findByUsuarioIgnoreCase(String usuario);
    boolean existsByDni(String dni);
    boolean existsByUsuarioIgnoreCase(String usuario);
    boolean existsByDniAndIdusuarioNot(String dni, Integer idusuario);
    boolean existsByUsuarioIgnoreCaseAndIdusuarioNot(String usuario, Integer idusuario);
}
