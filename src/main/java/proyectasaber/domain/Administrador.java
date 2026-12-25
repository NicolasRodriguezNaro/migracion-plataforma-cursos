package proyectasaber.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "administrador")
public class Administrador extends Usuario {

    @Id
    @Column(name = "id_administrador")
    private int idAdministrador;

    @Column(name = "cargo_administrador", length = 100)
    public String cargoAdministrador;

    public Administrador() {}

    public int getIdAdministrador() { return idAdministrador; }
    public void setIdAdministrador(int idAdministrador) { this.idAdministrador = idAdministrador; }
}
