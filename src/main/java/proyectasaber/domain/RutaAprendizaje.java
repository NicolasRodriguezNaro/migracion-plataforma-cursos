package proyectasaber.domain;

import java.util.ArrayList;
import java.util.List;

public class RutaAprendizaje {

    private int idRutaAprendizaje;
    public String nombreRutaAprendizaje;
    public int nivelRutaAprendizaje;
    public String descripcionRutaAprendizaje;
    public int idAutodidacta;
    public List<CursoEnRuta> cursosEnRutaRutaAprendizaje = new ArrayList<>();

    public RutaAprendizaje() {}

    public int getIdRutaAprendizaje() { return idRutaAprendizaje; }
    public void setIdRutaAprendizaje(int idRutaAprendizaje) { this.idRutaAprendizaje = idRutaAprendizaje; }
}
