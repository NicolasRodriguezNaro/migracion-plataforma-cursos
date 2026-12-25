package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import proyectasaber.domain.Suscripcion;
import proyectasaber.domain.enums.EstadoSuscripcion;

import java.util.Date;
import java.util.List;

/** Repositorio Spring Data JPA de suscripcion. */
public interface SuscripcionRepository extends JpaRepository<Suscripcion, Integer> {

    List<Suscripcion> findByIdUsuarioConSuscripcion(int idUsuarioConSuscripcion);

    List<Suscripcion> findAllByOrderByIdSuscripcionDesc();

    @Query("select s from Suscripcion s where s.idUsuarioConSuscripcion = :idUsuario "
            + "and s.idPlanSuscripcion = :idPlan "
            + "and s.estadoSuscripcion = proyectasaber.domain.enums.EstadoSuscripcion.ACTIVA "
            + "and (s.fechaFinSuscripcion is null or s.fechaFinSuscripcion >= CURRENT_DATE) "
            + "order by s.idSuscripcion desc")
    List<Suscripcion> buscarActivas(@Param("idUsuario") int idUsuarioConSuscripcion,
                                    @Param("idPlan") int idPlanSuscripcion);

    @Modifying
    @Transactional
    @Query("update Suscripcion s set s.estadoSuscripcion = proyectasaber.domain.enums.EstadoSuscripcion.VENCIDA "
            + "where s.idUsuarioConSuscripcion = :idUsuario and s.idPlanSuscripcion = :idPlan "
            + "and s.estadoSuscripcion = proyectasaber.domain.enums.EstadoSuscripcion.ACTIVA "
            + "and s.fechaFinSuscripcion is not null and s.fechaFinSuscripcion < CURRENT_DATE")
    int vencerExpiradas(@Param("idUsuario") int idUsuarioConSuscripcion,
                        @Param("idPlan") int idPlanSuscripcion);

    long countByIdPlanSuscripcion(int idPlanSuscripcion);

    @Modifying
    @Transactional
    @Query("update Suscripcion s set s.fechaInicioSuscripcion = :fechaInicio, "
            + "s.fechaFinSuscripcion = :fechaFin, s.estadoSuscripcion = :estado, "
            + "s.idUsuarioConSuscripcion = :idUsuario, s.idPlanSuscripcion = :idPlan "
            + "where s.idSuscripcion = :id")
    int actualizarCampos(@Param("id") int id,
                         @Param("fechaInicio") Date fechaInicio,
                         @Param("fechaFin") Date fechaFin,
                         @Param("estado") EstadoSuscripcion estado,
                         @Param("idUsuario") int idUsuario,
                         @Param("idPlan") int idPlan);

    @Modifying
    @Transactional
    @Query(value = "UPDATE suscripcion SET estado_suscripcion = 'ACTIVA', "
            + "fecha_fin_suscripcion = DATE_ADD(CURDATE(), INTERVAL 30 DAY) "
            + "WHERE id_suscripcion = :id", nativeQuery = true)
    int renovar(@Param("id") int id);

    @Modifying
    @Transactional
    @Query(value = "UPDATE suscripcion SET estado_suscripcion = 'CANCELADA' "
            + "WHERE id_suscripcion = :id", nativeQuery = true)
    int cancelar(@Param("id") int id);

    @Query(value = "SELECT p.tipo_plan_plan_suscripcion FROM suscripcion s "
            + "INNER JOIN plan_suscripcion p ON s.id_plan_suscripcion = p.id_plan_suscripcion "
            + "WHERE s.id_suscripcion = :id", nativeQuery = true)
    List<String> buscarTipoPlan(@Param("id") int idSuscripcion);
}
