package proyectasaber.domain;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import proyectasaber.domain.enums.EstadoSesionOral;

public class SesionEvaluacionOral {

    private int idSesionEvaluacionOral;
    public Date fechaInicioSesionEvaluacionOral;
    public Date fechaFinSesionEvaluacionOral;
    public EstadoSesionOral estadoSesionEvaluacionOral;
    public String proveedorIASesionEvaluacionOral;
    public String modeloIASesionEvaluacionOral;
    public float notaIASesionEvaluacionOral;
    public String justificacionNotaSesionEvaluacionOral;
    public float porcentajeAprobacionAplicadoSesionEvaluacionOral;
    public int idEvaluacionOral;
    public int idInscripcion;
    public int idServicioEvaluacionIA;
    public List<MensajeConversacion> mensajesConversacionSesionEvaluacionOral = new ArrayList<>();

    public SesionEvaluacionOral() {}

    public int getIdSesionEvaluacionOral() { return idSesionEvaluacionOral; }
    public void setIdSesionEvaluacionOral(int idSesionEvaluacionOral) { this.idSesionEvaluacionOral = idSesionEvaluacionOral; }
}
