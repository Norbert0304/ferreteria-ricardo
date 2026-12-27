package com.gruporicardo.ferreteriaricardo.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "perfiles")
public class Perfil {
    @Id
    @Column(length = 30)
    private String nombre;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "perfil_permisos", joinColumns = @JoinColumn(name = "nombre"))
    @Column(name = "modulo", nullable = false, length = 40)
    private Set<String> permisos = new LinkedHashSet<>();

    @Column(name = "permisos_configurados", nullable = false)
    private boolean permisosConfigurados;

    @Column(name = "version_permisos", nullable = false, columnDefinition = "INT NOT NULL DEFAULT 0")
    private int versionPermisos;

    public Perfil() { }
    public Perfil(String nombre) { this.nombre = nombre; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public Set<String> getPermisos() { return permisos; }
    public void setPermisos(Set<String> permisos) {
        if (this.permisos == null) this.permisos = new LinkedHashSet<>();
        else this.permisos.clear();
        if (permisos != null) this.permisos.addAll(permisos);
    }
    public boolean isPermisosConfigurados() { return permisosConfigurados; }
    public void setPermisosConfigurados(boolean permisosConfigurados) { this.permisosConfigurados = permisosConfigurados; }
    public int getVersionPermisos() { return versionPermisos; }
    public void setVersionPermisos(int versionPermisos) { this.versionPermisos = versionPermisos; }
}
