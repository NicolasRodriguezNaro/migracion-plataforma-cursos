package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import proyectasaber.domain.AuditoriaEventoEntidad;

/** Repositorio Spring Data JPA de auditoria_evento. */
public interface AuditoriaEventoRepository extends JpaRepository<AuditoriaEventoEntidad, Long> {
}
