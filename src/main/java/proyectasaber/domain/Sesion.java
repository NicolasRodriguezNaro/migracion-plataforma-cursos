package proyectasaber.domain;

import java.util.Date;

public class Sesion {

    private int idSesion;
    public String tokenSesion;
    public Date fechaInicioSesion;
    public Date fechaExpiracionSesion;
    public int idUsuario;

    public Sesion() {}

    public int getIdSesion() { return idSesion; }
    public void setIdSesion(int idSesion) { this.idSesion = idSesion; }
}
