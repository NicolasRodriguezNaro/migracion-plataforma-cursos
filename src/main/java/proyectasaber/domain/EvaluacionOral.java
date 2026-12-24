package proyectasaber.domain;

import java.util.ArrayList;
import java.util.List;

public class EvaluacionOral extends Evaluacion {

    private int idEvaluacionOral;
    public String estadoEvaluacionOral;
    public ConfiguracionEvaluacionIA configuracionEvaluacionIAEvaluacionOral;
    public List<SesionEvaluacionOral> sesionesEvaluacionOralEvaluacionOral = new ArrayList<>();

    public EvaluacionOral() {}

    public int getIdEvaluacionOral() { return idEvaluacionOral; }
    public void setIdEvaluacionOral(int idEvaluacionOral) { this.idEvaluacionOral = idEvaluacionOral; }
}
