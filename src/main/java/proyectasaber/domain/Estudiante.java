package proyectasaber.domain;

public class Estudiante extends Aprendiz {

    private int idEstudiante;
    public String gradoEstudiante;
    public String institucionEstudiante;

    public Estudiante() {}

    public int getIdEstudiante() { return idEstudiante; }
    public void setIdEstudiante(int idEstudiante) { this.idEstudiante = idEstudiante; }
}
