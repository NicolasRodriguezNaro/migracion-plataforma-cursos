package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import proyectasaber.domain.SuscripcionCreadorEntidad;

import java.util.Date;
import java.util.List;

/** Repositorio Spring Data JPA de suscripcion_creador. */
public interface SuscripcionCreadorRepository extends JpaRepository<SuscripcionCreadorEntidad, Integer> {

    List<SuscripcionCreadorEntidad> findByIdUsuarioOrderByIdSuscripcionDesc(int idUsuario);

    @Query("select s from SuscripcionCreadorEntidad s where s.estado = 'ACTIVA' "
            + "and s.recordatorioEnviado = false and s.fechaFin > :ahora and s.fechaFin <= :limite")
    List<SuscripcionCreadorEntidad> buscarPorVencer(@Param("ahora") Date ahora,
                                                    @Param("limite") Date limite);

    @Modifying
    @Transactional
    @Query(value = "UPDATE suscripcion_creador SET estado_suscripcion_creador = 'VENCIDA' "
            + "WHERE estado_suscripcion_creador = 'ACTIVA' AND fecha_fin_suscripcion_creador <= NOW()",
            nativeQuery = true)
    int expirarVencidas();

    @Modifying
    @Transactional
    @Query("update SuscripcionCreadorEntidad s set s.recordatorioEnviado = true "
            + "where s.idSuscripcion = :id")
    int marcarRecordatorio(@Param("id") int id);

    @Modifying
    @Transactional
    @Query("update SuscripcionCreadorEntidad s set s.estado = 'CANCELADA' "
            + "where s.idUsuario = :idUsuario and s.estado = 'PENDIENTE'")
    int cancelarPendientesUsuario(@Param("idUsuario") int idUsuario);
}
