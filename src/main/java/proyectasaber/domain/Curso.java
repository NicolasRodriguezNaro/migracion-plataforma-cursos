package proyectasaber.domain;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class Curso {

    private int idCurso;
    public Date fechaCreacionCurso;
    public boolean activoCurso;
    public BigDecimal precioCurso = BigDecimal.ZERO;
    public int idDocente;
    public List<CursoVersion> cursoVersionesCurso = new ArrayList<>();

    public Curso() {}

    public int getIdCurso() { return idCurso; }
    public void setIdCurso(int idCurso) { this.idCurso = idCurso; }
}
