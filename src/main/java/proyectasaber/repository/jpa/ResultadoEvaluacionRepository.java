package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import proyectasaber.domain.ResultadoEvaluacion;
import proyectasaber.domain.enums.EstadoResultado;

import java.util.Date;
import java.util.List;

/** Repositorio Spring Data JPA de resultado_evaluacion. */
public interface ResultadoEvaluacionRepository extends JpaRepository<ResultadoEvaluacion, Integer> {

    @Query("select r from ResultadoEvaluacion r where r.idInscripcion = :idInscripcion")
    List<ResultadoEvaluacion> buscarPorInscripcion(@Param("idInscripcion") int idInscripcion);

    @Query("select r from ResultadoEvaluacion r where r.idInscripcion in "
            + "(select i.idInscripcion from Inscripcion i where i.idAprendiz = :idAprendiz)")
    List<ResultadoEvaluacion> buscarPorAprendiz(@Param("idAprendiz") int idAprendiz);

    @Query("select count(r) from ResultadoEvaluacion r where r.idEvaluacion = :idEvaluacion "
            + "and r.idInscripcion in (select i.idInscripcion from Inscripcion i "
            + "where i.idAprendiz = :idEstudiante)")
    long contarPorEvaluacionYEstudiante(@Param("idEvaluacion") int idEvaluacion,
                                        @Param("idEstudiante") int idEstudiante);

    @Query("select r from ResultadoEvaluacion r where r.idEvaluacion = :idEvaluacion "
            + "and r.idInscripcion = :idInscripcion order by r.idResultadoEvaluacion asc")
    List<ResultadoEvaluacion> buscarPorEvaluacionEInscripcion(@Param("idEvaluacion") int idEvaluacion,
                                                              @Param("idInscripcion") int idInscripcion);

    @Modifying
    @Transactional
    @Query("update ResultadoEvaluacion r set r.fechaRealizacionResultadoEvaluacion = :fecha, "
            + "r.notaResultadoEvaluacion = :nota, "
            + "r.respuestaTextoResultadoEvaluacion = :respuesta, "
            + "r.urlAudioResultadoEvaluacion = :url, "
            + "r.estadoResultadoEvaluacion = :estado, "
            + "r.idEvaluacion = :idEvaluacion, r.idInscripcion = :idInscripcion "
            + "where r.idResultadoEvaluacion = :id")
    int actualizarCampos(@Param("id") int id,
                         @Param("fecha") Date fecha,
                         @Param("nota") float nota,
                         @Param("respuesta") String respuesta,
                         @Param("url") String url,
                         @Param("estado") EstadoResultado estado,
                         @Param("idEvaluacion") int idEvaluacion,
                         @Param("idInscripcion") int idInscripcion);

    @Modifying
    @Transactional
    @Query("update ResultadoEvaluacion r set r.respuestaTextoResultadoEvaluacion = :respuesta "
            + "where r.idResultadoEvaluacion = :id")
    int actualizarRespuesta(@Param("id") int id, @Param("respuesta") String respuesta);

    @Modifying
    @Transactional
    @Query("update ResultadoEvaluacion r set r.notaResultadoEvaluacion = :nota "
            + "where r.idResultadoEvaluacion = :id")
    int actualizarNota(@Param("id") int id, @Param("nota") float nota);

    @Modifying
    @Transactional
    @Query(value = "UPDATE resultado_evaluacion SET nota_resultado_evaluacion = :nota, "
            + "estado_resultado_evaluacion = 'EN_REVISION' WHERE id_resultado_evaluacion = :id",
            nativeQuery = true)
    int ajustarNota(@Param("id") int id, @Param("nota") float nota);

    @Modifying
    @Transactional
    @Query(value = "UPDATE resultado_evaluacion r "
            + "JOIN inscripcion i ON i.id_inscripcion = r.id_inscripcion "
            + "JOIN curso_version cv ON cv.id_curso_version = i.id_curso_version "
            + "SET r.nota_resultado_evaluacion = :nota, "
            + "r.estado_resultado_evaluacion = IF(:nota >= cv.umbral_aprobacion_curso_version, "
            + "'APROBADO', 'REPROBADO') "
            + "WHERE r.id_resultado_evaluacion = :id "
            + "AND r.estado_resultado_evaluacion = 'EN_REVISION'", nativeQuery = true)
    int resolverRevisionOral(@Param("id") int id, @Param("nota") float nota);

    @Query(value = "SELECT COUNT(*) FROM resultado_evaluacion r "
            + "JOIN evaluacion e ON e.id_evaluacion = r.id_evaluacion "
            + "JOIN tema t ON t.id_tema = e.id_tema "
            + "JOIN modulo m ON m.id_modulo = t.id_modulo "
            + "JOIN curso_version cv ON cv.id_curso_version = m.id_curso_version "
            + "JOIN curso c ON c.id_curso = cv.id_curso "
            + "WHERE r.id_resultado_evaluacion = :idResultado AND c.id_docente = :idDocente",
            nativeQuery = true)
    long contarPertenenciaDocente(@Param("idResultado") int idResultado,
                                  @Param("idDocente") int idDocente);

    @Query(value = "SELECT r.id_resultado_evaluacion, r.id_evaluacion, r.id_inscripcion, "
            + "r.nota_resultado_evaluacion, r.estado_resultado_evaluacion, "
            + "r.fecha_realizacion_resultado_evaluacion, r.respuesta_texto_resultado_evaluacion, "
            + "u.nombre_usuario, u.email_usuario, cv.titulo_curso_version, t.titulo_tema, "
            + "e.instrucciones_evaluacion, cv.umbral_aprobacion_curso_version "
            + "FROM resultado_evaluacion r "
            + "JOIN evaluacion e ON e.id_evaluacion = r.id_evaluacion "
            + "JOIN evaluacion_oral eo ON eo.id_evaluacion_oral = e.id_evaluacion "
            + "JOIN tema t ON t.id_tema = e.id_tema "
            + "JOIN modulo m ON m.id_modulo = t.id_modulo "
            + "JOIN curso_version cv ON cv.id_curso_version = m.id_curso_version "
            + "JOIN curso c ON c.id_curso = cv.id_curso "
            + "JOIN inscripcion i ON i.id_inscripcion = r.id_inscripcion "
            + "JOIN usuario u ON u.id_usuario = i.id_aprendiz "
            + "WHERE r.estado_resultado_evaluacion = 'EN_REVISION' AND e.tipo = 'ORAL' "
            + "AND (:idDocente = 0 OR c.id_docente = :idDocente) "
            + "ORDER BY r.fecha_realizacion_resultado_evaluacion", nativeQuery = true)
    List<Object[]> listarOralesPendientes(@Param("idDocente") int idDocente);
}
