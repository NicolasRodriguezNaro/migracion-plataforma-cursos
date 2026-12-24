package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Date;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

/**
 * JAVA-002: tickets del WebSocket oral persistidos en MySQL.
 * Solo se guarda el hash del token; el token plano vive en el navegador.
 */
public class TicketOralDAO {

    private static final Logger LOG = Logger.getLogger(TicketOralDAO.class.getName());

    public boolean crear(String hash, int idSesion, int idUsuario,
            String rol, Date expiracion) {
        String sql = "INSERT INTO ticket_oral "
                + "(hash_ticket, id_sesion_evaluacion_oral, id_usuario, rol_ticket, "
                + "fecha_expiracion_ticket, usado_ticket) VALUES (?, ?, ?, ?, ?, 0)";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, hash);
            ps.setInt(2, idSesion);
            ps.setInt(3, idUsuario);
            ps.setString(4, rol);
            ps.setTimestamp(5, new Timestamp(expiracion.getTime()));
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "TicketOralDAO.crear", e);
        }
        return false;
    }

    /**
     * Consume el ticket de forma atomica: SELECT ... FOR UPDATE + UPDATE.
     * Devuelve null si no existe, ya se uso o expiro.
     */
    public Datos consumir(String hash) {
        String select = "SELECT id_ticket, id_sesion_evaluacion_oral, id_usuario, "
                + "rol_ticket, fecha_expiracion_ticket, usado_ticket "
                + "FROM ticket_oral WHERE hash_ticket = ? FOR UPDATE";
        String update = "UPDATE ticket_oral SET usado_ticket = 1, "
                + "fecha_uso_ticket = NOW() WHERE id_ticket = ?";
        try (Connection conn = Conexion.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(select)) {
                ps.setString(1, hash);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        conn.rollback();
                        return null;
                    }
                    int idTicket = rs.getInt("id_ticket");
                    int idSesion = rs.getInt("id_sesion_evaluacion_oral");
                    int idUsuario = rs.getInt("id_usuario");
                    String rol = rs.getString("rol_ticket");
                    Timestamp expira = rs.getTimestamp("fecha_expiracion_ticket");
                    boolean usado = rs.getBoolean("usado_ticket");
                    if (usado || expira == null
                            || expira.before(new Timestamp(System.currentTimeMillis()))) {
                        conn.rollback();
                        return null;
                    }
                    try (PreparedStatement up = conn.prepareStatement(update)) {
                        up.setInt(1, idTicket);
                        up.executeUpdate();
                    }
                    conn.commit();
                    Datos d = new Datos();
                    d.idSesion = idSesion;
                    d.idUsuario = idUsuario;
                    d.rol = rol;
                    return d;
                }
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) { }
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "TicketOralDAO.consumir", e);
        }
        return null;
    }

    public void limpiarExpirados() {
        String sql = "DELETE FROM ticket_oral "
                + "WHERE fecha_expiracion_ticket < DATE_SUB(NOW(), INTERVAL 1 DAY) "
                + "OR (usado_ticket = 1 AND fecha_uso_ticket < DATE_SUB(NOW(), INTERVAL 1 DAY))";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[TicketOral] No se pudieron limpiar tickets: "
                    + e.getMessage());
        }
    }

    public static final class Datos {
        public int idSesion;
        public int idUsuario;
        public String rol;
    }
}
