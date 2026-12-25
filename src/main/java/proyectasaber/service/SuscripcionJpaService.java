package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.config.Conexion;
import proyectasaber.domain.Suscripcion;
import proyectasaber.domain.enums.EstadoSuscripcion;
import proyectasaber.repository.jpa.SuscripcionRepository;
import proyectasaber.util.LogUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * Persistencia de suscripciones sobre Spring Data JPA. Conserva las variantes
 * Connection usadas en transacciones de pago/registro y la semantica del DAO.
 */
@Service
public class SuscripcionJpaService {

    private static final Logger LOG = Logger.getLogger(SuscripcionJpaService.class.getName());

    private final SuscripcionRepository repository;

    public SuscripcionJpaService(SuscripcionRepository repository) {
        this.repository = repository;
    }

    public Suscripcion buscarPorId(int idSuscripcion) {
        try {
            return repository.findById(idSuscripcion).orElse(null);
        } catch (Exception e) {
            LogUtil.error(LOG, "SuscripcionJpaService.buscarPorId", e);
            return null;
        }
    }

    public List<Suscripcion> buscarPorUsuarioConSuscripcion(int idUsuarioConSuscripcion) {
        try {
            return repository.findByIdUsuarioConSuscripcion(idUsuarioConSuscripcion);
        } catch (Exception e) {
            LogUtil.error(LOG, "SuscripcionJpaService.buscarPorUsuarioConSuscripcion", e);
            return new ArrayList<>();
        }
    }

    public Suscripcion buscarActivaPorUsuarioYPlan(int idUsuarioConSuscripcion, int idPlanSuscripcion) {
        try {
            List<Suscripcion> lista = repository.buscarActivas(
                    idUsuarioConSuscripcion, idPlanSuscripcion);
            return lista.isEmpty() ? null : lista.get(0);
        } catch (Exception e) {
            LogUtil.error(LOG, "SuscripcionJpaService.buscarActivaPorUsuarioYPlan", e);
            return null;
        }
    }

    public int vencerExpiradas(int idUsuarioConSuscripcion, int idPlanSuscripcion) {
        try {
            return repository.vencerExpiradas(idUsuarioConSuscripcion, idPlanSuscripcion);
        } catch (Exception e) {
            return 0;
        }
    }

    /** Marca como VENCIDA cualquier activa del usuario/plan cuya fecha ya paso. */
    public int vencerExpiradas(Connection conn, int idUsuarioConSuscripcion,
            int idPlanSuscripcion) throws SQLException {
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
        try {
            return (int) repository.countByIdPlanSuscripcion(idPlanSuscripcion);
        } catch (Exception e) {
            LogUtil.error(LOG, "SuscripcionJpaService.contarPorPlan", e);
            return 0;
        }
    }

    public List<Suscripcion> listarTodas() {
        try {
            return repository.findAllByOrderByIdSuscripcionDesc();
        } catch (Exception e) {
            LogUtil.error(LOG, "SuscripcionJpaService.listarTodas", e);
            return new ArrayList<>();
        }
    }

    public boolean crearSuscripcion(Suscripcion s) {
        if (s == null) return false;
        try {
            Suscripcion guardada = repository.saveAndFlush(s);
            if (guardada != null) {
                s.setIdSuscripcion(guardada.getIdSuscripcion());
                return true;
            }
        } catch (Exception e) {
            LogUtil.error(LOG, "SuscripcionJpaService.crearSuscripcion", e);
        }
        return false;
    }

    /** Variante transaccional: usa la conexion recibida. */
    public boolean crearSuscripcion(Connection conn, Suscripcion s) throws SQLException {
        String sql = "INSERT INTO suscripcion (fecha_inicio_suscripcion, fecha_fin_suscripcion, estado_suscripcion, "
                + "id_usuario_con_suscripcion, id_plan_suscripcion) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setDate(1, s.fechaInicioSuscripcion != null
                    ? new java.sql.Date(s.fechaInicioSuscripcion.getTime())
                    : new java.sql.Date(System.currentTimeMillis()));
            ps.setDate(2, s.fechaFinSuscripcion != null
                    ? new java.sql.Date(s.fechaFinSuscripcion.getTime()) : null);
            ps.setString(3, s.estadoSuscripcion != null
                    ? s.estadoSuscripcion.name() : "PENDIENTE");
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
        if (s == null) return false;
        try {
            return repository.actualizarCampos(
                    s.getIdSuscripcion(), s.fechaInicioSuscripcion, s.fechaFinSuscripcion,
                    s.estadoSuscripcion, s.idUsuarioConSuscripcion, s.idPlanSuscripcion) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "SuscripcionJpaService.actualizarSuscripcion", e);
            return false;
        }
    }

    public boolean eliminarSuscripcion(int idSuscripcion) {
        try {
            if (!repository.existsById(idSuscripcion)) return false;
            repository.deleteById(idSuscripcion);
            return true;
        } catch (Exception e) {
            LogUtil.error(LOG, "SuscripcionJpaService.eliminarSuscripcion", e);
            return false;
        }
    }

    public boolean renovarSuscripcion(int idSuscripcion, int idPago) {
        try {
            return repository.renovar(idSuscripcion) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "SuscripcionJpaService.renovarSuscripcion", e);
            return false;
        }
    }

    public boolean cancelarSuscripcion(int idSuscripcion, String motivoSuscripcion) {
        try {
            return repository.cancelar(idSuscripcion) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "SuscripcionJpaService.cancelarSuscripcion", e);
            return false;
        }
    }

    public boolean estaActivaSuscripcion(int idSuscripcion) {
        Suscripcion s = buscarPorId(idSuscripcion);
        return s != null && s.estadoSuscripcion == EstadoSuscripcion.ACTIVA;
    }

    public boolean esGratuitaSuscripcion(int idSuscripcion) {
        try {
            List<String> tipos = repository.buscarTipoPlan(idSuscripcion);
            return !tipos.isEmpty() && "FREE".equals(tipos.get(0));
        } catch (Exception e) {
            LogUtil.error(LOG, "SuscripcionJpaService.esGratuitaSuscripcion", e);
            return false;
        }
    }
}
