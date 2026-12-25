package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import proyectasaber.domain.ServicioEvaluacionIARegistro;

import java.util.List;

/**
 * Repositorio Spring Data JPA del catalogo servicio_evaluacion_ia.
 */
public interface ServicioEvaluacionIARepository extends JpaRepository<ServicioEvaluacionIARegistro, Integer> {

    @Query("select s.idServicioEvaluacionIA from ServicioEvaluacionIARegistro s")
    List<Integer> listarIds();
}
