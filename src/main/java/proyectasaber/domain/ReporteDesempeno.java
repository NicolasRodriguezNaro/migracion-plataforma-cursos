package proyectasaber.domain;

import java.util.Date;

public class ReporteDesempeno {

    private int idReporteDesempeno;
    public String periodoReporteDesempeno;
    public Date fechaGeneracionReporteDesempeno;
    public float promedioNotasReporteDesempeno;
    public int totalInscripcionesReporteDesempeno;
    public String archivoUrlReporteDesempeno;
    public int idCursoVersion;

    public ReporteDesempeno() {}

    public int getIdReporteDesempeno() { return idReporteDesempeno; }
    public void setIdReporteDesempeno(int idReporteDesempeno) { this.idReporteDesempeno = idReporteDesempeno; }
}
