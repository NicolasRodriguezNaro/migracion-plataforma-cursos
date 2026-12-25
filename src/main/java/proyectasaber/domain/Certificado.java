package proyectasaber.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;

import java.util.Date;

@Entity
@Table(name = "certificado")
public class Certificado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_certificado")
    private int idCertificado;

    @Column(name = "codigo_verificacion_certificado", nullable = false, length = 100, unique = true)
    public String codigoVerificacionCertificado;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "fecha_emision_certificado")
    public Date fechaEmisionCertificado;

    @Column(name = "firma_digital_certificado", length = 255)
    public String firmaDigitalCertificado;

    @Column(name = "titulo_curso_snapshot_certificado", length = 200)
    public String tituloCursoSnapshotCertificado;

    @Column(name = "descripcion_curso_snapshot_certificado", columnDefinition = "TEXT")
    public String descripcionCursoSnapshotCertificado;

    @Column(name = "numero_version_curso_certificado")
    public int numeroVersionCursoCertificado;

    @Column(name = "id_inscripcion", nullable = false, unique = true)
    public int idInscripcion;

    @Column(name = "id_curso_version", nullable = false)
    public int idCursoVersion;

    public Certificado() {}

    @PrePersist
    void completarFecha() {
        if (fechaEmisionCertificado == null) {
            fechaEmisionCertificado = new Date();
        }
    }

    public int getIdCertificado() { return idCertificado; }
    public void setIdCertificado(int idCertificado) { this.idCertificado = idCertificado; }
}
