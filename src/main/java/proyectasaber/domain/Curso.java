package proyectasaber.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import jakarta.persistence.Transient;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Entity
@Table(name = "curso")
public class Curso {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_curso")
    private int idCurso;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "fecha_creacion_curso")
    public Date fechaCreacionCurso;

    @Column(name = "activo_curso", nullable = false)
    public boolean activoCurso;

    @Column(name = "precio_curso", nullable = false, precision = 10, scale = 2)
    public BigDecimal precioCurso = BigDecimal.ZERO;

    @Column(name = "id_docente", nullable = false)
    public int idDocente;

    @Transient
    public List<CursoVersion> cursoVersionesCurso = new ArrayList<>();

    public Curso() {}

    public int getIdCurso() { return idCurso; }
    public void setIdCurso(int idCurso) { this.idCurso = idCurso; }
}
