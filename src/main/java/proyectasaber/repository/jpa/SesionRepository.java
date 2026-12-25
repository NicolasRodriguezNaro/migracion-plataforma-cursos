package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import proyectasaber.domain.Sesion;

import java.util.Date;
import java.util.Optional;

/**
 * Repositorio Spring Data JPA de sesion. El token siempre se maneja hasheado
 * (el servicio aplica TokenUtil.hashToken antes de llamar al repositorio).
 */
public interface SesionRepository extends JpaRepository<Sesion, Integer> {

    Optional<Sesion> findByTokenSesion(String tokenSesion);

    @Query(value = "SELECT COUNT(*) FROM sesion WHERE token_sesion = :token "
            + "AND fecha_expiracion_sesion > NOW()", nativeQuery = true)
    long contarVigentesPorToken(@Param("token") String tokenSesion);

    @Modifying
    @Transactional
    @Query(value = "DELETE FROM sesion WHERE fecha_expiracion_sesion < NOW()", nativeQuery = true)
    int eliminarExpiradas();

    @Modifying
    @Transactional
    @Query("update Sesion s set s.tokenSesion = :token, s.fechaInicioSesion = :inicio, "
            + "s.fechaExpiracionSesion = :expiracion, s.idUsuario = :idUsuario "
            + "where s.idSesion = :id")
    int actualizarCampos(@Param("id") int id,
                         @Param("token") String tokenSesion,
                         @Param("inicio") Date fechaInicio,
                         @Param("expiracion") Date fechaExpiracion,
                         @Param("idUsuario") int idUsuario);

    @Modifying
    @Transactional
    @Query("delete from Sesion s where s.idUsuario = :idUsuario and s.idSesion <> :idSesionActual")
    int eliminarPorUsuarioExcepto(@Param("idUsuario") int idUsuario,
                                   @Param("idSesionActual") int idSesionActual);

    @Modifying
    @Transactional
    @Query("delete from Sesion s where s.idUsuario = :idUsuario")
    int eliminarPorUsuario(@Param("idUsuario") int idUsuario);
}
