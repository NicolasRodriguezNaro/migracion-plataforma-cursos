package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.*;
import proyectasaber.domain.Factura;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

public class FacturaDAO {

    private static final Logger LOG = Logger.getLogger(FacturaDAO.class.getName());

    public Factura buscarPorId(int idFactura) {
        String sql = "SELECT id_factura, numero_factura, referencia_wompi_factura, url_factura_externa_factura, "
                   + "fecha_emision_factura, monto_total_factura, estado_factura, id_pago FROM factura WHERE id_factura = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idFactura);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "FacturaDAO.buscarPorId", e);
        }
        return null;
    }

    public Factura buscarPorPago(int idPago) {
        String sql = "SELECT id_factura, numero_factura, referencia_wompi_factura, url_factura_externa_factura, "
                   + "fecha_emision_factura, monto_total_factura, estado_factura, id_pago FROM factura WHERE id_pago = ? LIMIT 1";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPago);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "FacturaDAO.buscarPorPago", e);
        }
        return null;
    }

    public boolean crearFactura(Factura f) {
        try (Connection conn = Conexion.getConnection()) {
            return crearFactura(conn, f);
        } catch (SQLException e) {
            LogUtil.error(LOG, "FacturaDAO.crearFactura", e);
        }
        return false;
    }

    /**
     * Variante transaccional idempotente por pago (SQL-001).
     * Si el pago ya tiene factura (reintento), no se duplica.
     */
    public boolean crearFactura(Connection conn, Factura f) throws SQLException {
        String sql = "INSERT INTO factura (numero_factura, referencia_wompi_factura, url_factura_externa_factura, "
                   + "fecha_emision_factura, monto_total_factura, estado_factura, id_pago) VALUES (?, ?, ?, ?, ?, ?, ?) "
                   + "ON DUPLICATE KEY UPDATE id_factura = LAST_INSERT_ID(id_factura)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, f.numeroFactura);
            ps.setString(2, f.referenciaWompiFactura);
            ps.setString(3, f.urlFacturaExternaFactura);
            ps.setTimestamp(4, f.fechaEmisionFactura != null ? new Timestamp(f.fechaEmisionFactura.getTime()) : new Timestamp(System.currentTimeMillis()));
            ps.setBigDecimal(5, f.montoTotalFactura);
            ps.setString(6, f.estadoFactura != null ? f.estadoFactura : "EMITIDA");
            ps.setInt(7, f.idPago);
            int filas = ps.executeUpdate();
            if (filas > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        f.setIdFactura(keys.getInt(1));
                    } else {
                        Factura existente = buscarPorPagoConn(conn, f.idPago);
                        if (existente != null) f.setIdFactura(existente.getIdFactura());
                    }
                }
                return true;
            }
        }
        return false;
    }

    private Factura buscarPorPagoConn(Connection conn, int idPago) throws SQLException {
        String sql = "SELECT id_factura, numero_factura, referencia_wompi_factura, url_factura_externa_factura, "
                   + "fecha_emision_factura, monto_total_factura, estado_factura, id_pago FROM factura WHERE id_pago = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPago);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        }
        return null;
    }

    public boolean actualizarFactura(Factura f) {
        String sql = "UPDATE factura SET numero_factura = ?, referencia_wompi_factura = ?, url_factura_externa_factura = ?, "
                   + "fecha_emision_factura = ?, monto_total_factura = ?, estado_factura = ? WHERE id_factura = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, f.numeroFactura);
            ps.setString(2, f.referenciaWompiFactura);
            ps.setString(3, f.urlFacturaExternaFactura);
            ps.setTimestamp(4, f.fechaEmisionFactura != null ? new Timestamp(f.fechaEmisionFactura.getTime()) : null);
            ps.setBigDecimal(5, f.montoTotalFactura);
            ps.setString(6, f.estadoFactura);
            ps.setInt(7, f.getIdFactura());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "FacturaDAO.actualizarFactura", e);
        }
        return false;
    }

    public boolean eliminarFactura(int idFactura) {
        String sql = "DELETE FROM factura WHERE id_factura = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idFactura);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "FacturaDAO.eliminarFactura", e);
        }
        return false;
    }

    public boolean registrarFactura(int idPago, String numeroExternoFactura, String urlExternaFactura) {
        PagoDAO pagoDAO = new PagoDAO();
        proyectasaber.domain.Pago p = pagoDAO.buscarPorId(idPago);
        if (p == null) return false;
        Factura f = new Factura();
        f.numeroFactura = numeroExternoFactura;
        f.referenciaWompiFactura = p.referenciaWompiPago;
        f.urlFacturaExternaFactura = urlExternaFactura;
        f.fechaEmisionFactura = new java.util.Date();
        f.montoTotalFactura = p.montoPago;
        f.estadoFactura = "EMITIDA";
        f.idPago = idPago;
        return crearFactura(f);
    }

    public boolean anularFactura(int idFactura) {
        String sql = "UPDATE factura SET estado_factura = 'ANULADA' WHERE id_factura = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idFactura);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "FacturaDAO.anularFactura", e);
        }
        return false;
    }

    private Factura mapear(ResultSet rs) throws SQLException {
        Factura f = new Factura();
        f.setIdFactura(rs.getInt("id_factura"));
        f.numeroFactura = rs.getString("numero_factura");
        f.referenciaWompiFactura = rs.getString("referencia_wompi_factura");
        f.urlFacturaExternaFactura = rs.getString("url_factura_externa_factura");
        f.fechaEmisionFactura = rs.getTimestamp("fecha_emision_factura");
        f.montoTotalFactura = rs.getBigDecimal("monto_total_factura");
        f.estadoFactura = rs.getString("estado_factura");
        f.idPago = rs.getInt("id_pago");
        return f;
    }
}
