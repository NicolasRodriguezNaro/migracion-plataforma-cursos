package proyectasaber.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "estudiante")
public class Estudiante extends Aprendiz {

    @Id
    @Column(name = "id_estudiante")
    private int idEstudiante;

    @Column(name = "grado_estudiante", length = 50)
    public String gradoEstudiante;

    @Column(name = "institucion_estudiante", length = 150)
    public String institucionEstudiante;

    public Estudiante() {}

    public int getIdEstudiante() { return idEstudiante; }
    public void setIdEstudiante(int idEstudiante) { this.idEstudiante = idEstudiante; }
}
