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
@Table(name = "reporte_desempeno")
public class ReporteDesempeno {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_reporte_desempeno")
    private int idReporteDesempeno;

    @Column(name = "periodo_reporte_desempeno", length = 50)
    public String periodoReporteDesempeno;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "fecha_generacion_reporte_desempeno")
    public Date fechaGeneracionReporteDesempeno;

    @Column(name = "promedio_notas_reporte_desempeno")
    public float promedioNotasReporteDesempeno;

    @Column(name = "total_inscripciones_reporte_desempeno")
    public int totalInscripcionesReporteDesempeno;

    @Column(name = "archivo_url_reporte_desempeno", length = 500)
    public String archivoUrlReporteDesempeno;

    @Column(name = "id_curso_version", nullable = false)
    public int idCursoVersion;

    public ReporteDesempeno() {}

    @PrePersist
    void completarFecha() {
        if (fechaGeneracionReporteDesempeno == null) {
            fechaGeneracionReporteDesempeno = new Date();
        }
    }

    public int getIdReporteDesempeno() { return idReporteDesempeno; }
    public void setIdReporteDesempeno(int idReporteDesempeno) { this.idReporteDesempeno = idReporteDesempeno; }
}
