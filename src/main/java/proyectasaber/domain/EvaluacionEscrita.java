package proyectasaber.domain;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "evaluacion_escrita")
@DiscriminatorValue("ESCRITA")
@PrimaryKeyJoinColumn(name = "id_evaluacion_escrita", referencedColumnName = "id_evaluacion")
public class EvaluacionEscrita extends Evaluacion {

    @Column(name = "tiempo_limite_minutos_evaluacion_escrita")
    public int tiempoLimiteMinutosEvaluacionEscrita;

    @Transient
    public List<Pregunta> preguntasEvaluacionEscrita = new ArrayList<>();

    public EvaluacionEscrita() {}

    @PostLoad
    void marcarTipo() {
        tipo = "ESCRITA";
    }

    public int getIdEvaluacionEscrita() { return getIdEvaluacion(); }
    public void setIdEvaluacionEscrita(int idEvaluacionEscrita) { setIdEvaluacion(idEvaluacionEscrita); }
}
