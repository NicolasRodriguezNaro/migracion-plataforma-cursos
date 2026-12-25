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
@Table(name = "pago_suscripcion_creador")
public class PagoSuscripcionCreadorEntidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pago_suscripcion_creador")
    private int idPago;

    @Column(name = "id_suscripcion_creador", nullable = false)
    public int idSuscripcion;

    @Column(name = "monto_pago_creador", nullable = false, precision = 12, scale = 2)
    public BigDecimal monto = BigDecimal.ZERO;

    @Column(name = "moneda_pago_creador", nullable = false, length = 3)
    public String moneda = "COP";

    @Column(name = "estado_pago_creador", nullable = false, length = 15)
    public String estado = "PENDIENTE";

    @Column(name = "referencia_pago_creador", nullable = false, length = 100)
    public String referencia;

    @Column(name = "transaccion_wompi_creador", length = 100)
    public String transaccionWompi;

    @Column(name = "metodo_pago_creador_wompi", length = 50)
    public String metodo;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "fecha_creacion_pago_creador", insertable = false, updatable = false)
    public Date fechaCreacion;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "fecha_pago_creador")
    public Date fechaPago;

    public int getIdPago() { return idPago; }
    public void setIdPago(int idPago) { this.idPago = idPago; }
}
