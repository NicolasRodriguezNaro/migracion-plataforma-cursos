package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import proyectasaber.domain.PlanSuscripcion;
import proyectasaber.domain.enums.Rol;
import proyectasaber.domain.enums.TipoPlan;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio Spring Data JPA de plan_suscripcion.
 */
public interface PlanSuscripcionRepository extends JpaRepository<PlanSuscripcion, Integer> {

    List<PlanSuscripcion> findByActivoPlanSuscripcionTrue();

    Optional<PlanSuscripcion> findFirstByRolAplicablePlanSuscripcionAndTipoPlanPlanSuscripcion(
            Rol rol, TipoPlan tipo);

    List<PlanSuscripcion> findByRolAplicablePlanSuscripcion(Rol rol);

    List<PlanSuscripcion> findByRolAplicablePlanSuscripcionAndActivoPlanSuscripcionTrue(Rol rol);

    long countByRolAplicablePlanSuscripcionAndActivoPlanSuscripcionTrue(Rol rol);

    /** Actualizacion atomica de todos los campos, incluido el TEXT de beneficios. */
    @Modifying
    @Transactional
    @Query("update PlanSuscripcion p set p.nombrePlanSuscripcion = :nombre, "
            + "p.rolAplicablePlanSuscripcion = :rol, p.tipoPlanPlanSuscripcion = :tipo, "
            + "p.precioMensualPlanSuscripcion = :precio, "
            + "p.beneficiosPlanSuscripcionDb = :beneficios, "
            + "p.activoPlanSuscripcion = :activo where p.idPlanSuscripcion = :id")
    int actualizarCampos(@Param("id") int id,
                         @Param("nombre") String nombre,
                         @Param("rol") Rol rol,
                         @Param("tipo") TipoPlan tipo,
                         @Param("precio") java.math.BigDecimal precio,
                         @Param("beneficios") String beneficios,
                         @Param("activo") boolean activo);
}
