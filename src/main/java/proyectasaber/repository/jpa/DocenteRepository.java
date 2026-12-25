package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import proyectasaber.domain.Docente;

/** Repositorio Spring Data JPA de la tabla docente. */
public interface DocenteRepository extends JpaRepository<Docente, Integer> {

    @Modifying
    @Transactional
    @Query("update Docente d set d.materiaDocente = :materia, "
            + "d.institucionDocente = :institucion, d.biografiaDocente = :biografia "
            + "where d.idDocente = :id")
    int actualizarCampos(@Param("id") int id,
                         @Param("materia") String materia,
                         @Param("institucion") String institucion,
                         @Param("biografia") String biografia);

    @Modifying
    @Transactional
    @Query("update Docente d set d.biografiaDocente = :biografia where d.idDocente = :id")
    int actualizarBiografia(@Param("id") int id, @Param("biografia") String biografia);

    @Modifying
    @Transactional
    @Query(value = "UPDATE docente SET aprobado_docente = 1, fecha_aprobacion_docente = NOW() "
            + "WHERE id_docente = :id", nativeQuery = true)
    int aprobar(@Param("id") int id);

    @Modifying
    @Transactional
    @Query("update Docente d set d.cuotaAlmacenamientoBytesDocente = :cuota where d.idDocente = :id")
    int actualizarCuota(@Param("id") int id, @Param("cuota") long cuota);

    @Query(value = "SELECT COALESCE(SUM(r.tamano_bytes_recurso_multimedia), 0) "
            + "FROM recurso_multimedia r "
            + "JOIN tema t ON t.id_tema = r.id_tema "
            + "JOIN modulo m ON m.id_modulo = t.id_modulo "
            + "JOIN curso_version cv ON cv.id_curso_version = m.id_curso_version "
            + "JOIN curso c ON c.id_curso = cv.id_curso "
            + "WHERE c.id_docente = :idDocente", nativeQuery = true)
    long usoAlmacenamiento(@Param("idDocente") int idDocente);
}
