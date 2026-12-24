package proyectasaber.domain;

public class Administrador extends Usuario {

    private int idAdministrador;
    public String cargoAdministrador;

    public Administrador() {}

    public int getIdAdministrador() { return idAdministrador; }
    public void setIdAdministrador(int idAdministrador) { this.idAdministrador = idAdministrador; }
}
