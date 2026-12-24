package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Date;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

/**
 * Datos y operaciones de la recuperacion de contrasena por codigo.
 *
 * En la tabla usuario solo se guardan hashes: PBKDF2 para el codigo de 6
 * digitos y SHA-256 para el ticket temporal de un solo uso.
 */
public class RecuperacionContrasenaDAO {

    private static final Logger LOG =
            Logger.getLogger(RecuperacionContrasenaDAO.class.getName());

    public static class Datos {
        public int idUsuario;
        public String nombre;
        public String email;
        public String hashCodigo;
        public Date expiracionCodigo;
        public Date expiracionTicket;
    }

    public Datos buscarPorEmail(String email) {
        String sql = "SELECT id_usuario, nombre_usuario, email_usuario, "
                + "token_recuperacion_usuario, fecha_expiracion_recuperacion_usuario "
                + "FROM usuario WHERE email_usuario = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Datos d = new Datos();
                    d.idUsuario = rs.getInt("id_usuario");
                    d.nombre = rs.getString("nombre_usuario");
                    d.email = rs.getString("email_usuario");
                    d.hashCodigo = rs.getString("token_recuperacion_usuario");
                    d.expiracionCodigo = rs.getTimestamp("fecha_expiracion_recuperacion_usuario");
                    return d;
                }
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "RecuperacionContrasenaDAO.buscarPorEmail", e);
        }
        return null;
    }

    public boolean guardarCodigo(int idUsuario, String hashCodigo, Date expiracion) {
        String sql = "UPDATE usuario SET token_recuperacion_usuario = ?, "
                + "fecha_expiracion_recuperacion_usuario = ?, "
                + "ticket_recuperacion_usuario = NULL, fecha_expiracion_ticket_usuario = NULL "
                + "WHERE id_usuario = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, hashCodigo);
            ps.setTimestamp(2, new java.sql.Timestamp(expiracion.getTime()));
            ps.setInt(3, idUsuario);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "RecuperacionContrasenaDAO.guardarCodigo", e);
            return false;
        }
    }

    public boolean guardarTicket(int idUsuario, String hashTicket, Date expiracion) {
        String sql = "UPDATE usuario SET ticket_recuperacion_usuario = ?, "
                + "fecha_expiracion_ticket_usuario = ?, "
                + "token_recuperacion_usuario = NULL, fecha_expiracion_recuperacion_usuario = NULL "
                + "WHERE id_usuario = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, hashTicket);
            ps.setTimestamp(2, new java.sql.Timestamp(expiracion.getTime()));
            ps.setInt(3, idUsuario);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "RecuperacionContrasenaDAO.guardarTicket", e);
            return false;
        }
    }

    /** Busca el ticket dentro de la transaccion de cambio de contrasena. */
    public Datos buscarPorTicket(Connection conn, String hashTicket) throws SQLException {
        String sql = "SELECT id_usuario, nombre_usuario, email_usuario, "
                + "fecha_expiracion_ticket_usuario FROM usuario "
                + "WHERE ticket_recuperacion_usuario = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, hashTicket);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Datos d = new Datos();
                    d.idUsuario = rs.getInt("id_usuario");
                    d.nombre = rs.getString("nombre_usuario");
                    d.email = rs.getString("email_usuario");
                    d.expiracionTicket = rs.getTimestamp("fecha_expiracion_ticket_usuario");
                    return d;
                }
            }
        }
        return null;
    }

    public boolean actualizarContrasena(Connection conn, int idUsuario, String hash)
            throws SQLException {
        String sql = "UPDATE usuario SET contrasena_hash_usuario = ?, "
                + "correo_verificado_usuario = 1, "
                + "token_verificacion_usuario = NULL, "
                + "fecha_expiracion_verificacion_usuario = NULL, "
                + "token_recuperacion_usuario = NULL, "
                + "fecha_expiracion_recuperacion_usuario = NULL, "
                + "ticket_recuperacion_usuario = NULL, "
                + "fecha_expiracion_ticket_usuario = NULL "
                + "WHERE id_usuario = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, hash);
            ps.setInt(2, idUsuario);
            return ps.executeUpdate() > 0;
        }
    }
}
