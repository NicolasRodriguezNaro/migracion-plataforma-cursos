package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import proyectasaber.domain.Pago;
import proyectasaber.domain.enums.EstadoPago;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Optional;

/** Repositorio Spring Data JPA de pago. */
public interface PagoRepository extends JpaRepository<Pago, Integer> {

    List<Pago> findByIdSuscripcion(int idSuscripcion);

    Optional<Pago> findFirstByReferenciaWompiPago(String referenciaWompiPago);

    @Modifying
    @Transactional
    @Query("update Pago p set p.montoPago = :monto, p.fechaPago = :fecha, "
            + "p.metodoPago = :metodo, p.estadoPago = :estado, "
            + "p.referenciaWompiPago = :referencia, p.idSuscripcion = :idSuscripcion "
            + "where p.idPago = :id")
    int actualizarCampos(@Param("id") int id,
                         @Param("monto") BigDecimal monto,
                         @Param("fecha") Date fecha,
                         @Param("metodo") String metodo,
                         @Param("estado") EstadoPago estado,
                         @Param("referencia") String referencia,
                         @Param("idSuscripcion") int idSuscripcion);

    @Modifying
    @Transactional
    @Query("update Pago p set p.estadoPago = :estado where p.idPago = :id")
    int cambiarEstado(@Param("id") int id, @Param("estado") EstadoPago estado);
}
