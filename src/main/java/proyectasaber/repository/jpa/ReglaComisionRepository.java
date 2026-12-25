package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import proyectasaber.domain.ReglaComisionEntidad;

import java.math.BigDecimal;
import java.util.List;

/** Repositorio Spring Data JPA de regla_comision. */
public interface ReglaComisionRepository extends JpaRepository<ReglaComisionEntidad, Integer> {

    @Query("select r from ReglaComisionEntidad r where r.idPlan = :idPlan and r.activo = true "
            + "and r.vigenteDesde <= CURRENT_TIMESTAMP "
            + "and (r.vigenteHasta is null or r.vigenteHasta >= CURRENT_TIMESTAMP) "
            + "order by r.vigenteDesde desc, r.idRegla desc")
    List<ReglaComisionEntidad> buscarVigentesPorPlan(@Param("idPlan") int idPlan);

    @Query("select r from ReglaComisionEntidad r where r.idPlan = :idPlan and r.origen = :origen "
            + "and r.activo = true and r.vigenteDesde <= CURRENT_TIMESTAMP "
            + "and (r.vigenteHasta is null or r.vigenteHasta >= CURRENT_TIMESTAMP) "
            + "order by r.vigenteDesde desc, r.idRegla desc")
    List<ReglaComisionEntidad> buscarVigentesPorPlanYOrigen(@Param("idPlan") int idPlan,
                                                            @Param("origen") String origen);

    @Modifying
    @Transactional
    @Query(value = "UPDATE regla_comision r JOIN plan_creador p ON p.id_plan_creador = r.id_plan_creador "
            + "SET r.porcentaje_comision = :porcentaje "
            + "WHERE r.id_regla_comision = :id AND r.activo_regla = 1 AND p.activo_plan_creador = 1",
            nativeQuery = true)
    int actualizarPorcentaje(@Param("id") int id, @Param("porcentaje") BigDecimal porcentaje);
}
