package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import proyectasaber.domain.Suscripcion;
import proyectasaber.domain.enums.EstadoSuscripcion;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

public class SuscripcionDAO {

    private static final Logger LOG = Logger.getLogger(SuscripcionDAO.class.getName());

    public Suscripcion buscarPorId(int idSuscripcion) {
        String sql = "SELECT id_suscripcion, fecha_inicio_suscripcion, fecha_fin_suscripcion, estado_suscripcion, "
                   + "id_usuario_con_suscripcion, id_plan_suscripcion FROM suscripcion WHERE id_suscripcion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idSuscripcion);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "SuscripcionDAO.buscarPorId", e);
        }
        return null;
    }

    public List<Suscripcion> buscarPorUsuarioConSuscripcion(int idUsuarioConSuscripcion) {
        List<Suscripcion> lista = new ArrayList<>();
        String sql = "SELECT id_suscripcion, fecha_inicio_suscripcion, fecha_fin_suscripcion, estado_suscripcion, "
                   + "id_usuario_con_suscripcion, id_plan_suscripcion FROM suscripcion WHERE id_usuario_con_suscripcion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUsuarioConSuscripcion);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "SuscripcionDAO.buscarPorUsuarioConSuscripcion", e);
        }
        return lista;
    }

    public Suscripcion buscarActivaPorUsuarioYPlan(int idUsuarioConSuscripcion, int idPlanSuscripcion) {
        String sql = "SELECT id_suscripcion, fecha_inicio_suscripcion, fecha_fin_suscripcion, estado_suscripcion, "
                   + "id_usuario_con_suscripcion, id_plan_suscripcion FROM suscripcion "
                   + "WHERE id_usuario_con_suscripcion = ? AND id_plan_suscripcion = ? AND estado_suscripcion = 'ACTIVA' "
                   + "AND (fecha_fin_suscripcion IS NULL OR fecha_fin_suscripcion >= CURDATE()) "
                   + "ORDER BY id_suscripcion DESC LIMIT 1";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUsuarioConSuscripcion);
            ps.setInt(2, idPlanSuscripcion);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "SuscripcionDAO.buscarActivaPorUsuarioYPlan", e);
        }
        return null;
    }

    public int vencerExpiradas(int idUsuarioConSuscripcion, int idPlanSuscripcion) {
        try (Connection conn = Conexion.getConnection()) {
            return vencerExpiradas(conn, idUsuarioConSuscripcion, idPlanSuscripcion);
        } catch (SQLException e) {
            return 0;
        }
    }

    /** Marca como VENCIDA cualquier activa del usuario/plan cuya fecha ya paso. */
    public int vencerExpiradas(Connection conn, int idUsuarioConSuscripcion, int idPlanSuscripcion) throws SQLException {
        String sql = "UPDATE suscripcion SET estado_suscripcion = 'VENCIDA' "
                + "WHERE id_usuario_con_suscripcion = ? AND id_plan_suscripcion = ? "
                + "AND estado_suscripcion = 'ACTIVA' AND fecha_fin_suscripcion IS NOT NULL "
                + "AND fecha_fin_suscripcion < CURDATE()";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUsuarioConSuscripcion);
            ps.setInt(2, idPlanSuscripcion);
            return ps.executeUpdate();
        }
    }

    public int contarPorPlan(int idPlanSuscripcion) {
        String sql = "SELECT COUNT(*) FROM suscripcion WHERE id_plan_suscripcion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPlanSuscripcion);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "SuscripcionDAO.contarPorPlan", e);
        }
        return 0;
    }

    public List<Suscripcion> listarTodas() {
        List<Suscripcion> lista = new ArrayList<>();
        String sql = "SELECT id_suscripcion, fecha_inicio_suscripcion, fecha_fin_suscripcion, estado_suscripcion, "
                   + "id_usuario_con_suscripcion, id_plan_suscripcion FROM suscripcion ORDER BY id_suscripcion DESC";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
        } catch (SQLException e) {
            LogUtil.error(LOG, "SuscripcionDAO.listarTodas", e);
        }
        return lista;
    }

    public boolean crearSuscripcion(Suscripcion s) {
        try (Connection conn = Conexion.getConnection()) {
            return crearSuscripcion(conn, s);
        } catch (SQLException e) {
            LogUtil.error(LOG, "SuscripcionDAO.crearSuscripcion", e);
        }
        return false;
    }

    /** Variante transaccional: usa la conexion recibida (commit/rollback a cargo del llamador). */
    public boolean crearSuscripcion(Connection conn, Suscripcion s) throws SQLException {
        String sql = "INSERT INTO suscripcion (fecha_inicio_suscripcion, fecha_fin_suscripcion, estado_suscripcion, "
                   + "id_usuario_con_suscripcion, id_plan_suscripcion) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setDate(1, s.fechaInicioSuscripcion != null ? new java.sql.Date(s.fechaInicioSuscripcion.getTime()) : new java.sql.Date(System.currentTimeMillis()));
            ps.setDate(2, s.fechaFinSuscripcion != null ? new java.sql.Date(s.fechaFinSuscripcion.getTime()) : null);
            ps.setString(3, s.estadoSuscripcion != null ? s.estadoSuscripcion.name() : "PENDIENTE");
            ps.setInt(4, s.idUsuarioConSuscripcion);
            ps.setInt(5, s.idPlanSuscripcion);
            int filas = ps.executeUpdate();
            if (filas > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) s.setIdSuscripcion(keys.getInt(1));
                }
                return true;
            }
        }
        return false;
    }

    public boolean crearSuscripcionGratuitaSuscripcion(Suscripcion s) {
        s.estadoSuscripcion = EstadoSuscripcion.ACTIVA;
        return crearSuscripcion(s);
    }

    public boolean actualizarSuscripcion(Suscripcion s) {
        String sql = "UPDATE suscripcion SET fecha_inicio_suscripcion = ?, fecha_fin_suscripcion = ?, estado_suscripcion = ?, "
                   + "id_usuario_con_suscripcion = ?, id_plan_suscripcion = ? WHERE id_suscripcion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, s.fechaInicioSuscripcion != null ? new java.sql.Date(s.fechaInicioSuscripcion.getTime()) : null);
            ps.setDate(2, s.fechaFinSuscripcion != null ? new java.sql.Date(s.fechaFinSuscripcion.getTime()) : null);
            ps.setString(3, s.estadoSuscripcion != null ? s.estadoSuscripcion.name() : null);
            ps.setInt(4, s.idUsuarioConSuscripcion);
            ps.setInt(5, s.idPlanSuscripcion);
            ps.setInt(6, s.getIdSuscripcion());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "SuscripcionDAO.actualizarSuscripcion", e);
        }
        return false;
    }

    public boolean eliminarSuscripcion(int idSuscripcion) {
        String sql = "DELETE FROM suscripcion WHERE id_suscripcion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idSuscripcion);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "SuscripcionDAO.eliminarSuscripcion", e);
        }
        return false;
    }

    public boolean renovarSuscripcion(int idSuscripcion, int idPago) {
        String sql = "UPDATE suscripcion SET estado_suscripcion = 'ACTIVA', "
                   + "fecha_fin_suscripcion = DATE_ADD(CURDATE(), INTERVAL 30 DAY) WHERE id_suscripcion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idSuscripcion);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "SuscripcionDAO.renovarSuscripcion", e);
        }
        return false;
    }

    public boolean cancelarSuscripcion(int idSuscripcion, String motivoSuscripcion) {
        String sql = "UPDATE suscripcion SET estado_suscripcion = 'CANCELADA' WHERE id_suscripcion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idSuscripcion);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "SuscripcionDAO.cancelarSuscripcion", e);
        }
        return false;
    }

    public boolean estaActivaSuscripcion(int idSuscripcion) {
        Suscripcion s = buscarPorId(idSuscripcion);
        return s != null && s.estadoSuscripcion == EstadoSuscripcion.ACTIVA;
    }

    public boolean esGratuitaSuscripcion(int idSuscripcion) {
        String sql = "SELECT p.tipo_plan_plan_suscripcion FROM suscripcion s "
                + "INNER JOIN plan_suscripcion p ON s.id_plan_suscripcion = p.id_plan_suscripcion "
                + "WHERE s.id_suscripcion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idSuscripcion);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return "FREE".equals(rs.getString(1));
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "SuscripcionDAO.esGratuitaSuscripcion", e);
        }
        return false;
    }

    private Suscripcion mapear(ResultSet rs) throws SQLException {
        Suscripcion s = new Suscripcion();
        s.setIdSuscripcion(rs.getInt("id_suscripcion"));
        s.fechaInicioSuscripcion = rs.getDate("fecha_inicio_suscripcion");
        s.fechaFinSuscripcion = rs.getDate("fecha_fin_suscripcion");
        try { s.estadoSuscripcion = EstadoSuscripcion.valueOf(rs.getString("estado_suscripcion")); } catch (Exception e) {}
        s.idUsuarioConSuscripcion = rs.getInt("id_usuario_con_suscripcion");
        s.idPlanSuscripcion = rs.getInt("id_plan_suscripcion");
        return s;
    }
}
