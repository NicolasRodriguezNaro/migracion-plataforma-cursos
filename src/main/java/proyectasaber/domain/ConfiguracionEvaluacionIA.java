package proyectasaber.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

/**
 * Configuracion de IA de una evaluacion oral. En la base de datos
 * id_evaluacion_oral puede ser NULL; en memoria se expone como 0 igual que
 * hacia ConfiguracionEvaluacionIADAO.
 */
@Entity
@Table(name = "configuracion_evaluacion_ia")
public class ConfiguracionEvaluacionIA {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_configuracion_evaluacion_ia")
    private int idConfiguracionEvaluacionIA;

    @Column(name = "prompt_comportamiento_configuracion_evaluacion_ia", columnDefinition = "TEXT")
    public String promptComportamientoConfiguracionEvaluacionIA;

    @Column(name = "instrucciones_voz_configuracion_evaluacion_ia", columnDefinition = "TEXT")
    public String instruccionesVozConfiguracionEvaluacionIA;

    @Column(name = "criterio_calificacion_configuracion_evaluacion_ia", columnDefinition = "TEXT")
    public String criterioCalificacionConfiguracionEvaluacionIA;

    @Column(name = "porcentaje_minimo_aprobacion_configuracion_evaluacion_ia")
    public float porcentajeMinimoAprobacionConfiguracionEvaluacionIA;

    @Column(name = "duracion_maxima_segundos_configuracion_evaluacion_ia")
    public int duracionMaximaSegundosConfiguracionEvaluacionIA;

    @Column(name = "id_evaluacion_oral")
    private Integer idEvaluacionOralDb;

    @Transient
    public int idEvaluacionOral;

    public ConfiguracionEvaluacionIA() {}

    @PostLoad
    void cargarIdEvaluacionOral() {
        idEvaluacionOral = idEvaluacionOralDb != null ? idEvaluacionOralDb : 0;
    }

    @PrePersist
    @PreUpdate
    void sincronizarIdEvaluacionOral() {
        idEvaluacionOralDb = idEvaluacionOral > 0 ? idEvaluacionOral : null;
    }

    public int getIdConfiguracionEvaluacionIA() { return idConfiguracionEvaluacionIA; }
    public void setIdConfiguracionEvaluacionIA(int idConfiguracionEvaluacionIA) { this.idConfiguracionEvaluacionIA = idConfiguracionEvaluacionIA; }
}
