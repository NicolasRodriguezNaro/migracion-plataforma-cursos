package proyectasaber.domain;

import java.util.Date;

public class Certificado {

    private int idCertificado;
    public String codigoVerificacionCertificado;
    public Date fechaEmisionCertificado;
    public String firmaDigitalCertificado;
    public String tituloCursoSnapshotCertificado;
    public String descripcionCursoSnapshotCertificado;
    public int numeroVersionCursoCertificado;
    public int idInscripcion;
    public int idCursoVersion;

    public Certificado() {}

    public int getIdCertificado() { return idCertificado; }
    public void setIdCertificado(int idCertificado) { this.idCertificado = idCertificado; }
}
