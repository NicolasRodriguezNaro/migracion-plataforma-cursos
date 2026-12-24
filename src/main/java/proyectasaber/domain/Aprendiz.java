package proyectasaber.domain;

import java.util.ArrayList;
import java.util.List;

public abstract class Aprendiz extends UsuarioConSuscripcion {

    private int idAprendiz;
    public List<Inscripcion> inscripcionesAprendiz = new ArrayList<>();

    public Aprendiz() {}

    public int getIdAprendiz() { return idAprendiz; }
    public void setIdAprendiz(int idAprendiz) { this.idAprendiz = idAprendiz; }
}
