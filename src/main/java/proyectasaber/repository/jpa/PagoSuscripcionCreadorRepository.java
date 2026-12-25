package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import proyectasaber.domain.PagoSuscripcionCreadorEntidad;

import java.util.Optional;

/** Repositorio Spring Data JPA de pago_suscripcion_creador. */
public interface PagoSuscripcionCreadorRepository
        extends JpaRepository<PagoSuscripcionCreadorEntidad, Integer> {

    Optional<PagoSuscripcionCreadorEntidad> findFirstByReferencia(String referencia);

    @Query(value = "SELECT COUNT(*) FROM pago_suscripcion_creador "
            + "WHERE transaccion_wompi_creador = :transaccion", nativeQuery = true)
    long contarPorTransaccion(@Param("transaccion") String transaccion);

    @Modifying
    @Transactional
    @Query(value = "UPDATE pago_suscripcion_creador p JOIN suscripcion_creador s "
            + "ON s.id_suscripcion_creador = p.id_suscripcion_creador "
            + "SET p.estado_pago_creador = 'ANULADO' "
            + "WHERE s.id_usuario_creador = :idUsuario AND s.estado_suscripcion_creador = 'PENDIENTE' "
            + "AND p.estado_pago_creador = 'PENDIENTE'", nativeQuery = true)
    int anularPendientesDeSuscripcionesPendientes(@Param("idUsuario") int idUsuario);
}
