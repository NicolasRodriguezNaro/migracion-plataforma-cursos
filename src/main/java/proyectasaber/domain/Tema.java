package proyectasaber.domain;

import java.util.ArrayList;
import java.util.List;

public class Tema {

    private int idTema;
    public String tituloTema;
    public String contenidoTema;
    public int ordenTema;
    public int idModulo;
    public List<RecursoMultimedia> recursosMultimediaTema = new ArrayList<>();
    public Evaluacion evaluacionTema;

    public Tema() {}

    public int getIdTema() { return idTema; }
    public void setIdTema(int idTema) { this.idTema = idTema; }
}
