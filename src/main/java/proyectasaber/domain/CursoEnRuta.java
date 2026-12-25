package proyectasaber.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "curso_en_ruta")
public class CursoEnRuta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_curso_en_ruta")
    private int idCursoEnRuta;

    @Column(name = "orden_curso_en_ruta", nullable = false)
    public int ordenCursoEnRuta;

    @Column(name = "id_ruta_aprendizaje", nullable = false)
    public int idRutaAprendizaje;

    @Column(name = "id_curso", nullable = false)
    public int idCurso;

    public CursoEnRuta() {}

    public int getIdCursoEnRuta() { return idCursoEnRuta; }
    public void setIdCursoEnRuta(int idCursoEnRuta) { this.idCursoEnRuta = idCursoEnRuta; }
}
