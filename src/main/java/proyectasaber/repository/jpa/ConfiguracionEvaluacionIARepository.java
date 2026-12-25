package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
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

    /** Actualizacion atomica de todos los campos, incluido el id_evaluacion_oral nullable. */
    @Modifying
    @Transactional
    @Query("update ConfiguracionEvaluacionIA c set "
            + "c.promptComportamientoConfiguracionEvaluacionIA = :prompt, "
            + "c.instruccionesVozConfiguracionEvaluacionIA = :voz, "
            + "c.criterioCalificacionConfiguracionEvaluacionIA = :criterio, "
            + "c.porcentajeMinimoAprobacionConfiguracionEvaluacionIA = :porcentaje, "
            + "c.duracionMaximaSegundosConfiguracionEvaluacionIA = :duracion, "
            + "c.idEvaluacionOralDb = :idEvaluacionOral where c.idConfiguracionEvaluacionIA = :id")
    int actualizarCampos(@Param("id") int id,
                         @Param("prompt") String prompt,
                         @Param("voz") String voz,
                         @Param("criterio") String criterio,
                         @Param("porcentaje") float porcentaje,
                         @Param("duracion") int duracion,
                         @Param("idEvaluacionOral") Integer idEvaluacionOral);

    @Modifying
    @Transactional
    @Query("update ConfiguracionEvaluacionIA c set c.idEvaluacionOralDb = :idEvaluacionOral "
            + "where c.idConfiguracionEvaluacionIA = :id")
    int asignarEvaluacionOral(@Param("id") int id,
                              @Param("idEvaluacionOral") Integer idEvaluacionOral);
}
