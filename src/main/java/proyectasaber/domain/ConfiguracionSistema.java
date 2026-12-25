package proyectasaber.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import proyectasaber.repository.jpa.ApiKeyIAConverter;

/**
 * Configuracion global del sistema (fila unica). La API key de IA se cifra
 * en la base de datos mediante ApiKeyIAConverter.
 */
@Entity
@Table(name = "configuracion_sistema")
public class ConfiguracionSistema {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_configuracion_sistema")
    private int idConfiguracionSistema;

    @Column(name = "proveedor_ia_configuracion_sistema", length = 100)
    public String proveedorIAConfiguracionSistema;

    @Column(name = "modelo_ia_configuracion_sistema", length = 100)
    public String modeloIAConfiguracionSistema;

    @Convert(converter = ApiKeyIAConverter.class)
    @Column(name = "api_key_ia_configuracion_sistema", length = 512)
    public String apiKeyIAConfiguracionSistema;

    @Column(name = "umbral_aprobacion_por_defecto_configuracion_sistema")
    public float umbralAprobacionPorDefectoConfiguracionSistema;

    @Column(name = "duracion_maxima_evaluacion_oral_configuracion_sistema")
    public int duracionMaximaEvaluacionOralConfiguracionSistema;

    public ConfiguracionSistema() {}

    public int getIdConfiguracionSistema() { return idConfiguracionSistema; }
    public void setIdConfiguracionSistema(int idConfiguracionSistema) { this.idConfiguracionSistema = idConfiguracionSistema; }
}
