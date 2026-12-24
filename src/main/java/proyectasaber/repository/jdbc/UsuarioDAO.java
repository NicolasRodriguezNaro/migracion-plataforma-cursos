package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import proyectasaber.domain.Administrador;
import proyectasaber.domain.Autodidacta;
import proyectasaber.domain.Docente;
import proyectasaber.domain.Estudiante;
import proyectasaber.domain.Usuario;
import proyectasaber.domain.UsuarioStaff;
import proyectasaber.domain.enums.Rol;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

public class UsuarioDAO {

    private static final Logger LOG = Logger.getLogger(UsuarioDAO.class.getName());

    public Usuario buscarPorId(int idUsuario) {
        String sql = "SELECT id_usuario, nombre_usuario, email_usuario, contrasena_hash_usuario, activo_usuario, rol_usuario, "
                + "correo_verificado_usuario, token_verificacion_usuario, fecha_expiracion_verificacion_usuario FROM usuario WHERE id_usuario = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapearUsuario(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "UsuarioDAO.buscarPorId", e);
        }
        return null;
    }

    public Usuario buscarPorEmail(String emailUsuario) {
        String sql = "SELECT id_usuario, nombre_usuario, email_usuario, contrasena_hash_usuario, activo_usuario, rol_usuario, "
                + "correo_verificado_usuario, token_verificacion_usuario, fecha_expiracion_verificacion_usuario FROM usuario WHERE email_usuario = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, emailUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapearUsuario(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "UsuarioDAO.buscarPorEmail", e);
        }
        return null;
    }

    /** JAVA-01: consulta dentro de una transaccion de perfil. */
    public Usuario buscarPorEmail(Connection conn, String emailUsuario) throws SQLException {
        String sql = "SELECT id_usuario, nombre_usuario, email_usuario, contrasena_hash_usuario, activo_usuario, rol_usuario, "
                + "correo_verificado_usuario, token_verificacion_usuario, fecha_expiracion_verificacion_usuario FROM usuario WHERE email_usuario = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, emailUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapearUsuario(rs);
            }
        }
        return null;
    }

    /** JAVA-01: evita duplicar el correo sin depender de otra config. */
    public boolean existeEmailExcepto(Connection conn, String emailUsuario, int idUsuario)
            throws SQLException {
        String sql = "SELECT COUNT(*) FROM usuario WHERE email_usuario = ? AND id_usuario <> ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, emailUsuario);
            ps.setInt(2, idUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    public List<Usuario> listarTodos() {
        List<Usuario> lista = new ArrayList<>();
        String sql = "SELECT id_usuario, nombre_usuario, email_usuario, contrasena_hash_usuario, activo_usuario, rol_usuario, "
                + "correo_verificado_usuario, token_verificacion_usuario, fecha_expiracion_verificacion_usuario FROM usuario";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Usuario u = mapearUsuario(rs);
                if (u != null) lista.add(u);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "UsuarioDAO.listarTodos", e);
        }
        return lista;
    }

    public boolean crearUsuario(Usuario u) {
        try (Connection conn = Conexion.getConnection()) {
            return crearUsuario(conn, u);
        } catch (SQLException e) {
            LogUtil.error(LOG, "UsuarioDAO.crearUsuario", e);
        }
        return false;
    }

    public boolean crearUsuario(Connection conn, Usuario u) throws SQLException {
        String sql = "INSERT INTO usuario (nombre_usuario, email_usuario, contrasena_hash_usuario, activo_usuario, rol_usuario, "
                + "correo_verificado_usuario, token_verificacion_usuario, fecha_expiracion_verificacion_usuario) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, u.nombreUsuario);
            ps.setString(2, u.emailUsuario);
            ps.setString(3, u.contrasenaHashUsuario);
            ps.setBoolean(4, u.activoUsuario);
            ps.setString(5, u.rolUsuario != null ? u.rolUsuario.name() : null);
            ps.setBoolean(6, u.correoVerificadoUsuario);
            ps.setString(7, u.tokenVerificacionUsuario);
            if (u.fechaExpiracionVerificacionUsuario != null) {
                ps.setTimestamp(8, new Timestamp(u.fechaExpiracionVerificacionUsuario.getTime()));
            } else {
                ps.setTimestamp(8, null);
            }
            if (ps.executeUpdate() == 0) return false;
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) u.setIdUsuario(keys.getInt(1));
            }
            return true;
        }
    }

    public boolean actualizarUsuario(Usuario u) {
        String sql = "UPDATE usuario SET nombre_usuario = ?, email_usuario = ?, contrasena_hash_usuario = ?, activo_usuario = ? WHERE id_usuario = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, u.nombreUsuario);
            ps.setString(2, u.emailUsuario);
            ps.setString(3, u.contrasenaHashUsuario);
            ps.setBoolean(4, u.activoUsuario);
            ps.setInt(5, u.getIdUsuario());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "UsuarioDAO.actualizarUsuario", e);
        }
        return false;
    }

    /**
     * JAVA-02: actualiza solo los datos editables del perfil dentro de una
     * transaccion. No toca activo_usuario ni los campos de verificacion.
     */
    public boolean actualizarDatosPerfil(Connection conn, Usuario u) throws SQLException {
        String sql = "UPDATE usuario SET nombre_usuario = ?, email_usuario = ?, "
                + "contrasena_hash_usuario = ? WHERE id_usuario = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, u.nombreUsuario);
            ps.setString(2, u.emailUsuario);
            ps.setString(3, u.contrasenaHashUsuario);
            ps.setInt(4, u.getIdUsuario());
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * JAVA-01: actualiza el correo y reinicia el estado de verificacion en la
     * misma sentencia. El token se guarda ya hasheado.
     */
    public boolean actualizarDatosPerfilConEmail(Connection conn, Usuario u)
            throws SQLException {
        String sql = "UPDATE usuario SET nombre_usuario = ?, email_usuario = ?, "
                + "contrasena_hash_usuario = ?, correo_verificado_usuario = ?, "
                + "token_verificacion_usuario = ?, fecha_expiracion_verificacion_usuario = ? "
                + "WHERE id_usuario = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, u.nombreUsuario);
            ps.setString(2, u.emailUsuario);
            ps.setString(3, u.contrasenaHashUsuario);
            ps.setBoolean(4, false);
            ps.setString(5, u.tokenVerificacionUsuario);
            if (u.fechaExpiracionVerificacionUsuario != null) {
                ps.setTimestamp(6, new Timestamp(u.fechaExpiracionVerificacionUsuario.getTime()));
            } else {
                ps.setTimestamp(6, null);
            }
            ps.setInt(7, u.getIdUsuario());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean eliminarUsuario(int idUsuario) {
        String sql = "DELETE FROM usuario WHERE id_usuario = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUsuario);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "UsuarioDAO.eliminarUsuario", e);
        }
        return false;
    }

    public boolean verificarContrasenaUsuario(String emailUsuario, String contrasena) {
        String sql = "SELECT contrasena_hash_usuario FROM usuario WHERE email_usuario = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, emailUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String almacenado = rs.getString(1);
                    boolean correcta = proyectasaber.domain.PasswordUtil.verificar(contrasena, almacenado);
                    if (correcta && proyectasaber.domain.PasswordUtil.necesitaRehash(almacenado)) {
                        // Rehash transparente: el admin pasa de 60.000 a 210.000
                        // en su siguiente login, sin conocer la clave original.
                        actualizarContrasenaHashUsuario(emailUsuario,
                                proyectasaber.domain.PasswordUtil.hashear(contrasena));
                    }
                    return correcta;
                }
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "UsuarioDAO.verificarContrasenaUsuario", e);
        }
        return false;
    }

    public boolean actualizarContrasenaHashUsuario(String emailUsuario, String hash) {
        String sql = "UPDATE usuario SET contrasena_hash_usuario = ? WHERE email_usuario = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, hash);
            ps.setString(2, emailUsuario);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "UsuarioDAO.actualizarContrasenaHashUsuario", e);
        }
        return false;
    }

    public boolean activarUsuario(int idUsuario) {
        return cambiarActivo(idUsuario, true);
    }

    public boolean desactivarUsuario(int idUsuario) {
        return cambiarActivo(idUsuario, false);
    }

    private boolean cambiarActivo(int idUsuario, boolean activo) {
        String sql = "UPDATE usuario SET activo_usuario = ? WHERE id_usuario = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, activo);
            ps.setInt(2, idUsuario);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "UsuarioDAO.cambiarActivo", e);
        }
        return false;
    }

    private Usuario mapearUsuario(ResultSet rs) throws SQLException {
        String rol = rs.getString("rol_usuario");
        Usuario u;
        switch (rol) {
            case "ESTUDIANTE": u = new Estudiante(); break;
            case "AUTODIDACTA": u = new Autodidacta(); break;
            case "DOCENTE": u = new Docente(); break;
            case "ADMINISTRADOR": u = new Administrador(); break;
            case "COLABORADOR_ACADEMICO":
            case "EDITOR":
            case "OPERADOR_FINANCIERO":
            case "APROBADOR_FINANCIERO":
            case "SOPORTE":
                u = new UsuarioStaff(); break;
            default: return null;
        }
        u.setIdUsuario(rs.getInt("id_usuario"));
        u.nombreUsuario = rs.getString("nombre_usuario");
        u.emailUsuario = rs.getString("email_usuario");
        u.contrasenaHashUsuario = rs.getString("contrasena_hash_usuario");
        u.activoUsuario = rs.getBoolean("activo_usuario");
        try { u.rolUsuario = Rol.valueOf(rol); } catch (Exception ex) { u.rolUsuario = null; }
        try { u.correoVerificadoUsuario = rs.getBoolean("correo_verificado_usuario"); } catch (SQLException e) { u.correoVerificadoUsuario = true; }
        try { u.tokenVerificacionUsuario = rs.getString("token_verificacion_usuario"); } catch (SQLException e) { u.tokenVerificacionUsuario = null; }
        try { u.fechaExpiracionVerificacionUsuario = rs.getTimestamp("fecha_expiracion_verificacion_usuario"); } catch (SQLException e) { u.fechaExpiracionVerificacionUsuario = null; }
        return u;
    }

    /** Marca el correo como verificado y limpia el token. */
    public boolean marcarCorreoVerificado(int idUsuario) {
        String sql = "UPDATE usuario SET correo_verificado_usuario = 1, token_verificacion_usuario = NULL, "
                + "fecha_expiracion_verificacion_usuario = NULL WHERE id_usuario = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUsuario);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "UsuarioDAO.marcarCorreoVerificado", e);
        }
        return false;
    }

    public boolean guardarTokenVerificacion(int idUsuario, String tokenHash, java.util.Date expiracion) {
        String sql = "UPDATE usuario SET token_verificacion_usuario = ?, fecha_expiracion_verificacion_usuario = ?, "
                + "correo_verificado_usuario = 0 WHERE id_usuario = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tokenHash);
            ps.setTimestamp(2, expiracion != null ? new Timestamp(expiracion.getTime()) : null);
            ps.setInt(3, idUsuario);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "UsuarioDAO.guardarTokenVerificacion", e);
        }
        return false;
    }

    public Usuario buscarPorTokenVerificacion(String tokenHash) {
        String sql = "SELECT id_usuario, nombre_usuario, email_usuario, contrasena_hash_usuario, activo_usuario, rol_usuario, "
                + "correo_verificado_usuario, token_verificacion_usuario, fecha_expiracion_verificacion_usuario "
                + "FROM usuario WHERE token_verificacion_usuario = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tokenHash);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapearUsuario(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "UsuarioDAO.buscarPorTokenVerificacion", e);
        }
        return null;
    }
}
