package proyectasaber.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;

import java.util.Date;

@Entity
@Table(name = "suscripcion_creador")
public class SuscripcionCreadorEntidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_suscripcion_creador")
    private int idSuscripcion;

    @Column(name = "id_usuario_creador", nullable = false)
    public int idUsuario;

    @Column(name = "id_plan_creador", nullable = false)
    public int idPlan;

    @Column(name = "periodo_suscripcion_creador", nullable = false, length = 10)
    public String periodo;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "fecha_inicio_suscripcion_creador", nullable = false)
    public Date fechaInicio;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "fecha_fin_suscripcion_creador", nullable = false)
    public Date fechaFin;

    @Column(name = "estado_suscripcion_creador", nullable = false, length = 15)
    public String estado = "PENDIENTE";

    @Column(name = "renovacion_automatica_creador", nullable = false)
    public boolean renovacionAutomatica;

    @Column(name = "id_fuente_pago_wompi", length = 100)
    public String idFuentePagoWompi;

    @Column(name = "recordatorio_enviado_creador", nullable = false)
    public boolean recordatorioEnviado;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "fecha_creacion_suscripcion_creador", insertable = false, updatable = false)
    public Date fechaCreacion;

    public int getIdSuscripcion() { return idSuscripcion; }
    public void setIdSuscripcion(int idSuscripcion) { this.idSuscripcion = idSuscripcion; }
}
