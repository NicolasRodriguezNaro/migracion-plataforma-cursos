package proyectasaber.domain;

import java.util.ArrayList;
import java.util.List;

public class Modulo {

    private int idModulo;
    public String tituloModulo;
    public int ordenModulo;
    public int idCursoVersion;
    public List<Tema> temasModulo = new ArrayList<>();

    public Modulo() {}

    public int getIdModulo() { return idModulo; }
    public void setIdModulo(int idModulo) { this.idModulo = idModulo; }
}
