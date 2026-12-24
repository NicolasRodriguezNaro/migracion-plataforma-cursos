package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import proyectasaber.domain.Pago;
import proyectasaber.domain.enums.EstadoPago;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

public class PagoDAO {

    private static final Logger LOG = Logger.getLogger(PagoDAO.class.getName());

    public Pago buscarPorId(int idPago) {
        String sql = "SELECT id_pago, monto_pago, fecha_pago, metodo_pago, estado_pago, referencia_wompi_pago, id_suscripcion "
                   + "FROM pago WHERE id_pago = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPago);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "PagoDAO.buscarPorId", e);
        }
        return null;
    }

    public List<Pago> buscarPorSuscripcion(int idSuscripcion) {
        List<Pago> lista = new ArrayList<>();
        String sql = "SELECT id_pago, monto_pago, fecha_pago, metodo_pago, estado_pago, referencia_wompi_pago, id_suscripcion "
                   + "FROM pago WHERE id_suscripcion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idSuscripcion);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "PagoDAO.buscarPorSuscripcion", e);
        }
        return lista;
    }

    public Pago buscarPorReferenciaWompi(String referenciaWompiPago) {
        String sql = "SELECT id_pago, monto_pago, fecha_pago, metodo_pago, estado_pago, referencia_wompi_pago, id_suscripcion "
                   + "FROM pago WHERE referencia_wompi_pago = ? LIMIT 1";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, referenciaWompiPago);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "PagoDAO.buscarPorReferenciaWompi", e);
        }
        return null;
    }

    public boolean crearPago(Pago p) {
        try (Connection conn = Conexion.getConnection()) {
            return crearPago(conn, p);
        } catch (SQLException e) {
            LogUtil.error(LOG, "PagoDAO.crearPago", e);
        }
        return false;
    }

    /** Variante transaccional: usa la conexion recibida (commit/rollback a cargo del llamador). */
    public boolean crearPago(Connection conn, Pago p) throws SQLException {
        String sql = "INSERT INTO pago (monto_pago, fecha_pago, metodo_pago, estado_pago, referencia_wompi_pago, id_suscripcion) "
                   + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setBigDecimal(1, p.montoPago);
            ps.setTimestamp(2, p.fechaPago != null ? new Timestamp(p.fechaPago.getTime()) : new Timestamp(System.currentTimeMillis()));
            ps.setString(3, p.metodoPago);
            ps.setString(4, p.estadoPago != null ? p.estadoPago.name() : "PENDIENTE");
            ps.setString(5, p.referenciaWompiPago);
            ps.setInt(6, p.idSuscripcion);
            int filas = ps.executeUpdate();
            if (filas > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) p.setIdPago(keys.getInt(1));
                }
                return true;
            }
        }
        return false;
    }

    public boolean actualizarPago(Pago p) {
        String sql = "UPDATE pago SET monto_pago = ?, fecha_pago = ?, metodo_pago = ?, estado_pago = ?, "
                   + "referencia_wompi_pago = ?, id_suscripcion = ? WHERE id_pago = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, p.montoPago);
            ps.setTimestamp(2, p.fechaPago != null ? new Timestamp(p.fechaPago.getTime()) : null);
            ps.setString(3, p.metodoPago);
            ps.setString(4, p.estadoPago != null ? p.estadoPago.name() : null);
            ps.setString(5, p.referenciaWompiPago);
            ps.setInt(6, p.idSuscripcion);
            ps.setInt(7, p.getIdPago());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "PagoDAO.actualizarPago", e);
        }
        return false;
    }

    public boolean eliminarPago(int idPago) {
        String sql = "DELETE FROM pago WHERE id_pago = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPago);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "PagoDAO.eliminarPago", e);
        }
        return false;
    }

    public boolean aprobarPago(int idPago) {
        return cambiarEstado(idPago, "APROBADO");
    }

    public boolean rechazarPago(int idPago, String motivoPago) {
        return cambiarEstado(idPago, "RECHAZADO");
    }

    private boolean cambiarEstado(int idPago, String estado) {
        String sql = "UPDATE pago SET estado_pago = ? WHERE id_pago = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, estado);
            ps.setInt(2, idPago);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "PagoDAO.cambiarEstado", e);
        }
        return false;
    }

    private Pago mapear(ResultSet rs) throws SQLException {
        Pago p = new Pago();
        p.setIdPago(rs.getInt("id_pago"));
        p.montoPago = rs.getBigDecimal("monto_pago");
        p.fechaPago = rs.getTimestamp("fecha_pago");
        p.metodoPago = rs.getString("metodo_pago");
        try { p.estadoPago = EstadoPago.valueOf(rs.getString("estado_pago")); } catch (Exception e) {}
        p.referenciaWompiPago = rs.getString("referencia_wompi_pago");
        p.idSuscripcion = rs.getInt("id_suscripcion");
        return p;
    }
}
