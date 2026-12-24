package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

/**
 * RBAC: catalogo de roles/permisos y asignaciones por usuario y ambito.
 * La tabla usuario_rol es la fuente de verdad; el enum legado rol_usuario se
 * conserva como rol base para compatibilidad con pantallas existentes.
 */
public class RolDAO {

    private static final Logger LOG = Logger.getLogger(RolDAO.class.getName());

    public static class RolInfo {
        public int idRol;
        public String codigo;
        public String nombre;
        public String descripcion;
        public boolean activo;
    }

    public static class RolAsignado {
        public int idUsuarioRol;
        public String codigo;
        public String nombre;
        public String ambito;
        public int idAmbito;
        public boolean activo;
    }

    public static class UsuarioRoles {
        public int idUsuario;
        public String nombre;
        public String email;
        public String rolPrincipal;
        public boolean activo;
        public boolean correoVerificado;
        public List<RolAsignado> roles = new ArrayList<>();
    }

    public Set<String> rolesDeUsuario(int idUsuario) {
        Set<String> roles = new LinkedHashSet<>();
        String sql = "SELECT r.codigo_rol FROM usuario_rol ur "
                + "JOIN rol r ON r.id_rol = ur.id_rol "
                + "WHERE ur.id_usuario = ? AND ur.activo_usuario_rol = 1 AND r.activo_rol = 1";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) roles.add(rs.getString(1));
            }
            if (!roles.isEmpty()) return roles;
        } catch (SQLException e) {
            LogUtil.error(LOG, "RolDAO.rolesDeUsuario", e);
        }
        // Compatibilidad solo si el usuario aun no tiene NINGUNA fila RBAC
        // (migracion pendiente). Si ya tiene filas pero todas fueron revocadas,
        // no se resucita el rol base.
        boolean tieneFilas;
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT 1 FROM usuario_rol WHERE id_usuario = ? LIMIT 1")) {
            ps.setInt(1, idUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                tieneFilas = rs.next();
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "RolDAO.rolesDeUsuarioFilas", e);
            return roles;
        }
        if (tieneFilas) return roles;
        // Fallback de migracion: usar el rol base del usuario.
        String sqlLegacy = "SELECT rol_usuario FROM usuario WHERE id_usuario = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sqlLegacy)) {
            ps.setInt(1, idUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String r = rs.getString(1);
                    if (r != null && !r.isEmpty()) roles.add(r);
                }
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "RolDAO.rolesDeUsuarioLegacy", e);
        }
        return roles;
    }

    public Set<String> permisosDeUsuario(int idUsuario) {
        Set<String> permisos = new LinkedHashSet<>();
        String sql = "SELECT DISTINCT p.codigo_permiso FROM usuario_rol ur "
                + "JOIN rol_permiso rp ON rp.id_rol = ur.id_rol "
                + "JOIN permiso p ON p.id_permiso = rp.id_permiso "
                + "JOIN rol r ON r.id_rol = ur.id_rol "
                + "WHERE ur.id_usuario = ? AND ur.activo_usuario_rol = 1 AND r.activo_rol = 1";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) permisos.add(rs.getString(1));
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "RolDAO.permisosDeUsuario", e);
        }
        return permisos;
    }

    public boolean tieneRol(int idUsuario, String codigoRol) {
        if (codigoRol == null || codigoRol.isEmpty()) return false;
        return rolesDeUsuario(idUsuario).contains(codigoRol);
    }

    public boolean esColaboradorDeCurso(int idUsuario, int idCurso) {
        if (idUsuario <= 0 || idCurso <= 0) return false;
        String sql = "SELECT 1 FROM usuario_rol ur "
                + "JOIN rol r ON r.id_rol = ur.id_rol "
                + "WHERE ur.id_usuario = ? AND ur.activo_usuario_rol = 1 "
                + "AND r.codigo_rol = 'COLABORADOR_ACADEMICO' AND r.activo_rol = 1 "
                + "AND ur.ambito_usuario_rol = 'CURSO' AND ur.id_ambito_usuario_rol = ? LIMIT 1";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUsuario);
            ps.setInt(2, idCurso);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "RolDAO.esColaboradorDeCurso", e);
            return false;
        }
    }

    /** Devuelve los IDs de cursos donde el usuario es colaborador academico activo. */
    public List<Integer> listarCursosAsignados(int idUsuario) {
        List<Integer> ids = new ArrayList<>();
        String sql = "SELECT DISTINCT ur.id_ambito_usuario_rol FROM usuario_rol ur "
                + "JOIN rol r ON r.id_rol = ur.id_rol "
                + "WHERE ur.id_usuario = ? AND ur.activo_usuario_rol = 1 AND r.activo_rol = 1 "
                + "AND r.codigo_rol = 'COLABORADOR_ACADEMICO' AND ur.ambito_usuario_rol = 'CURSO' "
                + "AND ur.id_ambito_usuario_rol > 0 ORDER BY ur.id_ambito_usuario_rol";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) ids.add(rs.getInt(1));
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "RolDAO.listarCursosAsignados", e);
        }
        return ids;
    }

    public List<RolInfo> listarRoles() {
        List<RolInfo> lista = new ArrayList<>();
        String sql = "SELECT id_rol, codigo_rol, nombre_rol, descripcion_rol, activo_rol "
                + "FROM rol ORDER BY id_rol";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                RolInfo r = new RolInfo();
                r.idRol = rs.getInt("id_rol");
                r.codigo = rs.getString("codigo_rol");
                r.nombre = rs.getString("nombre_rol");
                r.descripcion = rs.getString("descripcion_rol");
                r.activo = rs.getBoolean("activo_rol");
                lista.add(r);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "RolDAO.listarRoles", e);
        }
        return lista;
    }

    public int idRolPorCodigo(String codigo) {
        if (codigo == null || codigo.trim().isEmpty()) return 0;
        String sql = "SELECT id_rol FROM rol WHERE codigo_rol = ? LIMIT 1";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, codigo.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "RolDAO.idRolPorCodigo", e);
        }
        return 0;
    }

    public boolean asignarRol(int idUsuario, int idRol, String ambito, int idAmbito,
            Integer asignadoPor) {
        if (idUsuario <= 0 || idRol <= 0) return false;
        String amb = (ambito == null || ambito.trim().isEmpty()) ? "GLOBAL" : ambito.trim();
        int ambId = "GLOBAL".equals(amb) ? 0 : Math.max(0, idAmbito);
        String sql = "INSERT INTO usuario_rol (id_usuario, id_rol, ambito_usuario_rol, "
                + "id_ambito_usuario_rol, activo_usuario_rol, asignado_por_usuario_rol, "
                + "fecha_revocacion_usuario_rol) VALUES (?, ?, ?, ?, 1, ?, NULL) "
                + "ON DUPLICATE KEY UPDATE activo_usuario_rol = 1, "
                + "fecha_revocacion_usuario_rol = NULL, asignado_por_usuario_rol = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUsuario);
            ps.setInt(2, idRol);
            ps.setString(3, amb);
            ps.setInt(4, ambId);
            if (asignadoPor != null) ps.setInt(5, asignadoPor); else ps.setNull(5, java.sql.Types.INTEGER);
            if (asignadoPor != null) ps.setInt(6, asignadoPor); else ps.setNull(6, java.sql.Types.INTEGER);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "RolDAO.asignarRol", e);
            return false;
        }
    }

    public boolean revocarRol(int idUsuarioRol) {
        String sql = "UPDATE usuario_rol SET activo_usuario_rol = 0, "
                + "fecha_revocacion_usuario_rol = NOW() WHERE id_usuario_rol = ? "
                + "AND activo_usuario_rol = 1";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUsuarioRol);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "RolDAO.revocarRol", e);
            return false;
        }
    }

    public List<UsuarioRoles> listarUsuariosConRoles() {
        List<UsuarioRoles> lista = new ArrayList<>();
        String sql = "SELECT id_usuario, nombre_usuario, email_usuario, rol_usuario, "
                + "activo_usuario, correo_verificado_usuario FROM usuario ORDER BY id_usuario";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                UsuarioRoles u = new UsuarioRoles();
                u.idUsuario = rs.getInt("id_usuario");
                u.nombre = rs.getString("nombre_usuario");
                u.email = rs.getString("email_usuario");
                u.rolPrincipal = rs.getString("rol_usuario");
                u.activo = rs.getBoolean("activo_usuario");
                u.correoVerificado = rs.getBoolean("correo_verificado_usuario");
                lista.add(u);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "RolDAO.listarUsuariosConRoles", e);
            return lista;
        }
        String sqlRoles = "SELECT ur.id_usuario_rol, r.codigo_rol, r.nombre_rol, "
                + "ur.ambito_usuario_rol, ur.id_ambito_usuario_rol, ur.activo_usuario_rol "
                + "FROM usuario_rol ur JOIN rol r ON r.id_rol = ur.id_rol "
                + "WHERE ur.id_usuario = ? AND ur.activo_usuario_rol = 1 ORDER BY r.id_rol";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sqlRoles)) {
            for (UsuarioRoles u : lista) {
                ps.setInt(1, u.idUsuario);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        RolAsignado ra = new RolAsignado();
                        ra.idUsuarioRol = rs.getInt("id_usuario_rol");
                        ra.codigo = rs.getString("codigo_rol");
                        ra.nombre = rs.getString("nombre_rol");
                        ra.ambito = rs.getString("ambito_usuario_rol");
                        ra.idAmbito = rs.getInt("id_ambito_usuario_rol");
                        ra.activo = rs.getBoolean("activo_usuario_rol");
                        u.roles.add(ra);
                    }
                }
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "RolDAO.listarRolesUsuarios", e);
        }
        return lista;
    }

    public boolean crearUsuarioInterno(String nombre, String email, String hash,
            String codigoRol, int idCursoColaborador) {
        int idRol = idRolPorCodigo(codigoRol);
        if (idRol <= 0) return false;
        String sql = "INSERT INTO usuario (nombre_usuario, email_usuario, contrasena_hash_usuario, "
                + "activo_usuario, rol_usuario, correo_verificado_usuario, "
                + "token_verificacion_usuario, fecha_expiracion_verificacion_usuario) "
                + "VALUES (?, ?, ?, 1, ?, 1, NULL, NULL)";
        try (Connection conn = Conexion.getConnection()) {
            boolean auto = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                int idUsuario;
                try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, nombre);
                    ps.setString(2, email);
                    ps.setString(3, hash);
                    ps.setString(4, codigoRol);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("Sin id de usuario");
                        idUsuario = keys.getInt(1);
                    }
                }
                String ambito = "COLABORADOR_ACADEMICO".equals(codigoRol) ? "CURSO" : "GLOBAL";
                int ambId = "CURSO".equals(ambito) ? Math.max(0, idCursoColaborador) : 0;
                String sqlRol = "INSERT INTO usuario_rol (id_usuario, id_rol, ambito_usuario_rol, "
                        + "id_ambito_usuario_rol, activo_usuario_rol, fecha_revocacion_usuario_rol) "
                        + "VALUES (?, ?, ?, ?, 1, NULL)";
                try (PreparedStatement ps = conn.prepareStatement(sqlRol)) {
                    ps.setInt(1, idUsuario);
                    ps.setInt(2, idRol);
                    ps.setString(3, ambito);
                    ps.setInt(4, ambId);
                    ps.executeUpdate();
                }
                conn.commit();
                return true;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(auto);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "RolDAO.crearUsuarioInterno", e);
            return false;
        }
    }
}
