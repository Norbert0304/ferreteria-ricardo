package com.gruporicardo.ferreteriaricardo.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "pagos")
public class Pago {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idpago;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "idpedido", nullable = false, unique = true)
    private Pedido pedido;

    @Column(name = "metodo_pago", nullable = false, length = 30)
    private String metodoPago;

    @Column(nullable = false)
    private double importe;

    @Column(name = "fecha_pago", nullable = false)
    private LocalDateTime fechaPago;

    @Column(name = "usuario_caja", nullable = false, length = 100)
    private String usuarioCaja;

    public Integer getIdpago() { return idpago; }
    public void setIdpago(Integer idpago) { this.idpago = idpago; }
    public Pedido getPedido() { return pedido; }
    public void setPedido(Pedido pedido) { this.pedido = pedido; }
    public String getMetodoPago() { return metodoPago; }
    public void setMetodoPago(String metodoPago) { this.metodoPago = metodoPago; }
    public double getImporte() { return importe; }
    public void setImporte(double importe) { this.importe = importe; }
    public LocalDateTime getFechaPago() { return fechaPago; }
    public void setFechaPago(LocalDateTime fechaPago) { this.fechaPago = fechaPago; }
    public String getUsuarioCaja() { return usuarioCaja; }
    public void setUsuarioCaja(String usuarioCaja) { this.usuarioCaja = usuarioCaja; }
}
