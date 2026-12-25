package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import proyectasaber.domain.ConfiguracionSistema;

import java.util.Optional;

/**
 * Repositorio Spring Data JPA de configuracion_sistema.
 */
public interface ConfiguracionSistemaRepository extends JpaRepository<ConfiguracionSistema, Integer> {

    Optional<ConfiguracionSistema> findFirstByOrderByIdConfiguracionSistemaAsc();
}
