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
import proyectasaber.domain.enums.EstadoCursoVersion;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Entity
@Table(name = "curso_version")
public class CursoVersion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_curso_version")
    private int idCursoVersion;

    @Column(name = "numero_version_curso_version", nullable = false)
    public int numeroVersionCursoVersion;

    @Column(name = "titulo_curso_version", nullable = false, length = 200)
    public String tituloCursoVersion;

    @Column(name = "descripcion_curso_version", columnDefinition = "TEXT")
    public String descripcionCursoVersion;

    @Column(name = "nivel_dificultad_curso_version", length = 50)
    public String nivelDificultadCursoVersion;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_curso_version", nullable = false)
    public EstadoCursoVersion estadoCursoVersion;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "fecha_aprobacion_curso_version")
    public Date fechaAprobacionCursoVersion;

    @Column(name = "umbral_aprobacion_curso_version")
    public float umbralAprobacionCursoVersion;

    @Column(name = "id_curso", nullable = false)
    public int idCurso;

    @Transient
    public List<Modulo> modulosCursoVersion = new ArrayList<>();
    @Transient
    public List<Inscripcion> inscripcionesCursoVersion = new ArrayList<>();
    @Transient
    public List<Certificado> certificadosCursoVersion = new ArrayList<>();
    @Transient
    public List<ReporteDesempeno> reportesDesempenoCursoVersion = new ArrayList<>();

    public CursoVersion() {}

    @PrePersist
    void estadoPorDefecto() {
        if (estadoCursoVersion == null) {
            estadoCursoVersion = EstadoCursoVersion.PENDIENTE;
        }
    }

    public int getIdCursoVersion() { return idCursoVersion; }
    public void setIdCursoVersion(int idCursoVersion) { this.idCursoVersion = idCursoVersion; }
}
