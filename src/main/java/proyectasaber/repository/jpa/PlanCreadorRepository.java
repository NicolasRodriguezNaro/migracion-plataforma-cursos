package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import proyectasaber.domain.PlanCreadorEntidad;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/** Repositorio Spring Data JPA de plan_creador. */
public interface PlanCreadorRepository extends JpaRepository<PlanCreadorEntidad, Integer> {

    List<PlanCreadorEntidad> findAllByOrderByOrdenAscIdPlanAsc();

    List<PlanCreadorEntidad> findByActivoTrueOrderByOrdenAscIdPlanAsc();

    Optional<PlanCreadorEntidad> findFirstByCodigo(String codigo);

    @Query(value = "SELECT p.id_plan_creador FROM suscripcion_creador s "
            + "JOIN plan_creador p ON p.id_plan_creador = s.id_plan_creador "
            + "WHERE s.id_usuario_creador = :idUsuario AND s.estado_suscripcion_creador = 'ACTIVA' "
            + "AND s.fecha_inicio_suscripcion_creador <= NOW() "
            + "AND s.fecha_fin_suscripcion_creador > NOW() AND p.activo_plan_creador = 1 "
            + "ORDER BY s.fecha_fin_suscripcion_creador DESC LIMIT 1", nativeQuery = true)
    Integer buscarIdPlanActivoDocente(@Param("idUsuario") int idUsuario);

    @Modifying
    @Transactional
    @Query("update PlanCreadorEntidad p set p.precioMensual = :mensual, p.precioAnual = :anual "
            + "where p.idPlan = :id and p.activo = true")
    int actualizarPrecios(@Param("id") int id,
                          @Param("mensual") BigDecimal mensual,
                          @Param("anual") BigDecimal anual);
}
