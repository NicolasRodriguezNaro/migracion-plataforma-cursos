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
@Table(name = "movimiento_creador")
public class MovimientoCreadorEntidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_movimiento_creador")
    private long idMovimiento;

    @Column(name = "id_usuario_creador", nullable = false)
    public int idUsuario;

    @Column(name = "tipo_movimiento_creador", nullable = false, length = 15)
    public String tipo;

    @Column(name = "id_orden_detalle")
    public Integer idDetalle;

    @Column(name = "id_liquidacion")
    public Integer idLiquidacion;

    @Column(name = "monto_movimiento_creador", nullable = false, precision = 12, scale = 2)
    public BigDecimal monto = BigDecimal.ZERO;

    @Column(name = "estado_movimiento_creador", nullable = false, length = 20)
    public String estado = "PENDIENTE";

    @Column(name = "descripcion_movimiento_creador", length = 255)
    public String descripcion;

    @Column(name = "clave_idempotencia_movimiento", nullable = false, length = 120)
    public String claveIdempotencia;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "fecha_creacion_movimiento", insertable = false, updatable = false)
    public Date fechaCreacion;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "fecha_disponible_movimiento")
    public Date fechaDisponible;

    public long getIdMovimiento() { return idMovimiento; }
    public void setIdMovimiento(long idMovimiento) { this.idMovimiento = idMovimiento; }
}
