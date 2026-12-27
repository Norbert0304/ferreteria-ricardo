package com.gruporicardo.ferreteriaricardo.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

@Entity
@Table(name = "pedidos")
public class Pedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idpedido;

    @ManyToOne
    @JoinColumn(name = "idcliente")
    private Cliente cliente;

    @ManyToOne
    @JoinColumn(name = "idusuario_vendedor")
    private Usuario vendedor;

    @Column(name = "cliente", nullable = false, length = 100)
    private String clienteHistorico;

    @Column(name = "vendedor", nullable = false, length = 100)
    private String vendedorHistorico;

    private LocalDateTime fecha;

    @Column(length = 30)
    private String estado;

    @Column(name = "codigo_operacion", unique = true, length = 36)
    private String codigoOperacion;

    @Column(name = "requiere_entrega", nullable = false, columnDefinition = "BOOLEAN NOT NULL DEFAULT FALSE")
    private boolean requiereEntrega;

    @Column(name = "direccion_entrega", length = 200)
    private String direccionEntrega;

    @Column(name = "telefono_entrega", length = 30)
    private String telefonoEntrega;

    @Column(name = "repartidor", length = 100)
    private String repartidor;

    @Column(name = "vehiculo_entrega", length = 30)
    private String vehiculoEntrega;

    @Column(name = "estado_entrega", length = 30)
    private String estadoEntrega;

    @Column(name = "fecha_anulacion")
    private LocalDateTime fechaAnulacion;

    @Column(name = "motivo_anulacion", length = 250)
    private String motivoAnulacion;

    @Column(name = "usuario_anulo", length = 100)
    private String usuarioAnulo;

    private double total;

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PedidoDetalle> detalles = new ArrayList<>();

    public Integer getIdpedido() {
        return idpedido;
    }

    public void setIdpedido(Integer idpedido) {
        this.idpedido = idpedido;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public void setCliente(Cliente cliente) {
        this.cliente = cliente;
    }

    public Usuario getVendedor() {
        return vendedor;
    }

    public void setVendedor(Usuario vendedor) {
        this.vendedor = vendedor;
    }

    public String getClienteHistorico() { return clienteHistorico; }
    public void setClienteHistorico(String clienteHistorico) { this.clienteHistorico = clienteHistorico; }
    public String getVendedorHistorico() { return vendedorHistorico; }
    public void setVendedorHistorico(String vendedorHistorico) { this.vendedorHistorico = vendedorHistorico; }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public void setFecha(LocalDateTime fecha) {
        this.fecha = fecha;
    }

    public String getEstado() {
        return estado;
    }

    public String getEstadoVisible() {
        if (estado == null || estado.isBlank()) {
            return "Estado no registrado";
        }

        String estadoLimpio = estado.trim();
        if ("Cancelado".equalsIgnoreCase(estadoLimpio) || "Anulado".equalsIgnoreCase(estadoLimpio)
                || "Anulada".equalsIgnoreCase(estadoLimpio)) {
            return "Anulada";
        }
        if ("ENTREGADO".equalsIgnoreCase(estadoLimpio) || "Entregada".equalsIgnoreCase(estadoLimpio)) {
            return "Entregada";
        }
        if ("Pagado, pendiente de entrega".equalsIgnoreCase(estadoLimpio)
                || "Pagada, pendiente de entrega".equalsIgnoreCase(estadoLimpio)) {
            return "Pagada, pendiente de entrega";
        }
        return capitalizar(estadoLimpio);
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getCodigoOperacion() { return codigoOperacion; }
    public void setCodigoOperacion(String codigoOperacion) { this.codigoOperacion = codigoOperacion; }
    public boolean isRequiereEntrega() { return requiereEntrega; }
    public void setRequiereEntrega(boolean requiereEntrega) { this.requiereEntrega = requiereEntrega; }
    public String getDireccionEntrega() { return direccionEntrega; }
    public void setDireccionEntrega(String direccionEntrega) { this.direccionEntrega = direccionEntrega; }
    public String getTelefonoEntrega() { return telefonoEntrega; }
    public void setTelefonoEntrega(String telefonoEntrega) { this.telefonoEntrega = telefonoEntrega; }
    public String getRepartidor() { return repartidor; }
    public void setRepartidor(String repartidor) { this.repartidor = repartidor; }
    public String getVehiculoEntrega() { return vehiculoEntrega; }
    public void setVehiculoEntrega(String vehiculoEntrega) { this.vehiculoEntrega = vehiculoEntrega; }
    public String getEstadoEntrega() { return estadoEntrega; }
    public void setEstadoEntrega(String estadoEntrega) { this.estadoEntrega = estadoEntrega; }
    public String getEstadoEntregaVisible() {
        if (!requiereEntrega) {
            return "No requiere delivery";
        }
        if (estadoEntrega == null || estadoEntrega.isBlank()) {
            return "Estado de entrega no registrado";
        }

        String estadoLimpio = estadoEntrega.trim();
        if ("Cancelado".equalsIgnoreCase(estadoLimpio) || "Anulado".equalsIgnoreCase(estadoLimpio)
                || "Cancelada".equalsIgnoreCase(estadoLimpio)) {
            return "Cancelada";
        }
        if ("ENTREGADO".equalsIgnoreCase(estadoLimpio) || "Entregada".equalsIgnoreCase(estadoLimpio)) {
            return "Entregada";
        }
        return capitalizar(estadoLimpio);
    }
    public LocalDateTime getFechaAnulacion() { return fechaAnulacion; }
    public void setFechaAnulacion(LocalDateTime fechaAnulacion) { this.fechaAnulacion = fechaAnulacion; }
    public String getMotivoAnulacion() { return motivoAnulacion; }
    public void setMotivoAnulacion(String motivoAnulacion) { this.motivoAnulacion = motivoAnulacion; }
    public String getUsuarioAnulo() { return usuarioAnulo; }
    public void setUsuarioAnulo(String usuarioAnulo) { this.usuarioAnulo = usuarioAnulo; }

    public double getTotal() {
        return total;
    }

    public void setTotal(double total) {
        this.total = total;
    }

    public List<PedidoDetalle> getDetalles() {
        return detalles;
    }

    public void setDetalles(List<PedidoDetalle> detalles) {
        this.detalles = detalles;
    }

    private String capitalizar(String texto) {
        String normalizado = texto.toLowerCase(Locale.ROOT);
        return Character.toUpperCase(normalizado.charAt(0)) + normalizado.substring(1);
    }
}

