package proyectasaber.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import jakarta.persistence.Transient;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "docente")
public class Docente extends UsuarioConSuscripcion {

    @Id
    @Column(name = "id_docente")
    private int idDocente;

    @Column(name = "materia_docente", length = 100)
    public String materiaDocente;

    @Column(name = "institucion_docente", length = 150)
    public String institucionDocente;

    @Column(name = "biografia_docente", columnDefinition = "TEXT")
    public String biografiaDocente;

    @Column(name = "aprobado_docente", nullable = false)
    public boolean aprobadoDocente;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "fecha_aprobacion_docente")
    public java.util.Date fechaAprobacionDocente;

    @Column(name = "cuota_almacenamiento_bytes_docente", nullable = false)
    public long cuotaAlmacenamientoBytesDocente = 2147483648L;

    @Transient
    public List<Curso> cursosDocente = new ArrayList<>();

    public Docente() {}

    public int getIdDocente() { return idDocente; }
    public void setIdDocente(int idDocente) { this.idDocente = idDocente; }
}
