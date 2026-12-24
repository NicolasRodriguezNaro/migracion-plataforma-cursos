package proyectasaber.domain;

import java.util.ArrayList;
import java.util.List;

public abstract class Evaluacion {

    private int idEvaluacion;
    public String instruccionesEvaluacion;
    public String tipo;
    public int idTema;
    public List<ResultadoEvaluacion> resultadosEvaluacion = new ArrayList<>();

    public Evaluacion() {}

    public int getIdEvaluacion() { return idEvaluacion; }
    public void setIdEvaluacion(int idEvaluacion) { this.idEvaluacion = idEvaluacion; }
}
