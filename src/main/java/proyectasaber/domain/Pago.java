package proyectasaber.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import jakarta.persistence.Transient;
import proyectasaber.domain.enums.EstadoPago;

import java.math.BigDecimal;
import java.util.Date;

@Entity
@Table(name = "pago")
public class Pago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pago")
    private int idPago;

    @Column(name = "monto_pago", nullable = false, precision = 12, scale = 2)
    public BigDecimal montoPago;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "fecha_pago")
    public Date fechaPago;

    @Column(name = "metodo_pago", length = 50)
    public String metodoPago;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_pago", nullable = false)
    public EstadoPago estadoPago;

    @Column(name = "referencia_wompi_pago", length = 191)
    public String referenciaWompiPago;

    @Column(name = "id_suscripcion", nullable = false)
    public int idSuscripcion;

    @Transient
    public Factura facturaPago;

    public Pago() {}

    @PrePersist
    void valoresPorDefecto() {
        if (fechaPago == null) fechaPago = new Date();
        if (estadoPago == null) estadoPago = EstadoPago.PENDIENTE;
    }

    public int getIdPago() { return idPago; }
    public void setIdPago(int idPago) { this.idPago = idPago; }
}
