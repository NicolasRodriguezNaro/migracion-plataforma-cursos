package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import proyectasaber.domain.TemaCompletado;
import proyectasaber.domain.TemaCompletadoId;

/** Repositorio Spring Data JPA de tema_completado. */
public interface TemaCompletadoRepository extends JpaRepository<TemaCompletado, TemaCompletadoId> {

    @Modifying
    @Transactional
    @Query(value = "INSERT INTO tema_completado (id_inscripcion, id_tema) VALUES (:idInscripcion, :idTema) "
            + "ON DUPLICATE KEY UPDATE fecha_completado_tema = fecha_completado_tema",
            nativeQuery = true)
    int marcar(@Param("idInscripcion") int idInscripcion, @Param("idTema") int idTema);

    @Query(value = "SELECT COUNT(DISTINCT tc.id_tema) "
            + "FROM tema_completado tc "
            + "JOIN tema t ON t.id_tema = tc.id_tema "
            + "JOIN modulo m ON m.id_modulo = t.id_modulo "
            + "JOIN inscripcion i ON i.id_inscripcion = tc.id_inscripcion "
            + "AND i.id_curso_version = m.id_curso_version "
            + "WHERE tc.id_inscripcion = :idInscripcion", nativeQuery = true)
    int contarTemasValidos(@Param("idInscripcion") int idInscripcion);
}
