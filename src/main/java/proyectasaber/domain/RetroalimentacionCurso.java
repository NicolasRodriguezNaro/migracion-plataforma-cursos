package proyectasaber.domain;

import java.util.Date;

public class RetroalimentacionCurso {

    private int idRetroalimentacionCurso;
    public Date fechaGeneracionRetroalimentacionCurso;
    public String fortalezasRetroalimentacionCurso;
    public String oportunidadesMejoraRetroalimentacionCurso;
    public String recomendacionesRetroalimentacionCurso;
    public int idInscripcion;
    public int idServicioEvaluacionIA;

    public RetroalimentacionCurso() {}

    public int getIdRetroalimentacionCurso() { return idRetroalimentacionCurso; }
    public void setIdRetroalimentacionCurso(int idRetroalimentacionCurso) { this.idRetroalimentacionCurso = idRetroalimentacionCurso; }
}
