package proyectasaber.domain;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Entity
@Table(name = "evaluacion_oral")
@DiscriminatorValue("ORAL")
@PrimaryKeyJoinColumn(name = "id_evaluacion_oral", referencedColumnName = "id_evaluacion")
public class EvaluacionOral extends Evaluacion {

    private static final Set<String> ESTADOS = new HashSet<>(Arrays.asList(
            "PENDIENTE", "EN_PROCESO", "FINALIZADA", "ERROR"));

    @Column(name = "estado_evaluacion_oral")
    public String estadoEvaluacionOral;

    @Transient
    public ConfiguracionEvaluacionIA configuracionEvaluacionIAEvaluacionOral;

    @Transient
    public List<SesionEvaluacionOral> sesionesEvaluacionOralEvaluacionOral = new ArrayList<>();

    public EvaluacionOral() {}

    @PostLoad
    void marcarTipo() {
        tipo = "ORAL";
    }

    @PrePersist
    @PreUpdate
    void normalizarEstado() {
        if (estadoEvaluacionOral == null) {
            estadoEvaluacionOral = "PENDIENTE";
            return;
        }
        String e = estadoEvaluacionOral.trim().toUpperCase(Locale.ROOT);
        estadoEvaluacionOral = ESTADOS.contains(e) ? e : "PENDIENTE";
    }

    public int getIdEvaluacionOral() { return getIdEvaluacion(); }
    public void setIdEvaluacionOral(int idEvaluacionOral) { setIdEvaluacion(idEvaluacionOral); }
}
