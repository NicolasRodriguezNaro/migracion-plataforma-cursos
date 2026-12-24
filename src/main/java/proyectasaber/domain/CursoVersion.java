package proyectasaber.domain;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import proyectasaber.domain.enums.EstadoCursoVersion;

public class CursoVersion {

    private int idCursoVersion;
    public int numeroVersionCursoVersion;
    public String tituloCursoVersion;
    public String descripcionCursoVersion;
    public String nivelDificultadCursoVersion;
    public EstadoCursoVersion estadoCursoVersion;
    public Date fechaAprobacionCursoVersion;
    public float umbralAprobacionCursoVersion;
    public int idCurso;
    public List<Modulo> modulosCursoVersion = new ArrayList<>();
    public List<Inscripcion> inscripcionesCursoVersion = new ArrayList<>();
    public List<Certificado> certificadosCursoVersion = new ArrayList<>();
    public List<ReporteDesempeno> reportesDesempenoCursoVersion = new ArrayList<>();

    public CursoVersion() {}

    public int getIdCursoVersion() { return idCursoVersion; }
    public void setIdCursoVersion(int idCursoVersion) { this.idCursoVersion = idCursoVersion; }
}
