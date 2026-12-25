package proyectasaber.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import jakarta.persistence.Transient;
import proyectasaber.domain.enums.EstadoSuscripcion;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Entity
@Table(name = "suscripcion")
public class Suscripcion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_suscripcion")
    private int idSuscripcion;

    @Temporal(TemporalType.DATE)
    @Column(name = "fecha_inicio_suscripcion", nullable = false)
    public Date fechaInicioSuscripcion;

    @Temporal(TemporalType.DATE)
    @Column(name = "fecha_fin_suscripcion")
    public Date fechaFinSuscripcion;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_suscripcion", nullable = false)
    public EstadoSuscripcion estadoSuscripcion;

    @Column(name = "id_usuario_con_suscripcion", nullable = false)
    public int idUsuarioConSuscripcion;

    @Column(name = "id_plan_suscripcion", nullable = false)
    public int idPlanSuscripcion;

    @Transient
    public List<Pago> pagosSuscripcion = new ArrayList<>();

    public Suscripcion() {}

    @PrePersist
    void valoresPorDefecto() {
        if (fechaInicioSuscripcion == null) fechaInicioSuscripcion = new Date();
        if (estadoSuscripcion == null) estadoSuscripcion = EstadoSuscripcion.PENDIENTE;
    }

    public int getIdSuscripcion() { return idSuscripcion; }
    public void setIdSuscripcion(int idSuscripcion) { this.idSuscripcion = idSuscripcion; }
}
