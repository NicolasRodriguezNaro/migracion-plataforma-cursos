package proyectasaber.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import proyectasaber.domain.enums.Rol;
import proyectasaber.domain.enums.TipoPlan;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "plan_suscripcion")
public class PlanSuscripcion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_plan_suscripcion")
    private int idPlanSuscripcion;

    @Column(name = "nombre_plan_suscripcion", nullable = false, length = 100)
    public String nombrePlanSuscripcion;

    @Enumerated(EnumType.STRING)
    @Column(name = "rol_aplicable_plan_suscripcion", nullable = false)
    public Rol rolAplicablePlanSuscripcion;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_plan_plan_suscripcion", nullable = false)
    public TipoPlan tipoPlanPlanSuscripcion;

    @Column(name = "precio_mensual_plan_suscripcion", nullable = false, precision = 12, scale = 2)
    public BigDecimal precioMensualPlanSuscripcion;

    /** Beneficios tal como se guardan en el TEXT: separados por coma. */
    @Column(name = "beneficios_plan_suscripcion", columnDefinition = "TEXT")
    private String beneficiosPlanSuscripcionDb;

    @Transient
    public List<String> beneficiosPlanSuscripcion = new ArrayList<>();

    @Column(name = "activo_plan_suscripcion", nullable = false)
    public boolean activoPlanSuscripcion;

    @Transient
    public List<Suscripcion> suscripcionesPlanSuscripcion = new ArrayList<>();

    public PlanSuscripcion() {}

    @PostLoad
    void cargarBeneficios() {
        List<String> lista = new ArrayList<>();
        if (beneficiosPlanSuscripcionDb != null && !beneficiosPlanSuscripcionDb.trim().isEmpty()) {
            for (String b : beneficiosPlanSuscripcionDb.split(",")) {
                lista.add(b.trim());
            }
        }
        beneficiosPlanSuscripcion = lista;
    }

    @PrePersist
    @PreUpdate
    void sincronizarBeneficios() {
        if (beneficiosPlanSuscripcion == null) {
            beneficiosPlanSuscripcionDb = null;
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < beneficiosPlanSuscripcion.size(); i++) {
            sb.append(beneficiosPlanSuscripcion.get(i));
            if (i < beneficiosPlanSuscripcion.size() - 1) sb.append(", ");
        }
        beneficiosPlanSuscripcionDb = sb.toString();
    }

    public int getIdPlanSuscripcion() { return idPlanSuscripcion; }
    public void setIdPlanSuscripcion(int idPlanSuscripcion) { this.idPlanSuscripcion = idPlanSuscripcion; }
}
