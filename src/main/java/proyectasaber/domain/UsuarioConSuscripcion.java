package proyectasaber.domain;

import java.util.ArrayList;
import java.util.List;

public abstract class UsuarioConSuscripcion extends Usuario {

    private int idUsuarioConSuscripcion;
    public List<Suscripcion> suscripcionesUsuarioConSuscripcion = new ArrayList<>();

    public UsuarioConSuscripcion() {}

    public int getIdUsuarioConSuscripcion() { return idUsuarioConSuscripcion; }
    public void setIdUsuarioConSuscripcion(int idUsuarioConSuscripcion) { this.idUsuarioConSuscripcion = idUsuarioConSuscripcion; }
}
