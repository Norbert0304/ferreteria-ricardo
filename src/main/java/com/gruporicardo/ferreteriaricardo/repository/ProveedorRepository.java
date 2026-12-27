package com.gruporicardo.ferreteriaricardo.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.gruporicardo.ferreteriaricardo.model.Proveedor;
import jakarta.persistence.LockModeType;

public interface ProveedorRepository extends JpaRepository<Proveedor, Integer> {
    List<Proveedor> findByEstadoOrderByRazonSocialAsc(String estado);
    boolean existsByRuc(String ruc);
    boolean existsByRucAndIdproveedorNot(String ruc, Integer idproveedor);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Proveedor p where p.idproveedor = :id")
    java.util.Optional<Proveedor> findByIdForUpdate(@Param("id") Integer id);
}
