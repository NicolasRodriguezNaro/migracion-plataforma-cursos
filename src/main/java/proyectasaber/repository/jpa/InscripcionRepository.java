package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import proyectasaber.domain.Inscripcion;
import proyectasaber.domain.enums.EstadoInscripcion;

import java.util.Date;
import java.util.List;
import java.util.Optional;

/** Repositorio Spring Data JPA de inscripcion. */
public interface InscripcionRepository extends JpaRepository<Inscripcion, Integer> {

    List<Inscripcion> findByIdAprendiz(int idAprendiz);

    List<Inscripcion> findByIdCursoVersion(int idCursoVersion);

    Optional<Inscripcion> findFirstByIdAprendizAndIdCursoVersion(int idAprendiz, int idCursoVersion);

    @Modifying
    @Transactional
    @Query("update Inscripcion i set i.fechaInscripcion = :fecha, "
            + "i.estadoInscripcion = :estado, "
            + "i.progresoPorcentajeInscripcion = :progreso, "
            + "i.temasCompletadosInscripcion = :temas, "
            + "i.idAprendiz = :idAprendiz, i.idCursoVersion = :idCursoVersion "
            + "where i.idInscripcion = :id")
    int actualizarCampos(@Param("id") int id,
                         @Param("fecha") Date fecha,
                         @Param("estado") EstadoInscripcion estado,
                         @Param("progreso") float progreso,
                         @Param("temas") int temas,
                         @Param("idAprendiz") int idAprendiz,
                         @Param("idCursoVersion") int idCursoVersion);

    @Modifying
    @Transactional
    @Query("update Inscripcion i set i.progresoPorcentajeInscripcion = :progreso, "
            + "i.temasCompletadosInscripcion = :temas where i.idInscripcion = :id")
    int actualizarProgreso(@Param("id") int id,
                           @Param("temas") int temas,
                           @Param("progreso") float progreso);

    @Modifying
    @Transactional
    @Query(value = "UPDATE inscripcion SET estado_inscripcion = 'COMPLETADO', "
            + "progreso_porcentaje_inscripcion = 100 WHERE id_inscripcion = :id",
            nativeQuery = true)
    int finalizar(@Param("id") int id);

    @Modifying
    @Transactional
    @Query(value = "UPDATE inscripcion SET temas_completados_inscripcion = :completados, "
            + "progreso_porcentaje_inscripcion = :progreso, "
            + "estado_inscripcion = CASE "
            + "  WHEN :progreso >= 100 THEN 'COMPLETADO' "
            + "  WHEN estado_inscripcion = 'COMPLETADO' THEN 'EN_CURSO' "
            + "  ELSE estado_inscripcion END "
            + "WHERE id_inscripcion = :id", nativeQuery = true)
    int recalcularProgreso(@Param("id") int id,
                           @Param("completados") int completados,
                           @Param("progreso") float progreso);

    @Query(value = "SELECT COUNT(*) FROM tema t "
            + "INNER JOIN modulo m ON t.id_modulo = m.id_modulo "
            + "WHERE m.id_curso_version = :idCursoVersion", nativeQuery = true)
    int contarTemasDeCursoVersion(@Param("idCursoVersion") int idCursoVersion);

    @Query(value = "SELECT COUNT(*) FROM tema t "
            + "JOIN modulo m ON m.id_modulo = t.id_modulo "
            + "JOIN inscripcion i ON i.id_inscripcion = :idInscripcion "
            + "AND i.id_curso_version = m.id_curso_version "
            + "WHERE t.id_tema = :idTema", nativeQuery = true)
    int contarTemaDeInscripcion(@Param("idInscripcion") int idInscripcion,
                                @Param("idTema") int idTema);

    @Query(value = "SELECT COUNT(*) FROM inscripcion i "
            + "JOIN curso_version cv ON cv.id_curso_version = i.id_curso_version "
            + "JOIN curso c ON c.id_curso = cv.id_curso "
            + "WHERE i.id_aprendiz = :idAprendiz AND c.id_docente = :idDocente",
            nativeQuery = true)
    long contarEstudianteEnCursoDeDocente(@Param("idAprendiz") int idAprendiz,
                                          @Param("idDocente") int idDocente);
}
