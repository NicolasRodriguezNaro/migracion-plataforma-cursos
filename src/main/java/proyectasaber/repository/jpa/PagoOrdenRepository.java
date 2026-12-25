package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import proyectasaber.domain.PagoOrdenEntidad;

/** Repositorio Spring Data JPA de pago_orden. */
public interface PagoOrdenRepository extends JpaRepository<PagoOrdenEntidad, Integer> {

    boolean existsByTransaccionWompi(String transaccionWompi);

    @Modifying
    @Transactional
    @Query(value = "UPDATE pago_orden SET estado_pago_orden = :estado, "
            + "transaccion_wompi_orden = :transaccion, metodo_pago_orden = :metodo, "
            + "fecha_pago_orden = NOW() WHERE id_orden = :idOrden AND estado_pago_orden = 'PENDIENTE'",
            nativeQuery = true)
    int marcarRechazadoSiPendiente(@Param("idOrden") int idOrden,
                                   @Param("estado") String estado,
                                   @Param("transaccion") String transaccion,
                                   @Param("metodo") String metodo);
}
