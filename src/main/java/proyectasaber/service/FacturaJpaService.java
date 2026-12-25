package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.domain.Factura;
import proyectasaber.domain.Pago;
import proyectasaber.repository.jpa.FacturaRepository;
import proyectasaber.util.LogUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.logging.Logger;

/** Persistencia de facturas sobre Spring Data JPA. */
@Service
public class FacturaJpaService {

    private static final Logger LOG = Logger.getLogger(FacturaJpaService.class.getName());

    private final FacturaRepository repository;
    private final PagoJpaService pagoJpaService;

    public FacturaJpaService(FacturaRepository repository, PagoJpaService pagoJpaService) {
        this.repository = repository;
        this.pagoJpaService = pagoJpaService;
    }

    public Factura buscarPorId(int idFactura) {
        try {
            return repository.findById(idFactura).orElse(null);
        } catch (Exception e) {
            LogUtil.error(LOG, "FacturaJpaService.buscarPorId", e);
            return null;
        }
    }

    public Factura buscarPorPago(int idPago) {
        try {
            return repository.findFirstByIdPago(idPago).orElse(null);
        } catch (Exception e) {
            LogUtil.error(LOG, "FacturaJpaService.buscarPorPago", e);
            return null;
        }
    }

    public boolean crearFactura(Factura f) {
        if (f == null) return false;
        try {
            Factura existente = repository.findFirstByIdPago(f.idPago).orElse(null);
            if (existente != null) {
                f.setIdFactura(existente.getIdFactura());
                return true;
            }
            Factura guardada = repository.saveAndFlush(f);
            if (guardada != null) {
                f.setIdFactura(guardada.getIdFactura());
                return true;
            }
        } catch (Exception e) {
            LogUtil.error(LOG, "FacturaJpaService.crearFactura", e);
        }
        return false;
    }

    /** Variante transaccional idempotente por pago (SQL-001). */
    public boolean crearFactura(Connection conn, Factura f) throws SQLException {
        String sql = "INSERT INTO factura (numero_factura, referencia_wompi_factura, url_factura_externa_factura, "
                + "fecha_emision_factura, monto_total_factura, estado_factura, id_pago) VALUES (?, ?, ?, ?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE id_factura = LAST_INSERT_ID(id_factura)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, f.numeroFactura);
            ps.setString(2, f.referenciaWompiFactura);
            ps.setString(3, f.urlFacturaExternaFactura);
            ps.setTimestamp(4, f.fechaEmisionFactura != null
                    ? new Timestamp(f.fechaEmisionFactura.getTime())
                    : new Timestamp(System.currentTimeMillis()));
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
                if (rs.next()) {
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
        }
        return null;
    }

    public boolean actualizarFactura(Factura f) {
        if (f == null) return false;
        try {
            return repository.actualizarCampos(f.getIdFactura(), f.numeroFactura,
                    f.referenciaWompiFactura, f.urlFacturaExternaFactura,
                    f.fechaEmisionFactura, f.montoTotalFactura, f.estadoFactura) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "FacturaJpaService.actualizarFactura", e);
            return false;
        }
    }

    public boolean eliminarFactura(int idFactura) {
        try {
            if (!repository.existsById(idFactura)) return false;
            repository.deleteById(idFactura);
            return true;
        } catch (Exception e) {
            LogUtil.error(LOG, "FacturaJpaService.eliminarFactura", e);
            return false;
        }
    }

    public boolean registrarFactura(int idPago, String numeroExternoFactura, String urlExternaFactura) {
        Pago p = pagoJpaService.buscarPorId(idPago);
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
        try {
            return repository.anular(idFactura) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "FacturaJpaService.anularFactura", e);
            return false;
        }
    }
}
