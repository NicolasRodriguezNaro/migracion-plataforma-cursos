package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.domain.Pago;
import proyectasaber.domain.enums.EstadoPago;
import proyectasaber.repository.jpa.PagoRepository;
import proyectasaber.util.LogUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/** Persistencia de pagos sobre Spring Data JPA. */
@Service
public class PagoJpaService {

    private static final Logger LOG = Logger.getLogger(PagoJpaService.class.getName());

    private final PagoRepository repository;

    public PagoJpaService(PagoRepository repository) {
        this.repository = repository;
    }

    public Pago buscarPorId(int idPago) {
        try {
            return repository.findById(idPago).orElse(null);
        } catch (Exception e) {
            LogUtil.error(LOG, "PagoJpaService.buscarPorId", e);
            return null;
        }
    }

    public List<Pago> buscarPorSuscripcion(int idSuscripcion) {
        try {
            return repository.findByIdSuscripcion(idSuscripcion);
        } catch (Exception e) {
            LogUtil.error(LOG, "PagoJpaService.buscarPorSuscripcion", e);
            return new ArrayList<>();
        }
    }

    public Pago buscarPorReferenciaWompi(String referenciaWompiPago) {
        try {
            return repository.findFirstByReferenciaWompiPago(referenciaWompiPago).orElse(null);
        } catch (Exception e) {
            LogUtil.error(LOG, "PagoJpaService.buscarPorReferenciaWompi", e);
            return null;
        }
    }

    public boolean crearPago(Pago p) {
        if (p == null) return false;
        try {
            Pago guardado = repository.saveAndFlush(p);
            if (guardado != null) {
                p.setIdPago(guardado.getIdPago());
                return true;
            }
        } catch (Exception e) {
            LogUtil.error(LOG, "PagoJpaService.crearPago", e);
        }
        return false;
    }

    /** Variante transaccional: usa la conexion recibida. */
    public boolean crearPago(Connection conn, Pago p) throws SQLException {
        String sql = "INSERT INTO pago (monto_pago, fecha_pago, metodo_pago, estado_pago, referencia_wompi_pago, id_suscripcion) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setBigDecimal(1, p.montoPago);
            ps.setTimestamp(2, p.fechaPago != null
                    ? new Timestamp(p.fechaPago.getTime()) : new Timestamp(System.currentTimeMillis()));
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
        if (p == null) return false;
        try {
            return repository.actualizarCampos(p.getIdPago(), p.montoPago, p.fechaPago,
                    p.metodoPago, p.estadoPago, p.referenciaWompiPago, p.idSuscripcion) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "PagoJpaService.actualizarPago", e);
            return false;
        }
    }

    public boolean eliminarPago(int idPago) {
        try {
            if (!repository.existsById(idPago)) return false;
            repository.deleteById(idPago);
            return true;
        } catch (Exception e) {
            LogUtil.error(LOG, "PagoJpaService.eliminarPago", e);
            return false;
        }
    }

    public boolean aprobarPago(int idPago) {
        return cambiarEstado(idPago, EstadoPago.APROBADO);
    }

    public boolean rechazarPago(int idPago, String motivoPago) {
        return cambiarEstado(idPago, EstadoPago.RECHAZADO);
    }

    private boolean cambiarEstado(int idPago, EstadoPago estado) {
        try {
            return repository.cambiarEstado(idPago, estado) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "PagoJpaService.cambiarEstado", e);
            return false;
        }
    }
}
