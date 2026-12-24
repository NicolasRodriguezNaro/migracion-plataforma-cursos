package proyectasaber.domain;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import proyectasaber.domain.enums.Rol;
import proyectasaber.domain.enums.TipoPlan;

public class PlanSuscripcion {

    private int idPlanSuscripcion;
    public String nombrePlanSuscripcion;
    public Rol rolAplicablePlanSuscripcion;
    public TipoPlan tipoPlanPlanSuscripcion;
    public BigDecimal precioMensualPlanSuscripcion;
    public List<String> beneficiosPlanSuscripcion = new ArrayList<>();
    public boolean activoPlanSuscripcion;
    public List<Suscripcion> suscripcionesPlanSuscripcion = new ArrayList<>();

    public PlanSuscripcion() {}

    public int getIdPlanSuscripcion() { return idPlanSuscripcion; }
    public void setIdPlanSuscripcion(int idPlanSuscripcion) { this.idPlanSuscripcion = idPlanSuscripcion; }
}
