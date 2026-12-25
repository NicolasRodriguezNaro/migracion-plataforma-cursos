package proyectasaber.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "plan_creador")
public class PlanCreadorEntidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_plan_creador")
    private int idPlan;

    @Column(name = "codigo_plan_creador", nullable = false, length = 30)
    public String codigo;

    @Column(name = "nombre_plan_creador", nullable = false, length = 100)
    public String nombre;

    @Column(name = "descripcion_plan_creador", length = 255)
    public String descripcion;

    @Column(name = "precio_mensual_plan_creador", nullable = false, precision = 12, scale = 2)
    public BigDecimal precioMensual = BigDecimal.ZERO;

    @Column(name = "precio_anual_plan_creador", nullable = false, precision = 12, scale = 2)
    public BigDecimal precioAnual = BigDecimal.ZERO;

    @Column(name = "recaudo_plan_creador", nullable = false, length = 20)
    public String recaudo = "PLATAFORMA";

    @Column(name = "activo_plan_creador", nullable = false)
    public boolean activo = true;

    @Column(name = "orden_plan_creador", nullable = false)
    public int orden = 1;

    public int getIdPlan() { return idPlan; }
    public void setIdPlan(int idPlan) { this.idPlan = idPlan; }
}
