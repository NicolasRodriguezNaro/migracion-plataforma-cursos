package proyectasaber.domain;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import proyectasaber.domain.enums.EstadoSuscripcion;

public class Suscripcion {

    private int idSuscripcion;
    public Date fechaInicioSuscripcion;
    public Date fechaFinSuscripcion;
    public EstadoSuscripcion estadoSuscripcion;
    public int idUsuarioConSuscripcion;
    public int idPlanSuscripcion;
    public List<Pago> pagosSuscripcion = new ArrayList<>();

    public Suscripcion() {}

    public int getIdSuscripcion() { return idSuscripcion; }
    public void setIdSuscripcion(int idSuscripcion) { this.idSuscripcion = idSuscripcion; }
}
