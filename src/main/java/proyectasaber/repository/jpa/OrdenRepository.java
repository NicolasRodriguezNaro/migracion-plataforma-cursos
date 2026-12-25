package proyectasaber.repository.jpa;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import proyectasaber.domain.OrdenEntidad;

import java.util.Date;
import java.util.List;
import java.util.Optional;

/** Repositorio Spring Data JPA de orden. */
public interface OrdenRepository extends JpaRepository<OrdenEntidad, Integer> {

    Optional<OrdenEntidad> findFirstByReferencia(String referencia);

    List<OrdenEntidad> findByIdCompradorOrderByIdOrdenDesc(int idComprador, Pageable pageable);

    @Modifying
    @Transactional
    @Query("update OrdenEntidad o set o.estado = 'PAGADA', o.fechaPago = :fecha "
            + "where o.idOrden = :id and o.estado <> 'PAGADA'")
    int marcarPagada(@Param("id") int id, @Param("fecha") Date fecha);

    @Modifying
    @Transactional
    @Query("update OrdenEntidad o set o.estado = :estado "
            + "where o.idOrden = :id and o.estado = 'PENDIENTE'")
    int marcarEstadoSiPendiente(@Param("id") int id, @Param("estado") String estado);
}
