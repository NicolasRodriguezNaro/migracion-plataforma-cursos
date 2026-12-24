package proyectasaber.domain;

import java.util.ArrayList;
import java.util.List;

public class EvaluacionEscrita extends Evaluacion {

    private int idEvaluacionEscrita;
    public int tiempoLimiteMinutosEvaluacionEscrita;
    public List<Pregunta> preguntasEvaluacionEscrita = new ArrayList<>();

    public EvaluacionEscrita() {}

    public int getIdEvaluacionEscrita() { return idEvaluacionEscrita; }
    public void setIdEvaluacionEscrita(int idEvaluacionEscrita) { this.idEvaluacionEscrita = idEvaluacionEscrita; }
}
