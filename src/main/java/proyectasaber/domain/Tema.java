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
@Table(name = "tema")
public class Tema {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_tema")
    private int idTema;

    @Column(name = "titulo_tema", nullable = false, length = 200)
    public String tituloTema;

    @Column(name = "contenido_tema", columnDefinition = "TEXT")
    public String contenidoTema;

    @Column(name = "orden_tema", nullable = false)
    public int ordenTema;

    @Column(name = "id_modulo", nullable = false)
    public int idModulo;

    @Transient
    public List<RecursoMultimedia> recursosMultimediaTema = new ArrayList<>();

    @Transient
    public Evaluacion evaluacionTema;

    public Tema() {}

    public int getIdTema() { return idTema; }
    public void setIdTema(int idTema) { this.idTema = idTema; }
}
