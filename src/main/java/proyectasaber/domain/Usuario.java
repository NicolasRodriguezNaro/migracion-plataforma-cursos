package proyectasaber.domain;

import java.util.ArrayList;
import java.util.List;
import proyectasaber.domain.enums.Rol;

public abstract class Usuario {

    private int idUsuario;
    public String nombreUsuario;
    public String emailUsuario;
    public String contrasenaHashUsuario;
    public boolean activoUsuario;
    public Rol rolUsuario;
    public boolean correoVerificadoUsuario;
    public String tokenVerificacionUsuario;
    public java.util.Date fechaExpiracionVerificacionUsuario;
    public List<Sesion> sesionesUsuario = new ArrayList<>();

    public Usuario() {}

    public int getIdUsuario() { return idUsuario; }
    public void setIdUsuario(int idUsuario) { this.idUsuario = idUsuario; }
}
