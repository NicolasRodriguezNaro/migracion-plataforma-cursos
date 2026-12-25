package proyectasaber.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "modulo")
public class Modulo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_modulo")
    private int idModulo;

    @Column(name = "titulo_modulo", nullable = false, length = 200)
    public String tituloModulo;

    @Column(name = "orden_modulo", nullable = false)
    public int ordenModulo;

    @Column(name = "id_curso_version", nullable = false)
    public int idCursoVersion;

    @Transient
    public List<Tema> temasModulo = new ArrayList<>();

    public Modulo() {}

    public int getIdModulo() { return idModulo; }
    public void setIdModulo(int idModulo) { this.idModulo = idModulo; }
}
