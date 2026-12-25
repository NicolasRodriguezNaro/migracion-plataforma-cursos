package proyectasaber.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Registro del catalogo servicio_evaluacion_ia (la tabla solo tiene el id).
 * Se usa un nombre distinto al del servicio de IA para evitar colision.
 */
@Entity
@Table(name = "servicio_evaluacion_ia")
public class ServicioEvaluacionIARegistro {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_servicio_evaluacion_ia")
    private int idServicioEvaluacionIA;

    public ServicioEvaluacionIARegistro() {}

    public int getIdServicioEvaluacionIA() { return idServicioEvaluacionIA; }
    public void setIdServicioEvaluacionIA(int idServicioEvaluacionIA) { this.idServicioEvaluacionIA = idServicioEvaluacionIA; }
}
