package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.domain.MensajeConversacion;
import proyectasaber.domain.enums.RolMensaje;
import proyectasaber.repository.jpa.MensajeConversacionRepository;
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

/**
 * Persistencia de mensajes de conversacion sobre Spring Data JPA. Conserva la
 * API JDBC con Connection para las transacciones y el respaldo idempotente del
 * flujo de evaluacion oral.
 */
@Service
public class MensajeConversacionJpaService {

    private static final Logger LOG = Logger.getLogger(MensajeConversacionJpaService.class.getName());

    private static final String SELECT_COLUMNAS =
            "id_mensaje_conversacion, orden_mensaje_conversacion, rol_mensaje_conversacion, "
            + "texto_mensaje_conversacion, url_audio_mensaje_conversacion, timestamp_mensaje_conversacion, "
            + "origen_mensaje_conversacion, estado_mensaje_conversacion, clave_idempotencia_mensaje, "
            + "id_sesion_evaluacion_oral ";

    private final MensajeConversacionRepository repository;

    public MensajeConversacionJpaService(MensajeConversacionRepository repository) {
        this.repository = repository;
    }

    public MensajeConversacion buscarPorId(int idMensajeConversacion) {
        try {
            return repository.findById(idMensajeConversacion).orElse(null);
        } catch (Exception e) {
            LogUtil.error(LOG, "MensajeConversacionJpaService.buscarPorId", e);
            return null;
        }
    }

    public MensajeConversacion buscarPorId(Connection conn, int idMensajeConversacion) throws SQLException {
        String sql = "SELECT " + SELECT_COLUMNAS
                + "FROM mensaje_conversacion WHERE id_mensaje_conversacion = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idMensajeConversacion);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        }
        return null;
    }

    public List<MensajeConversacion> buscarPorSesionEvaluacionOral(int idSesionEvaluacionOral) {
        try {
            return repository.findByIdSesionEvaluacionOralOrderByOrdenMensajeConversacionAsc(
                    idSesionEvaluacionOral);
        } catch (Exception e) {
            LogUtil.error(LOG, "MensajeConversacionJpaService.buscarPorSesionEvaluacionOral", e);
            return new ArrayList<>();
        }
    }

    public List<MensajeConversacion> buscarPorSesionEvaluacionOral(Connection conn,
            int idSesionEvaluacionOral) throws SQLException {
        List<MensajeConversacion> lista = new ArrayList<>();
        String sql = "SELECT " + SELECT_COLUMNAS
                + "FROM mensaje_conversacion WHERE id_sesion_evaluacion_oral = ? "
                + "ORDER BY orden_mensaje_conversacion";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idSesionEvaluacionOral);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        }
        return lista;
    }

    public boolean crearMensajeConversacion(MensajeConversacion m) {
        if (m == null) return false;
        try {
            MensajeConversacion guardado = repository.saveAndFlush(m);
            if (guardado != null) {
                m.setIdMensajeConversacion(guardado.getIdMensajeConversacion());
                return true;
            }
        } catch (Exception e) {
            LogUtil.error(LOG, "MensajeConversacionJpaService.crearMensajeConversacion", e);
        }
        return false;
    }

    public boolean crearMensajeConversacion(Connection conn, MensajeConversacion m) throws SQLException {
        return crearMensajeConversacion(conn, m, false);
    }

    /** Inserta un mensaje; en modo idempotente no duplica claves existentes. */
    public boolean crearMensajeConversacion(Connection conn, MensajeConversacion m,
            boolean idempotente) throws SQLException {
        String sql = "INSERT INTO mensaje_conversacion (orden_mensaje_conversacion, rol_mensaje_conversacion, "
                + "texto_mensaje_conversacion, url_audio_mensaje_conversacion, timestamp_mensaje_conversacion, "
                + "origen_mensaje_conversacion, estado_mensaje_conversacion, id_sesion_evaluacion_oral, "
                + "clave_idempotencia_mensaje) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)"
                + (idempotente
                    ? " ON DUPLICATE KEY UPDATE id_mensaje_conversacion = id_mensaje_conversacion"
                    : "");
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, m.ordenMensajeConversacion);
            ps.setString(2, m.rolMensajeConversacion != null ? m.rolMensajeConversacion.name() : "USUARIO");
            ps.setString(3, m.textoMensajeConversacion);
            ps.setString(4, m.urlAudioMensajeConversacion);
            ps.setTimestamp(5, m.timestampMensajeConversacion != null
                    ? new Timestamp(m.timestampMensajeConversacion.getTime())
                    : new Timestamp(System.currentTimeMillis()));
            ps.setString(6, m.origenMensajeConversacion != null ? m.origenMensajeConversacion : "LIVE_PROXY");
            ps.setString(7, m.estadoMensajeConversacion != null ? m.estadoMensajeConversacion : "BORRADOR");
            ps.setInt(8, m.idSesionEvaluacionOral);
            ps.setString(9, m.claveIdempotenciaMensaje);
            int filas = ps.executeUpdate();
            if (filas > 0 || idempotente) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) m.setIdMensajeConversacion(keys.getInt(1));
                }
                return true;
            }
        }
        return false;
    }

    public boolean actualizarMensajeConversacion(MensajeConversacion m) {
        if (m == null) return false;
        try {
            return repository.actualizarCampos(m.getIdMensajeConversacion(),
                    m.ordenMensajeConversacion, m.rolMensajeConversacion,
                    m.textoMensajeConversacion, m.urlAudioMensajeConversacion) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "MensajeConversacionJpaService.actualizarMensajeConversacion", e);
            return false;
        }
    }

    public boolean eliminarMensajeConversacion(int idMensajeConversacion) {
        try {
            if (!repository.existsById(idMensajeConversacion)) return false;
            repository.deleteById(idMensajeConversacion);
            return true;
        } catch (Exception e) {
            LogUtil.error(LOG, "MensajeConversacionJpaService.eliminarMensajeConversacion", e);
            return false;
        }
    }

    public boolean registrarMensajeConversacion(int idSesionEvaluacionOral, MensajeConversacion m) {
        m.idSesionEvaluacionOral = idSesionEvaluacionOral;
        return crearMensajeConversacion(m);
    }

    public boolean registrarMensajeConversacion(Connection conn, int idSesionEvaluacionOral, MensajeConversacion m)
            throws SQLException {
        m.idSesionEvaluacionOral = idSesionEvaluacionOral;
        return crearMensajeConversacion(conn, m);
    }

    public boolean registrarMensajeConversacionIdempotente(Connection conn, int idSesionEvaluacionOral,
            MensajeConversacion m) throws SQLException {
        m.idSesionEvaluacionOral = idSesionEvaluacionOral;
        return crearMensajeConversacion(conn, m, true);
    }

    /** Siguiente posicion dentro de la sesion (transaccion del llamador). */
    public int ultimoOrden(Connection conn, int idSesionEvaluacionOral) throws SQLException {
        String sql = "SELECT COALESCE(MAX(orden_mensaje_conversacion), 0) "
                + "FROM mensaje_conversacion WHERE id_sesion_evaluacion_oral = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idSesionEvaluacionOral);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /** Marca como definitivos los mensajes de una sesion finalizada. */
    public int consolidarMensajes(Connection conn, int idSesionEvaluacionOral) throws SQLException {
        String sql = "UPDATE mensaje_conversacion SET estado_mensaje_conversacion = 'CONSOLIDADO' "
                + "WHERE id_sesion_evaluacion_oral = ? AND estado_mensaje_conversacion <> 'CONSOLIDADO'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idSesionEvaluacionOral);
            return ps.executeUpdate();
        }
    }

    private MensajeConversacion mapear(ResultSet rs) throws SQLException {
        MensajeConversacion m = new MensajeConversacion();
        m.setIdMensajeConversacion(rs.getInt("id_mensaje_conversacion"));
        m.ordenMensajeConversacion = rs.getInt("orden_mensaje_conversacion");
        try {
            m.rolMensajeConversacion = RolMensaje.valueOf(rs.getString("rol_mensaje_conversacion"));
        } catch (Exception e) { }
        m.textoMensajeConversacion = rs.getString("texto_mensaje_conversacion");
        m.urlAudioMensajeConversacion = rs.getString("url_audio_mensaje_conversacion");
        m.timestampMensajeConversacion = rs.getTimestamp("timestamp_mensaje_conversacion");
        m.origenMensajeConversacion = rs.getString("origen_mensaje_conversacion");
        m.estadoMensajeConversacion = rs.getString("estado_mensaje_conversacion");
        m.claveIdempotenciaMensaje = rs.getString("clave_idempotencia_mensaje");
        m.idSesionEvaluacionOral = rs.getInt("id_sesion_evaluacion_oral");
        return m;
    }
}
