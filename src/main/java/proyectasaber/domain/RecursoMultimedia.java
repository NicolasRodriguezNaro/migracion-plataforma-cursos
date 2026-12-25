package proyectasaber.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import proyectasaber.domain.enums.TipoRecurso;

@Entity
@Table(name = "recurso_multimedia")
public class RecursoMultimedia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_recurso_multimedia")
    private int idRecursoMultimedia;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_recurso_multimedia", nullable = false)
    public TipoRecurso tipoRecursoMultimedia;

    @Column(name = "url_recurso_multimedia", nullable = false, length = 500)
    public String urlRecursoMultimedia;

    @Column(name = "formato_recurso_multimedia", length = 20)
    public String formatoRecursoMultimedia;

    @Column(name = "duracion_segundos_recurso_multimedia")
    public int duracionSegundosRecursoMultimedia;

    @Column(name = "tamano_bytes_recurso_multimedia", nullable = false)
    public long tamanoBytesRecursoMultimedia;

    @Column(name = "id_tema", nullable = false)
    public int idTema;

    public RecursoMultimedia() {}

    @PrePersist
    void tipoPorDefecto() {
        if (tipoRecursoMultimedia == null) tipoRecursoMultimedia = TipoRecurso.OTRO;
    }

    public int getIdRecursoMultimedia() { return idRecursoMultimedia; }
    public void setIdRecursoMultimedia(int idRecursoMultimedia) { this.idRecursoMultimedia = idRecursoMultimedia; }
}
