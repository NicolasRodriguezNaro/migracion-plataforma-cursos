package proyectasaber.domain;

public class ConfiguracionSistema {

    private int idConfiguracionSistema;
    public String proveedorIAConfiguracionSistema;
    public String modeloIAConfiguracionSistema;
    public String apiKeyIAConfiguracionSistema;
    public float umbralAprobacionPorDefectoConfiguracionSistema;
    public int duracionMaximaEvaluacionOralConfiguracionSistema;

    public ConfiguracionSistema() {}

    public int getIdConfiguracionSistema() { return idConfiguracionSistema; }
    public void setIdConfiguracionSistema(int idConfiguracionSistema) { this.idConfiguracionSistema = idConfiguracionSistema; }
}
