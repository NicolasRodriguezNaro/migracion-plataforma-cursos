package proyectasaber.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;

import java.util.Date;

@Entity
@Table(name = "retroalimentacion_curso")
public class RetroalimentacionCurso {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_retroalimentacion_curso")
    private int idRetroalimentacionCurso;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "fecha_generacion_retroalimentacion_curso")
    public Date fechaGeneracionRetroalimentacionCurso;

    @Column(name = "fortalezas_retroalimentacion_curso", columnDefinition = "TEXT")
    public String fortalezasRetroalimentacionCurso;

    @Column(name = "oportunidades_mejora_retroalimentacion_curso", columnDefinition = "TEXT")
    public String oportunidadesMejoraRetroalimentacionCurso;

    @Column(name = "recomendaciones_retroalimentacion_curso", columnDefinition = "TEXT")
    public String recomendacionesRetroalimentacionCurso;

    @Column(name = "id_inscripcion", nullable = false, unique = true)
    public int idInscripcion;

    @Column(name = "id_servicio_evaluacion_ia")
    public Integer idServicioEvaluacionIA;

    public RetroalimentacionCurso() {}

    @PrePersist
    void completarFecha() {
        if (fechaGeneracionRetroalimentacionCurso == null) {
            fechaGeneracionRetroalimentacionCurso = new Date();
        }
    }

    public int getIdRetroalimentacionCurso() { return idRetroalimentacionCurso; }
    public void setIdRetroalimentacionCurso(int idRetroalimentacionCurso) { this.idRetroalimentacionCurso = idRetroalimentacionCurso; }
}
