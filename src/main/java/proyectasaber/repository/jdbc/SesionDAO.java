package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.*;
import proyectasaber.domain.Sesion;
import proyectasaber.domain.TokenUtil;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

public class SesionDAO {

    private static final Logger LOG = Logger.getLogger(SesionDAO.class.getName());

    public Sesion buscarPorId(int idSesion) {
        String sql = "SELECT id_sesion, token_sesion, fecha_inicio_sesion, fecha_expiracion_sesion, id_usuario FROM sesion WHERE id_sesion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idSesion);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "SesionDAO.buscarPorId", e);
        }
        return null;
    }

    public Sesion buscarPorToken(String tokenSesion) {
        String sql = "SELECT id_sesion, token_sesion, fecha_inicio_sesion, fecha_expiracion_sesion, id_usuario FROM sesion WHERE token_sesion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, TokenUtil.hashToken(tokenSesion));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "SesionDAO.buscarPorToken", e);
        }
        return null;
    }

    public boolean crearSesion(Sesion s) {
        String sql = "INSERT INTO sesion (token_sesion, fecha_inicio_sesion, fecha_expiracion_sesion, id_usuario) VALUES (?, ?, ?, ?)";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, TokenUtil.hashToken(s.tokenSesion));
            ps.setTimestamp(2, s.fechaInicioSesion != null ? new Timestamp(s.fechaInicioSesion.getTime()) : new Timestamp(System.currentTimeMillis()));
            ps.setTimestamp(3, s.fechaExpiracionSesion != null ? new Timestamp(s.fechaExpiracionSesion.getTime()) : null);
            ps.setInt(4, s.idUsuario);
            int filas = ps.executeUpdate();
            if (filas > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) s.setIdSesion(keys.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "SesionDAO.crearSesion", e);
        }
        return false;
    }

    public boolean actualizarSesion(Sesion s) {
        String sql = "UPDATE sesion SET token_sesion = ?, fecha_inicio_sesion = ?, fecha_expiracion_sesion = ?, id_usuario = ? WHERE id_sesion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, TokenUtil.hashToken(s.tokenSesion));
            ps.setTimestamp(2, s.fechaInicioSesion != null ? new Timestamp(s.fechaInicioSesion.getTime()) : null);
            ps.setTimestamp(3, s.fechaExpiracionSesion != null ? new Timestamp(s.fechaExpiracionSesion.getTime()) : null);
            ps.setInt(4, s.idUsuario);
            ps.setInt(5, s.getIdSesion());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "SesionDAO.actualizarSesion", e);
        }
        return false;
    }

    public boolean cerrarSesion(int idSesion) {
        return eliminarSesion(idSesion);
    }

    public boolean validarSesion(String tokenSesion) {
        String sql = "SELECT COUNT(*) FROM sesion WHERE token_sesion = ? AND fecha_expiracion_sesion > NOW()";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, TokenUtil.hashToken(tokenSesion));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "SesionDAO.validarSesion", e);
        }
        return false;
    }

    public int eliminarExpiradas() {
        String sql = "DELETE FROM sesion WHERE fecha_expiracion_sesion < NOW()";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            return ps.executeUpdate();
        } catch (SQLException e) {
            return 0;
        }
    }

    public boolean eliminarSesion(int idSesion) {
        String sql = "DELETE FROM sesion WHERE id_sesion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idSesion);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "SesionDAO.eliminarSesion", e);
        }
        return false;
    }

    /**
     * JAVA-04: revoca las sesiones del usuario. Si idSesionActual es mayor
     * que cero se conserva esa sesion (cambio de clave propio); si es cero
     * se eliminan todas (cambio realizado por un administrador).
     */
    public int eliminarPorUsuarioExcepto(int idUsuario, int idSesionActual)
            throws SQLException {
        try (Connection conn = Conexion.getConnection()) {
            return eliminarPorUsuarioExcepto(conn, idUsuario, idSesionActual);
        }
    }

    /**
     * JAVA-04: variante para participar en la misma transaccion del cambio
     * de contrasena. No abre ni cierra la conexion recibida.
     */
    public int eliminarPorUsuarioExcepto(Connection conn, int idUsuario,
            int idSesionActual) throws SQLException {
        String sql = idSesionActual > 0
                ? "DELETE FROM sesion WHERE id_usuario = ? AND id_sesion <> ?"
                : "DELETE FROM sesion WHERE id_usuario = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUsuario);
            if (idSesionActual > 0) ps.setInt(2, idSesionActual);
            return ps.executeUpdate();
        }
    }

    private Sesion mapear(ResultSet rs) throws SQLException {
        Sesion s = new Sesion();
        s.setIdSesion(rs.getInt("id_sesion"));
        s.tokenSesion = rs.getString("token_sesion");
        s.fechaInicioSesion = rs.getTimestamp("fecha_inicio_sesion");
        s.fechaExpiracionSesion = rs.getTimestamp("fecha_expiracion_sesion");
        s.idUsuario = rs.getInt("id_usuario");
        return s;
    }
}
