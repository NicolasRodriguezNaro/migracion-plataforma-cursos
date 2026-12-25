package proyectasaber.repository.jpa;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import proyectasaber.domain.TicketOral;

import java.util.Optional;

/**
 * Repositorio Spring Data JPA de ticket_oral.
 */
public interface TicketOralRepository extends JpaRepository<TicketOral, Integer> {

    /** SELECT ... FOR UPDATE para consumir el ticket de forma atomica. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from TicketOral t where t.hashTicket = :hash")
    Optional<TicketOral> buscarPorHashParaActualizar(@Param("hash") String hash);

    /** Misma limpieza que hacia TicketOralDAO.limpiarExpirados. */
    @Modifying
    @Transactional
    @Query(value = "DELETE FROM ticket_oral "
            + "WHERE fecha_expiracion_ticket < DATE_SUB(NOW(), INTERVAL 1 DAY) "
            + "OR (usado_ticket = 1 AND fecha_uso_ticket < DATE_SUB(NOW(), INTERVAL 1 DAY))",
            nativeQuery = true)
    int limpiarExpirados();
}
