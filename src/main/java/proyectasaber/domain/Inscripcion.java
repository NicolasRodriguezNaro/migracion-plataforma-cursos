package proyectasaber.domain;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import proyectasaber.domain.enums.EstadoInscripcion;

public class Inscripcion {

    private int idInscripcion;
    public Date fechaInscripcion;
    public EstadoInscripcion estadoInscripcion;
    public float progresoPorcentajeInscripcion;
    public int temasCompletadosInscripcion;
    public int idAprendiz;
    public int idCursoVersion;
    public List<ResultadoEvaluacion> resultadosEvaluacionInscripcion = new ArrayList<>();
    public List<SesionEvaluacionOral> sesionesEvaluacionOralInscripcion = new ArrayList<>();
    public Certificado certificadoInscripcion;
    public RetroalimentacionCurso retroalimentacionCursoInscripcion;

    public Inscripcion() {}

    public int getIdInscripcion() { return idInscripcion; }
    public void setIdInscripcion(int idInscripcion) { this.idInscripcion = idInscripcion; }
}
