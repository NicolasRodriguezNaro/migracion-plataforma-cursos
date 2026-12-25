package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import proyectasaber.domain.CursoVersion;
import proyectasaber.domain.enums.EstadoCursoVersion;

import java.util.Date;
import java.util.List;

/**
 * Repositorio Spring Data JPA de curso_version.
 */
public interface CursoVersionRepository extends JpaRepository<CursoVersion, Integer> {

    @Query("select cv from CursoVersion cv where cv.idCurso = :idCurso "
            + "order by cv.numeroVersionCursoVersion desc")
    List<CursoVersion> buscarPorCurso(@Param("idCurso") int idCurso);

    @Query("select cv from CursoVersion cv where cv.estadoCursoVersion = :estado "
            + "order by cv.idCursoVersion desc")
    List<CursoVersion> listarPorEstado(@Param("estado") EstadoCursoVersion estado);

    @Query("select cv from CursoVersion cv where cv.idCurso = :idCurso "
            + "and cv.estadoCursoVersion = :estado order by cv.numeroVersionCursoVersion desc")
    List<CursoVersion> listarPorCursoYEstado(@Param("idCurso") int idCurso,
                                             @Param("estado") EstadoCursoVersion estado);

    boolean existsByIdCursoAndEstadoCursoVersion(int idCurso, EstadoCursoVersion estadoCursoVersion);

    @Modifying
    @Transactional
    @Query("update CursoVersion cv set cv.numeroVersionCursoVersion = :numero, "
            + "cv.tituloCursoVersion = :titulo, cv.descripcionCursoVersion = :descripcion, "
            + "cv.nivelDificultadCursoVersion = :nivel, cv.estadoCursoVersion = :estado, "
            + "cv.fechaAprobacionCursoVersion = :fecha, "
            + "cv.umbralAprobacionCursoVersion = :umbral, cv.idCurso = :idCurso "
            + "where cv.idCursoVersion = :id")
    int actualizarCampos(@Param("id") int id,
                         @Param("numero") int numero,
                         @Param("titulo") String titulo,
                         @Param("descripcion") String descripcion,
                         @Param("nivel") String nivel,
                         @Param("estado") EstadoCursoVersion estado,
                         @Param("fecha") Date fecha,
                         @Param("umbral") float umbral,
                         @Param("idCurso") int idCurso);

    @Modifying
    @Transactional
    @Query("update CursoVersion cv set cv.idCurso = :idCurso where cv.idCursoVersion = :id")
    int asignarCurso(@Param("id") int id, @Param("idCurso") int idCurso);

    @Modifying
    @Transactional
    @Query(value = "UPDATE curso_version SET id_curso = NULL WHERE id_curso_version = :id", nativeQuery = true)
    int desasignarCurso(@Param("id") int id);

    @Modifying
    @Transactional
    @Query("update CursoVersion cv set cv.umbralAprobacionCursoVersion = :umbral "
            + "where cv.idCursoVersion = :id")
    int actualizarUmbral(@Param("id") int id, @Param("umbral") float umbral);

    @Modifying
    @Transactional
    @Query(value = "UPDATE curso_version SET estado_curso_version = 'APROBADO', "
            + "fecha_aprobacion_curso_version = NOW() WHERE id_curso_version = :id", nativeQuery = true)
    int aprobar(@Param("id") int id);

    @Modifying
    @Transactional
    @Query(value = "UPDATE curso_version SET estado_curso_version = 'PENDIENTE', "
            + "fecha_aprobacion_curso_version = NULL WHERE id_curso_version = :id", nativeQuery = true)
    int devolverAPendiente(@Param("id") int id);

    @Modifying
    @Transactional
    @Query(value = "UPDATE curso_version SET estado_curso_version = 'PENDIENTE', "
            + "fecha_aprobacion_curso_version = NULL WHERE id_curso_version = :id "
            + "AND estado_curso_version = 'BORRADOR'", nativeQuery = true)
    int enviarARevision(@Param("id") int id);

    @Modifying
    @Transactional
    @Query(value = "UPDATE curso_version SET estado_curso_version = 'BORRADOR', "
            + "fecha_aprobacion_curso_version = NULL WHERE id_curso_version = :id", nativeQuery = true)
    int marcarBorrador(@Param("id") int id);
}
