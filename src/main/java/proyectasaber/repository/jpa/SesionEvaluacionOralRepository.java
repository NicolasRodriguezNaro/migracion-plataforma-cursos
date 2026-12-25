package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import proyectasaber.domain.SesionEvaluacionOral;
import proyectasaber.domain.enums.EstadoSesionOral;

import java.util.Date;
import java.util.List;

/** Repositorio Spring Data JPA de sesion_evaluacion_oral. */
public interface SesionEvaluacionOralRepository extends JpaRepository<SesionEvaluacionOral, Integer> {

    List<SesionEvaluacionOral> findByIdInscripcion(int idInscripcion);

    @Query("select s from SesionEvaluacionOral s where s.idInscripcion = :idInscripcion "
            + "and s.idEvaluacionOral = :idEvaluacionOral "
            + "and s.estadoSesionEvaluacionOral in (proyectasaber.domain.enums.EstadoSesionOral.INICIADA, "
            + "proyectasaber.domain.enums.EstadoSesionOral.EN_CURSO) "
            + "order by s.fechaInicioSesionEvaluacionOral desc, s.idSesionEvaluacionOral desc")
    List<SesionEvaluacionOral> buscarActivas(@Param("idInscripcion") int idInscripcion,
                                             @Param("idEvaluacionOral") int idEvaluacionOral);

    @Modifying
    @Transactional
    @Query("update SesionEvaluacionOral s set s.fechaInicioSesionEvaluacionOral = :fechaInicio, "
            + "s.fechaFinSesionEvaluacionOral = :fechaFin, "
            + "s.estadoSesionEvaluacionOral = :estado, "
            + "s.proveedorIASesionEvaluacionOral = :proveedor, "
            + "s.modeloIASesionEvaluacionOral = :modelo, "
            + "s.notaIASesionEvaluacionOral = :nota, "
            + "s.justificacionNotaSesionEvaluacionOral = :justificacion, "
            + "s.porcentajeAprobacionAplicadoSesionEvaluacionOral = :porcentaje "
            + "where s.idSesionEvaluacionOral = :id")
    int actualizarCampos(@Param("id") int id,
                         @Param("fechaInicio") Date fechaInicio,
                         @Param("fechaFin") Date fechaFin,
                         @Param("estado") EstadoSesionOral estado,
                         @Param("proveedor") String proveedor,
                         @Param("modelo") String modelo,
                         @Param("nota") float nota,
                         @Param("justificacion") String justificacion,
                         @Param("porcentaje") float porcentaje);

    @Modifying
    @Transactional
    @Query(value = "UPDATE sesion_evaluacion_oral SET estado_sesion_evaluacion_oral = 'FINALIZADA', "
            + "fecha_fin_sesion_evaluacion_oral = NOW(), nota_ia_sesion_evaluacion_oral = :nota, "
            + "justificacion_nota_sesion_evaluacion_oral = :justificacion "
            + "WHERE id_sesion_evaluacion_oral = :id", nativeQuery = true)
    int finalizar(@Param("id") int id, @Param("nota") float nota,
                  @Param("justificacion") String justificacion);

    @Modifying
    @Transactional
    @Query(value = "UPDATE sesion_evaluacion_oral SET estado_sesion_evaluacion_oral = 'ERROR', "
            + "justificacion_nota_sesion_evaluacion_oral = :motivo "
            + "WHERE id_sesion_evaluacion_oral = :id", nativeQuery = true)
    int marcarError(@Param("id") int id, @Param("motivo") String motivo);
}
