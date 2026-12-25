package proyectasaber.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;

import java.util.Date;

/** Registro idempotente de un tema completado por una inscripcion. */
@Entity
@Table(name = "tema_completado")
@IdClass(TemaCompletadoId.class)
public class TemaCompletado {

    @Id
    @Column(name = "id_inscripcion", nullable = false)
    private int idInscripcion;

    @Id
    @Column(name = "id_tema", nullable = false)
    private int idTema;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "fecha_completado_tema")
    private Date fechaCompletadoTema;

    public TemaCompletado() {}

    public int getIdInscripcion() { return idInscripcion; }
    public void setIdInscripcion(int idInscripcion) { this.idInscripcion = idInscripcion; }
    public int getIdTema() { return idTema; }
    public void setIdTema(int idTema) { this.idTema = idTema; }
    public Date getFechaCompletadoTema() { return fechaCompletadoTema; }
    public void setFechaCompletadoTema(Date fechaCompletadoTema) { this.fechaCompletadoTema = fechaCompletadoTema; }
}
