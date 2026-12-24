package proyectasaber.domain;

import proyectasaber.domain.enums.TipoRecurso;

public class RecursoMultimedia {

    private int idRecursoMultimedia;
    public TipoRecurso tipoRecursoMultimedia;
    public String urlRecursoMultimedia;
    public String formatoRecursoMultimedia;
    public int duracionSegundosRecursoMultimedia;
    public long tamanoBytesRecursoMultimedia;
    public int idTema;

    public RecursoMultimedia() {}

    public int getIdRecursoMultimedia() { return idRecursoMultimedia; }
    public void setIdRecursoMultimedia(int idRecursoMultimedia) { this.idRecursoMultimedia = idRecursoMultimedia; }
}
