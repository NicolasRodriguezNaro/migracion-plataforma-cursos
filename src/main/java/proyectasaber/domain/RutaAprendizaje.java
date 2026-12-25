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
@Table(name = "ruta_aprendizaje")
public class RutaAprendizaje {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_ruta_aprendizaje")
    private int idRutaAprendizaje;

    @Column(name = "nombre_ruta_aprendizaje", nullable = false, length = 200)
    public String nombreRutaAprendizaje;

    @Column(name = "nivel_ruta_aprendizaje")
    public int nivelRutaAprendizaje;

    @Column(name = "descripcion_ruta_aprendizaje", columnDefinition = "TEXT")
    public String descripcionRutaAprendizaje;

    @Column(name = "id_autodidacta", nullable = false)
    public int idAutodidacta;

    @Transient
    public List<CursoEnRuta> cursosEnRutaRutaAprendizaje = new ArrayList<>();

    public RutaAprendizaje() {}

    public int getIdRutaAprendizaje() { return idRutaAprendizaje; }
    public void setIdRutaAprendizaje(int idRutaAprendizaje) { this.idRutaAprendizaje = idRutaAprendizaje; }
}
