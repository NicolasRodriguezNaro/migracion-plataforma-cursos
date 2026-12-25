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
@Table(name = "orden")
public class OrdenEntidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_orden")
    private int idOrden;

    @Column(name = "referencia_orden", nullable = false, length = 100)
    public String referencia;

    @Column(name = "id_usuario_comprador", nullable = false)
    public int idComprador;

    @Column(name = "moneda_orden", nullable = false, length = 3)
    public String moneda = "COP";

    @Column(name = "total_orden", nullable = false, precision = 12, scale = 2)
    public BigDecimal total = BigDecimal.ZERO;

    @Column(name = "estado_orden", nullable = false, length = 15)
    public String estado = "PENDIENTE";

    @Column(name = "origen_venta_orden", nullable = false, length = 20)
    public String origen = "PLATAFORMA";

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "fecha_creacion_orden", insertable = false, updatable = false)
    public Date fechaCreacion;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "fecha_pago_orden")
    public Date fechaPago;

    @Column(name = "ip_creacion_orden", length = 45)
    public String ipCreacion;

    public int getIdOrden() { return idOrden; }
    public void setIdOrden(int idOrden) { this.idOrden = idOrden; }
}
