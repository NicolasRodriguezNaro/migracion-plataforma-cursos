package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import proyectasaber.domain.LiquidacionEntidad;

import java.util.List;

/** Repositorio Spring Data JPA de liquidacion. */
public interface LiquidacionRepository extends JpaRepository<LiquidacionEntidad, Integer> {

    List<LiquidacionEntidad> findAllByOrderByFechaCorteDescIdLiquidacionDesc();

    List<LiquidacionEntidad> findByIdUsuarioOrderByFechaCorteDescIdLiquidacionDesc(int idUsuario);
}
