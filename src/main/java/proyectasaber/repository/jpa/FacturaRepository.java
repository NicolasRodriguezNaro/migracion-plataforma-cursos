package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import proyectasaber.domain.Factura;

import java.math.BigDecimal;
import java.util.Date;
import java.util.Optional;

/** Repositorio Spring Data JPA de factura. */
public interface FacturaRepository extends JpaRepository<Factura, Integer> {

    Optional<Factura> findFirstByIdPago(int idPago);

    @Modifying
    @Transactional
    @Query("update Factura f set f.numeroFactura = :numero, "
            + "f.referenciaWompiFactura = :referencia, "
            + "f.urlFacturaExternaFactura = :url, f.fechaEmisionFactura = :fecha, "
            + "f.montoTotalFactura = :monto, f.estadoFactura = :estado "
            + "where f.idFactura = :id")
    int actualizarCampos(@Param("id") int id,
                         @Param("numero") String numero,
                         @Param("referencia") String referencia,
                         @Param("url") String url,
                         @Param("fecha") Date fecha,
                         @Param("monto") BigDecimal monto,
                         @Param("estado") String estado);

    @Modifying
    @Transactional
    @Query(value = "UPDATE factura SET estado_factura = 'ANULADA' WHERE id_factura = :id",
            nativeQuery = true)
    int anular(@Param("id") int id);
}
