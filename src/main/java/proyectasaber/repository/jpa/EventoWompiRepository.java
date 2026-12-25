package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import proyectasaber.domain.EventoWompiEntidad;

import java.util.Optional;

/** Repositorio Spring Data JPA de evento_wompi. */
public interface EventoWompiRepository extends JpaRepository<EventoWompiEntidad, Long> {

    Optional<EventoWompiEntidad> findFirstByClave(String clave);

    @Modifying
    @Transactional
    @Query("update EventoWompiEntidad e set e.procesado = :ok, e.error = :error, "
            + "e.fechaProcesado = CURRENT_TIMESTAMP where e.idEvento = :id")
    int marcarProcesado(@Param("id") long id, @Param("ok") boolean ok, @Param("error") String error);
}
