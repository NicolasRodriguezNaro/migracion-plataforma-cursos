package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import proyectasaber.domain.Curso;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * Repositorio Spring Data JPA de curso. Las consultas agregadas sobre otras
 * tablas usan SQL nativo equivalente al DAO original.
 */
public interface CursoRepository extends JpaRepository<Curso, Integer> {

    @Query("select c from Curso c where c.idDocente = :idDocente")
    List<Curso> listarPorDocente(@Param("idDocente") int idDocente);

    @Modifying
    @Transactional
    @Query("update Curso c set c.fechaCreacionCurso = :fecha, c.activoCurso = :activo, "
            + "c.precioCurso = :precio, c.idDocente = :idDocente where c.idCurso = :id")
    int actualizarCampos(@Param("id") int id,
                         @Param("fecha") Date fecha,
                         @Param("activo") boolean activo,
                         @Param("precio") BigDecimal precio,
                         @Param("idDocente") int idDocente);

    @Modifying
    @Transactional
    @Query("update Curso c set c.activoCurso = :activo where c.idCurso = :id")
    int cambiarActivo(@Param("id") int id, @Param("activo") boolean activo);

    @Query(value = "SELECT COUNT(*) FROM curso WHERE id_docente = :idDocente AND activo_curso = 1",
            nativeQuery = true)
    long contarCursosActivos(@Param("idDocente") int idDocente);

    @Query(value = "SELECT COUNT(*) FROM curso WHERE activo_curso = 1", nativeQuery = true)
    long contarCursosActivosGlobal();

    @Query(value = "SELECT COUNT(*) FROM inscripcion i "
            + "INNER JOIN curso_version cv ON i.id_curso_version = cv.id_curso_version "
            + "INNER JOIN curso c ON cv.id_curso = c.id_curso "
            + "WHERE c.id_docente = :idDocente AND c.activo_curso = 1", nativeQuery = true)
    long contarInscritosTotales(@Param("idDocente") int idDocente);

    @Query(value = "SELECT COALESCE(AVG(i.progreso_porcentaje_inscripcion), 0) FROM inscripcion i "
            + "INNER JOIN curso_version cv ON i.id_curso_version = cv.id_curso_version "
            + "INNER JOIN curso c ON cv.id_curso = c.id_curso "
            + "WHERE c.id_docente = :idDocente AND c.activo_curso = 1", nativeQuery = true)
    double promedioProgresoInscripciones(@Param("idDocente") int idDocente);

    @Query(value = "SELECT COUNT(*) FROM certificado ce "
            + "INNER JOIN curso_version cv ON ce.id_curso_version = cv.id_curso_version "
            + "INNER JOIN curso c ON cv.id_curso = c.id_curso "
            + "WHERE c.id_docente = :idDocente AND c.activo_curso = 1", nativeQuery = true)
    long contarCertificados(@Param("idDocente") int idDocente);

    // --- Consultas de historial para impedir borrados con datos academicos ---

    @Query(value = "SELECT COUNT(*) FROM inscripcion i INNER JOIN curso_version cv "
            + "ON cv.id_curso_version = i.id_curso_version WHERE cv.id_curso = :idCurso",
            nativeQuery = true)
    long contarInscripcionesCurso(@Param("idCurso") int idCurso);

    @Query(value = "SELECT COUNT(*) FROM certificado ce INNER JOIN curso_version cv "
            + "ON cv.id_curso_version = ce.id_curso_version WHERE cv.id_curso = :idCurso",
            nativeQuery = true)
    long contarCertificadosCurso(@Param("idCurso") int idCurso);

    @Query(value = "SELECT COUNT(*) FROM resultado_evaluacion r "
            + "INNER JOIN inscripcion i ON i.id_inscripcion = r.id_inscripcion "
            + "INNER JOIN curso_version cv ON cv.id_curso_version = i.id_curso_version "
            + "WHERE cv.id_curso = :idCurso", nativeQuery = true)
    long contarResultadosCurso(@Param("idCurso") int idCurso);

    @Query(value = "SELECT COUNT(*) FROM reporte_desempeno rp INNER JOIN curso_version cv "
            + "ON cv.id_curso_version = rp.id_curso_version WHERE cv.id_curso = :idCurso",
            nativeQuery = true)
    long contarReportesCurso(@Param("idCurso") int idCurso);

    @Query(value = "SELECT COUNT(*) FROM retroalimentacion_curso rt "
            + "INNER JOIN inscripcion i ON i.id_inscripcion = rt.id_inscripcion "
            + "INNER JOIN curso_version cv ON cv.id_curso_version = i.id_curso_version "
            + "WHERE cv.id_curso = :idCurso", nativeQuery = true)
    long contarRetroalimentacionCurso(@Param("idCurso") int idCurso);

    @Query(value = "SELECT COUNT(*) FROM sesion_evaluacion_oral so "
            + "INNER JOIN inscripcion i ON i.id_inscripcion = so.id_inscripcion "
            + "INNER JOIN curso_version cv ON cv.id_curso_version = i.id_curso_version "
            + "WHERE cv.id_curso = :idCurso", nativeQuery = true)
    long contarSesionesOralesCurso(@Param("idCurso") int idCurso);
}
