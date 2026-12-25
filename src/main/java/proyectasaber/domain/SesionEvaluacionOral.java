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
import proyectasaber.domain.enums.EstadoSesionOral;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Entity
@Table(name = "sesion_evaluacion_oral")
public class SesionEvaluacionOral {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_sesion_evaluacion_oral")
    private int idSesionEvaluacionOral;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "fecha_inicio_sesion_evaluacion_oral")
    public Date fechaInicioSesionEvaluacionOral;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "fecha_fin_sesion_evaluacion_oral")
    public Date fechaFinSesionEvaluacionOral;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_sesion_evaluacion_oral", nullable = false)
    public EstadoSesionOral estadoSesionEvaluacionOral;

    @Column(name = "proveedor_ia_sesion_evaluacion_oral", length = 100)
    public String proveedorIASesionEvaluacionOral;

    @Column(name = "modelo_ia_sesion_evaluacion_oral", length = 100)
    public String modeloIASesionEvaluacionOral;

    @Column(name = "nota_ia_sesion_evaluacion_oral")
    public float notaIASesionEvaluacionOral;

    @Column(name = "justificacion_nota_sesion_evaluacion_oral", columnDefinition = "TEXT")
    public String justificacionNotaSesionEvaluacionOral;

    @Column(name = "porcentaje_aprobacion_aplicado_sesion_evaluacion_oral")
    public float porcentajeAprobacionAplicadoSesionEvaluacionOral;

    @Column(name = "id_evaluacion_oral", nullable = false)
    public int idEvaluacionOral;

    @Column(name = "id_inscripcion", nullable = false)
    public int idInscripcion;

    @Column(name = "id_servicio_evaluacion_ia")
    public Integer idServicioEvaluacionIA;

    @Transient
    public List<MensajeConversacion> mensajesConversacionSesionEvaluacionOral = new ArrayList<>();

    public SesionEvaluacionOral() {}

    @PrePersist
    void valoresPorDefecto() {
        if (fechaInicioSesionEvaluacionOral == null) {
            fechaInicioSesionEvaluacionOral = new Date();
        }
        if (estadoSesionEvaluacionOral == null) {
            estadoSesionEvaluacionOral = EstadoSesionOral.INICIADA;
        }
        if (idServicioEvaluacionIA != null && idServicioEvaluacionIA <= 0) {
            idServicioEvaluacionIA = null;
        }
    }

    public int getIdSesionEvaluacionOral() { return idSesionEvaluacionOral; }
    public void setIdSesionEvaluacionOral(int idSesionEvaluacionOral) { this.idSesionEvaluacionOral = idSesionEvaluacionOral; }
}
