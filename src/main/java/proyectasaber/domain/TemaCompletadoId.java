package proyectasaber.domain;

import java.io.Serializable;
import java.util.Objects;

/** Clave compuesta (id_inscripcion, id_tema) de tema_completado. */
public class TemaCompletadoId implements Serializable {

    private static final long serialVersionUID = 1L;

    private int idInscripcion;
    private int idTema;

    public TemaCompletadoId() {}

    public TemaCompletadoId(int idInscripcion, int idTema) {
        this.idInscripcion = idInscripcion;
        this.idTema = idTema;
    }

    public int getIdInscripcion() { return idInscripcion; }
    public void setIdInscripcion(int idInscripcion) { this.idInscripcion = idInscripcion; }
    public int getIdTema() { return idTema; }
    public void setIdTema(int idTema) { this.idTema = idTema; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TemaCompletadoId that)) return false;
        return idInscripcion == that.idInscripcion && idTema == that.idTema;
    }

    @Override
    public int hashCode() {
        return Objects.hash(idInscripcion, idTema);
    }
}
