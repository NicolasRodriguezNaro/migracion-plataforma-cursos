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

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import proyectasaber.domain.enums.EstadoInscripcion;

@Entity
@Table(name = "inscripcion")
public class Inscripcion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_inscripcion")
    private int idInscripcion;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "fecha_inscripcion")
    public Date fechaInscripcion;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_inscripcion", nullable = false)
    public EstadoInscripcion estadoInscripcion;

    @Column(name = "progreso_porcentaje_inscripcion")
    public float progresoPorcentajeInscripcion;

    @Column(name = "temas_completados_inscripcion")
    public int temasCompletadosInscripcion;

    @Column(name = "id_aprendiz", nullable = false)
    public int idAprendiz;

    @Column(name = "id_curso_version", nullable = false)
    public int idCursoVersion;

    @Transient
    public List<ResultadoEvaluacion> resultadosEvaluacionInscripcion = new ArrayList<>();
    @Transient
    public List<SesionEvaluacionOral> sesionesEvaluacionOralInscripcion = new ArrayList<>();
    @Transient
    public Certificado certificadoInscripcion;
    @Transient
    public RetroalimentacionCurso retroalimentacionCursoInscripcion;

    public Inscripcion() {}

    @PrePersist
    void valoresPorDefecto() {
        if (fechaInscripcion == null) fechaInscripcion = new Date();
        if (estadoInscripcion == null) estadoInscripcion = EstadoInscripcion.EN_CURSO;
    }

    public int getIdInscripcion() { return idInscripcion; }
    public void setIdInscripcion(int idInscripcion) { this.idInscripcion = idInscripcion; }
}
