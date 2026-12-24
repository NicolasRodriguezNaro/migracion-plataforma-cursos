package proyectasaber.domain;

import java.util.ArrayList;
import java.util.List;

public class Autodidacta extends Aprendiz {

    private int idAutodidacta;
    public String cargoAutodidacta;
    public String areaInteresAutodidacta;
    public List<RutaAprendizaje> rutasAprendizajeAutodidacta = new ArrayList<>();

    public Autodidacta() {}

    public int getIdAutodidacta() { return idAutodidacta; }
    public void setIdAutodidacta(int idAutodidacta) { this.idAutodidacta = idAutodidacta; }
}
