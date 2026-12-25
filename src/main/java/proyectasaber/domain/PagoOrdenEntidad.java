package proyectasaber.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;

import java.math.BigDecimal;
import java.util.Date;

@Entity
@Table(name = "pago_orden")
public class PagoOrdenEntidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pago_orden")
    private int idPagoOrden;

    @Column(name = "id_orden", nullable = false)
    public int idOrden;

    @Column(name = "referencia_pago_orden", nullable = false, length = 100)
    public String referencia;

    @Column(name = "transaccion_wompi_orden", length = 100)
    public String transaccionWompi;

    @Column(name = "monto_pago_orden", nullable = false, precision = 12, scale = 2)
    public BigDecimal monto = BigDecimal.ZERO;

    @Column(name = "moneda_pago_orden", nullable = false, length = 3)
    public String moneda = "COP";

    @Column(name = "estado_pago_orden", nullable = false, length = 15)
    public String estado = "PENDIENTE";

    @Column(name = "metodo_pago_orden", length = 50)
    public String metodo;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "fecha_creacion_pago_orden", insertable = false, updatable = false)
    public Date fechaCreacion;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "fecha_pago_orden")
    public Date fechaPago;

    public int getIdPagoOrden() { return idPagoOrden; }
    public void setIdPagoOrden(int idPagoOrden) { this.idPagoOrden = idPagoOrden; }
}
