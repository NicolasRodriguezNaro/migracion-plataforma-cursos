package proyectasaber.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import jakarta.persistence.Transient;
import proyectasaber.domain.enums.EstadoResultado;

import java.util.Date;

@Entity
@Table(name = "resultado_evaluacion")
public class ResultadoEvaluacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_resultado_evaluacion")
    private int idResultadoEvaluacion;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "fecha_realizacion_resultado_evaluacion")
    public Date fechaRealizacionResultadoEvaluacion;

    @Column(name = "nota_resultado_evaluacion")
    public float notaResultadoEvaluacion;

    @Column(name = "respuesta_texto_resultado_evaluacion", columnDefinition = "TEXT")
    public String respuestaTextoResultadoEvaluacion;

    @Column(name = "url_audio_resultado_evaluacion", length = 500)
    public String urlAudioResultadoEvaluacion;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_resultado_evaluacion", nullable = false)
    public EstadoResultado estadoResultadoEvaluacion;

    @Column(name = "id_evaluacion", nullable = false)
    public int idEvaluacion;

    @Column(name = "id_inscripcion", nullable = false)
    public int idInscripcion;

    @Transient
    public SesionEvaluacionOral sesionEvaluacionOralResultadoEvaluacion;

    public ResultadoEvaluacion() {}

    public int getIdResultadoEvaluacion() { return idResultadoEvaluacion; }
    public void setIdResultadoEvaluacion(int idResultadoEvaluacion) { this.idResultadoEvaluacion = idResultadoEvaluacion; }
}
