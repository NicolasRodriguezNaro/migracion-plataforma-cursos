package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import proyectasaber.domain.ConfiguracionEvaluacionIA;

import java.util.List;

/**
 * Repositorio Spring Data JPA de configuracion_evaluacion_ia.
 */
public interface ConfiguracionEvaluacionIARepository extends JpaRepository<ConfiguracionEvaluacionIA, Integer> {

    @Query("select c from ConfiguracionEvaluacionIA c where c.idEvaluacionOralDb = :idEvaluacionOral")
    List<ConfiguracionEvaluacionIA> listarPorEvaluacionOral(@Param("idEvaluacionOral") Integer idEvaluacionOral);

    @Query("select c from ConfiguracionEvaluacionIA c where c.idEvaluacionOralDb = :idEvaluacionOral "
            + "order by c.idConfiguracionEvaluacionIA desc")
    List<ConfiguracionEvaluacionIA> listarPorEvaluacionOralDesc(@Param("idEvaluacionOral") Integer idEvaluacionOral);
}
