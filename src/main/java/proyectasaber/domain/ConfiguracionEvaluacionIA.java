package proyectasaber.domain;

public class ConfiguracionEvaluacionIA {

    private int idConfiguracionEvaluacionIA;
    public String promptComportamientoConfiguracionEvaluacionIA;
    public String instruccionesVozConfiguracionEvaluacionIA;
    public String criterioCalificacionConfiguracionEvaluacionIA;
    public float porcentajeMinimoAprobacionConfiguracionEvaluacionIA;
    public int duracionMaximaSegundosConfiguracionEvaluacionIA;
    public int idEvaluacionOral;

    public ConfiguracionEvaluacionIA() {}

    public int getIdConfiguracionEvaluacionIA() { return idConfiguracionEvaluacionIA; }
    public void setIdConfiguracionEvaluacionIA(int idConfiguracionEvaluacionIA) { this.idConfiguracionEvaluacionIA = idConfiguracionEvaluacionIA; }
}
