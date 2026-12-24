package proyectasaber.domain;

import java.util.ArrayList;
import java.util.List;

public class Pregunta {

    private int idPregunta;
    public String enunciadoPregunta;
    public List<String> opcionesPregunta = new ArrayList<>();
    public String respuestaCorrectaPregunta;
    public int idEvaluacion;

    public Pregunta() {}

    public int getIdPregunta() { return idPregunta; }
    public void setIdPregunta(int idPregunta) { this.idPregunta = idPregunta; }
}
