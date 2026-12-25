package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import proyectasaber.domain.RolSistema;

import java.util.List;

/** Repositorio Spring Data JPA del catalogo RBAC y sus asignaciones. */
public interface RolSistemaRepository extends JpaRepository<RolSistema, Integer> {

    @Query("select r from RolSistema r order by r.idRol asc")
    List<RolSistema> listarRolesOrdenados();

    @Query(value = "SELECT id_rol FROM rol WHERE codigo_rol = :codigo LIMIT 1", nativeQuery = true)
    Integer buscarIdPorCodigo(@Param("codigo") String codigo);

    @Query(value = "SELECT r.codigo_rol FROM usuario_rol ur "
            + "JOIN rol r ON r.id_rol = ur.id_rol "
            + "WHERE ur.id_usuario = :idUsuario AND ur.activo_usuario_rol = 1 AND r.activo_rol = 1",
            nativeQuery = true)
    List<String> listarRolesActivos(@Param("idUsuario") int idUsuario);

    @Query(value = "SELECT COUNT(*) FROM usuario_rol WHERE id_usuario = :idUsuario", nativeQuery = true)
    long contarAsignacionesUsuario(@Param("idUsuario") int idUsuario);

    @Query(value = "SELECT rol_usuario FROM usuario WHERE id_usuario = :idUsuario", nativeQuery = true)
    List<String> buscarRolLegacy(@Param("idUsuario") int idUsuario);

    @Query(value = "SELECT DISTINCT p.codigo_permiso FROM usuario_rol ur "
            + "JOIN rol_permiso rp ON rp.id_rol = ur.id_rol "
            + "JOIN permiso p ON p.id_permiso = rp.id_permiso "
            + "JOIN rol r ON r.id_rol = ur.id_rol "
            + "WHERE ur.id_usuario = :idUsuario AND ur.activo_usuario_rol = 1 AND r.activo_rol = 1",
            nativeQuery = true)
    List<String> listarPermisosActivos(@Param("idUsuario") int idUsuario);

    @Query(value = "SELECT COUNT(*) FROM usuario_rol ur "
            + "JOIN rol r ON r.id_rol = ur.id_rol "
            + "WHERE ur.id_usuario = :idUsuario AND ur.activo_usuario_rol = 1 "
            + "AND r.codigo_rol = 'COLABORADOR_ACADEMICO' AND r.activo_rol = 1 "
            + "AND ur.ambito_usuario_rol = 'CURSO' AND ur.id_ambito_usuario_rol = :idCurso",
            nativeQuery = true)
    long contarColaboradorDeCurso(@Param("idUsuario") int idUsuario,
                                  @Param("idCurso") int idCurso);

    @Query(value = "SELECT COUNT(*) FROM usuario_rol ur "
            + "JOIN rol r ON r.id_rol = ur.id_rol "
            + "WHERE r.codigo_rol = 'ADMINISTRADOR' AND ur.activo_usuario_rol = 1",
            nativeQuery = true)
    long contarAdministradoresActivos();

    @Query(value = "SELECT DISTINCT ur.id_ambito_usuario_rol FROM usuario_rol ur "
            + "JOIN rol r ON r.id_rol = ur.id_rol "
            + "WHERE ur.id_usuario = :idUsuario AND ur.activo_usuario_rol = 1 AND r.activo_rol = 1 "
            + "AND r.codigo_rol = 'COLABORADOR_ACADEMICO' AND ur.ambito_usuario_rol = 'CURSO' "
            + "AND ur.id_ambito_usuario_rol > 0 ORDER BY ur.id_ambito_usuario_rol",
            nativeQuery = true)
    List<Integer> listarCursosAsignados(@Param("idUsuario") int idUsuario);

    @Query(value = "SELECT id_usuario, nombre_usuario, email_usuario, rol_usuario, "
            + "activo_usuario, correo_verificado_usuario FROM usuario ORDER BY id_usuario",
            nativeQuery = true)
    List<Object[]> listarUsuariosBase();

    @Query(value = "SELECT ur.id_usuario_rol, r.codigo_rol, r.nombre_rol, "
            + "ur.ambito_usuario_rol, ur.id_ambito_usuario_rol, ur.activo_usuario_rol "
            + "FROM usuario_rol ur JOIN rol r ON r.id_rol = ur.id_rol "
            + "WHERE ur.id_usuario = :idUsuario AND ur.activo_usuario_rol = 1 ORDER BY r.id_rol",
            nativeQuery = true)
    List<Object[]> listarRolesAsignadosUsuario(@Param("idUsuario") int idUsuario);

    @Modifying
    @Transactional
    @Query(value = "INSERT INTO usuario_rol (id_usuario, id_rol, ambito_usuario_rol, "
            + "id_ambito_usuario_rol, activo_usuario_rol, asignado_por_usuario_rol, "
            + "fecha_revocacion_usuario_rol) VALUES (:idUsuario, :idRol, :ambito, :idAmbito, 1, :asignadoPor, NULL) "
            + "ON DUPLICATE KEY UPDATE activo_usuario_rol = 1, "
            + "fecha_revocacion_usuario_rol = NULL, asignado_por_usuario_rol = :asignadoPor",
            nativeQuery = true)
    int asignarRolConAsignador(@Param("idUsuario") int idUsuario,
                               @Param("idRol") int idRol,
                               @Param("ambito") String ambito,
                               @Param("idAmbito") int idAmbito,
                               @Param("asignadoPor") int asignadoPor);

    @Modifying
    @Transactional
    @Query(value = "INSERT INTO usuario_rol (id_usuario, id_rol, ambito_usuario_rol, "
            + "id_ambito_usuario_rol, activo_usuario_rol, asignado_por_usuario_rol, "
            + "fecha_revocacion_usuario_rol) VALUES (:idUsuario, :idRol, :ambito, :idAmbito, 1, NULL, NULL) "
            + "ON DUPLICATE KEY UPDATE activo_usuario_rol = 1, "
            + "fecha_revocacion_usuario_rol = NULL, asignado_por_usuario_rol = NULL",
            nativeQuery = true)
    int asignarRolSinAsignador(@Param("idUsuario") int idUsuario,
                               @Param("idRol") int idRol,
                               @Param("ambito") String ambito,
                               @Param("idAmbito") int idAmbito);

    @Modifying
    @Transactional
    @Query(value = "UPDATE usuario_rol SET activo_usuario_rol = 0, "
            + "fecha_revocacion_usuario_rol = NOW() WHERE id_usuario_rol = :idUsuarioRol "
            + "AND activo_usuario_rol = 1", nativeQuery = true)
    int revocarRol(@Param("idUsuarioRol") int idUsuarioRol);
}
