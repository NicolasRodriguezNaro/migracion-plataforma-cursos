package proyectasaber.domain;

import java.util.Date;
import proyectasaber.domain.enums.EstadoResultado;

public class ResultadoEvaluacion {

    private int idResultadoEvaluacion;
    public Date fechaRealizacionResultadoEvaluacion;
    public float notaResultadoEvaluacion;
    public String respuestaTextoResultadoEvaluacion;
    public String urlAudioResultadoEvaluacion;
    public EstadoResultado estadoResultadoEvaluacion;
    public int idEvaluacion;
    public int idInscripcion;
    public SesionEvaluacionOral sesionEvaluacionOralResultadoEvaluacion;

    public ResultadoEvaluacion() {}

    public int getIdResultadoEvaluacion() { return idResultadoEvaluacion; }
    public void setIdResultadoEvaluacion(int idResultadoEvaluacion) { this.idResultadoEvaluacion = idResultadoEvaluacion; }
}
