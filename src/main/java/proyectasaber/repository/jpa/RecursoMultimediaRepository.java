package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import proyectasaber.domain.RecursoMultimedia;
import proyectasaber.domain.enums.TipoRecurso;

import java.util.List;

/** Repositorio Spring Data JPA de recurso_multimedia. */
public interface RecursoMultimediaRepository extends JpaRepository<RecursoMultimedia, Integer> {

    List<RecursoMultimedia> findByIdTema(int idTema);

    @Modifying
    @Transactional
    @Query("update RecursoMultimedia r set r.tipoRecursoMultimedia = :tipo, "
            + "r.urlRecursoMultimedia = :url, r.formatoRecursoMultimedia = :formato, "
            + "r.duracionSegundosRecursoMultimedia = :duracion, "
            + "r.tamanoBytesRecursoMultimedia = :tamano "
            + "where r.idRecursoMultimedia = :id")
    int actualizarCampos(@Param("id") int id,
                         @Param("tipo") TipoRecurso tipo,
                         @Param("url") String url,
                         @Param("formato") String formato,
                         @Param("duracion") int duracion,
                         @Param("tamano") long tamano);

    @Modifying
    @Transactional
    @Query("delete from RecursoMultimedia r where r.idRecursoMultimedia = :id and r.idTema = :idTema")
    int eliminarPorIdYTema(@Param("id") int id, @Param("idTema") int idTema);

    @Modifying
    @Transactional
    @Query("update RecursoMultimedia r set r.idTema = :idTema where r.idRecursoMultimedia = :id")
    int asignarTema(@Param("id") int id, @Param("idTema") int idTema);

    @Modifying
    @Transactional
    @Query(value = "UPDATE recurso_multimedia SET id_tema = NULL WHERE id_recurso_multimedia = :id",
            nativeQuery = true)
    int desasignarTema(@Param("id") int id);

    @Query(value = "SELECT COALESCE(SUM(r.tamano_bytes_recurso_multimedia), 0) "
            + "FROM recurso_multimedia r "
            + "JOIN tema t ON t.id_tema = r.id_tema "
            + "JOIN modulo m ON m.id_modulo = t.id_modulo "
            + "JOIN curso_version cv ON cv.id_curso_version = m.id_curso_version "
            + "JOIN curso c ON c.id_curso = cv.id_curso "
            + "WHERE c.id_docente = :idDocente", nativeQuery = true)
    long sumarBytesPorDocente(@Param("idDocente") int idDocente);
}
