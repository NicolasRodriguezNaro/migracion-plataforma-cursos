package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import proyectasaber.domain.ReporteDesempeno;

import java.util.List;

/**
 * Repositorio Spring Data JPA de reporte_desempeno.
 */
public interface ReporteDesempenoRepository extends JpaRepository<ReporteDesempeno, Integer> {

    List<ReporteDesempeno> findByIdCursoVersion(int idCursoVersion);
}
