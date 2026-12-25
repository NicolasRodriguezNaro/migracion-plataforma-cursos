package proyectasaber.repository.jpa;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import proyectasaber.domain.MovimientoCreadorEntidad;

import java.math.BigDecimal;
import java.util.List;

/** Repositorio Spring Data JPA de movimiento_creador. */
public interface MovimientoCreadorRepository extends JpaRepository<MovimientoCreadorEntidad, Long> {

    List<MovimientoCreadorEntidad> findByIdUsuarioOrderByIdMovimientoDesc(int idUsuario, Pageable pageable);

    @Query(value = "SELECT COALESCE(SUM(m.monto_movimiento_creador), 0) FROM movimiento_creador m "
            + "WHERE m.id_usuario_creador = :idUsuario AND m.estado_movimiento_creador = :estado "
            + "AND m.id_liquidacion IS NULL", nativeQuery = true)
    BigDecimal saldoPorEstado(@Param("idUsuario") int idUsuario, @Param("estado") String estado);

    @Query(value = "SELECT COALESCE(SUM(m.monto_movimiento_creador), 0) FROM movimiento_creador m "
            + "WHERE m.id_usuario_creador = :idUsuario AND m.estado_movimiento_creador = :estado",
            nativeQuery = true)
    BigDecimal saldoTotalPorEstado(@Param("idUsuario") int idUsuario, @Param("estado") String estado);

    @Query(value = "SELECT COALESCE(SUM(m.monto_movimiento_creador), 0) FROM movimiento_creador m "
            + "WHERE m.id_usuario_creador = :idUsuario AND m.id_liquidacion IS NOT NULL "
            + "AND m.estado_movimiento_creador IN ('EN_LIQUIDACION','PAGADO')", nativeQuery = true)
    BigDecimal saldoEnLiquidacion(@Param("idUsuario") int idUsuario);

    @Query(value = "SELECT COALESCE(SUM(m.monto_movimiento_creador), 0) FROM movimiento_creador m "
            + "WHERE m.id_usuario_creador = :idUsuario "
            + "AND m.estado_movimiento_creador IN ('EN_LIQUIDACION','PAGADO')", nativeQuery = true)
    BigDecimal saldoLiquidado(@Param("idUsuario") int idUsuario);

    @Modifying
    @Transactional
    @Query(value = "UPDATE movimiento_creador SET estado_movimiento_creador = 'DISPONIBLE' "
            + "WHERE estado_movimiento_creador = 'PENDIENTE' "
            + "AND (fecha_disponible_movimiento IS NULL OR fecha_disponible_movimiento <= NOW())",
            nativeQuery = true)
    int liberarPendientes();
}
