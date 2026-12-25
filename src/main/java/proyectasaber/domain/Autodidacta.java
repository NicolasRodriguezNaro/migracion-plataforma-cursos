package proyectasaber.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "autodidacta")
public class Autodidacta extends Aprendiz {

    @Id
    @Column(name = "id_autodidacta")
    private int idAutodidacta;

    @Column(name = "cargo_autodidacta", length = 100)
    public String cargoAutodidacta;

    @Column(name = "area_interes_autodidacta", length = 150)
    public String areaInteresAutodidacta;

    @Transient
    public List<RutaAprendizaje> rutasAprendizajeAutodidacta = new ArrayList<>();

    public Autodidacta() {}

    public int getIdAutodidacta() { return idAutodidacta; }
    public void setIdAutodidacta(int idAutodidacta) { this.idAutodidacta = idAutodidacta; }
}
