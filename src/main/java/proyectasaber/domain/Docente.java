package proyectasaber.domain;

import java.util.ArrayList;
import java.util.List;

public class Docente extends UsuarioConSuscripcion {

    private int idDocente;
    public String materiaDocente;
    public String institucionDocente;
    public String biografiaDocente;
    public boolean aprobadoDocente;
    public java.util.Date fechaAprobacionDocente;
    public long cuotaAlmacenamientoBytesDocente = 2147483648L;
    public List<Curso> cursosDocente = new ArrayList<>();

    public Docente() {}

    public int getIdDocente() { return idDocente; }
    public void setIdDocente(int idDocente) { this.idDocente = idDocente; }
}
