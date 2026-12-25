package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import proyectasaber.domain.UsuarioRegistro;

import java.util.Date;
import java.util.List;
import java.util.Optional;

/** Repositorio Spring Data JPA de la tabla usuario. */
public interface UsuarioRegistroRepository extends JpaRepository<UsuarioRegistro, Integer> {

    Optional<UsuarioRegistro> findByEmailUsuario(String emailUsuario);

    @Query(value = "SELECT DISTINCT u.id_usuario FROM usuario u "
            + "WHERE u.rol_usuario = 'DOCENTE' OR EXISTS (SELECT 1 FROM usuario_rol ur "
            + "JOIN rol r ON r.id_rol = ur.id_rol WHERE ur.id_usuario = u.id_usuario "
            + "AND ur.activo_usuario_rol = 1 AND r.activo_rol = 1 AND r.codigo_rol = 'DOCENTE') "
            + "ORDER BY u.id_usuario", nativeQuery = true)
    List<Integer> listarIdsCreadores();

    Optional<UsuarioRegistro> findFirstByTokenVerificacionUsuario(String tokenHash);

    @Modifying
    @Transactional
    @Query("update UsuarioRegistro u set u.nombreUsuario = :nombre, u.emailUsuario = :email, "
            + "u.contrasenaHashUsuario = :hash, u.activoUsuario = :activo "
            + "where u.idUsuario = :id")
    int actualizarCampos(@Param("id") int id,
                         @Param("nombre") String nombre,
                         @Param("email") String email,
                         @Param("hash") String hash,
                         @Param("activo") boolean activo);

    @Modifying
    @Transactional
    @Query("update UsuarioRegistro u set u.contrasenaHashUsuario = :hash where u.emailUsuario = :email")
    int actualizarHashPorEmail(@Param("email") String email, @Param("hash") String hash);

    @Modifying
    @Transactional
    @Query("update UsuarioRegistro u set u.activoUsuario = :activo where u.idUsuario = :id")
    int cambiarActivo(@Param("id") int id, @Param("activo") boolean activo);

    @Modifying
    @Transactional
    @Query("update UsuarioRegistro u set u.correoVerificadoUsuario = true, "
            + "u.tokenVerificacionUsuario = null, u.fechaExpiracionVerificacionUsuario = null "
            + "where u.idUsuario = :id")
    int marcarCorreoVerificado(@Param("id") int id);

    @Modifying
    @Transactional
    @Query("update UsuarioRegistro u set u.tokenVerificacionUsuario = :token, "
            + "u.fechaExpiracionVerificacionUsuario = :expiracion, u.correoVerificadoUsuario = false "
            + "where u.idUsuario = :id")
    int guardarTokenVerificacion(@Param("id") int id,
                                 @Param("token") String token,
                                 @Param("expiracion") Date expiracion);

    @Modifying
    @Transactional
    @Query("update UsuarioRegistro u set u.tokenRecuperacionUsuario = :token, "
            + "u.fechaExpiracionRecuperacionUsuario = :expiracion, "
            + "u.ticketRecuperacionUsuario = null, u.fechaExpiracionTicketUsuario = null "
            + "where u.idUsuario = :id")
    int guardarCodigoRecuperacion(@Param("id") int id,
                                  @Param("token") String token,
                                  @Param("expiracion") Date expiracion);

    @Modifying
    @Transactional
    @Query("update UsuarioRegistro u set u.ticketRecuperacionUsuario = :token, "
            + "u.fechaExpiracionTicketUsuario = :expiracion, "
            + "u.tokenRecuperacionUsuario = null, u.fechaExpiracionRecuperacionUsuario = null "
            + "where u.idUsuario = :id")
    int guardarTicketRecuperacion(@Param("id") int id,
                                  @Param("token") String token,
                                  @Param("expiracion") Date expiracion);
}
