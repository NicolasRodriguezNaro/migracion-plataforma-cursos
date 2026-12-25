package proyectasaber.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "orden_detalle")
public class OrdenDetalleEntidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_orden_detalle")
    private int idDetalle;

    @Column(name = "id_orden", nullable = false)
    public int idOrden;

    @Column(name = "id_curso", nullable = false)
    public int idCurso;

    @Column(name = "id_curso_version", nullable = false)
    public int idCursoVersion;

    @Column(name = "id_docente_titular", nullable = false)
    public int idDocente;

    @Column(name = "titulo_snapshot", nullable = false, length = 200)
    public String titulo;

    @Column(name = "precio_unitario", nullable = false, precision = 12, scale = 2)
    public BigDecimal precio = BigDecimal.ZERO;

    @Column(name = "origen_venta_detalle", nullable = false, length = 20)
    public String origen = "PLATAFORMA";

    @Column(name = "id_regla_comision")
    public Integer idRegla;

    @Column(name = "porcentaje_comision", nullable = false, precision = 5, scale = 2)
    public BigDecimal porcentaje = BigDecimal.ZERO;

    @Column(name = "base_calculo", nullable = false, precision = 12, scale = 2)
    public BigDecimal baseCalculo = BigDecimal.ZERO;

    @Column(name = "impuestos_monto", nullable = false, precision = 12, scale = 2)
    public BigDecimal impuestos = BigDecimal.ZERO;

    @Column(name = "costo_pasarela_monto", nullable = false, precision = 12, scale = 2)
    public BigDecimal costoPasarela = BigDecimal.ZERO;

    @Column(name = "monto_comision", nullable = false, precision = 12, scale = 2)
    public BigDecimal comision = BigDecimal.ZERO;

    @Column(name = "monto_neto_creador", nullable = false, precision = 12, scale = 2)
    public BigDecimal netoCreador = BigDecimal.ZERO;

    @Column(name = "id_inscripcion")
    public Integer idInscripcion;

    public int getIdDetalle() { return idDetalle; }
    public void setIdDetalle(int idDetalle) { this.idDetalle = idDetalle; }
}
