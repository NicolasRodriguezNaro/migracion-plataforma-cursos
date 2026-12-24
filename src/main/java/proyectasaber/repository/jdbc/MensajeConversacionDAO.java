package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import proyectasaber.domain.MensajeConversacion;
import proyectasaber.domain.enums.RolMensaje;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

public class MensajeConversacionDAO {

    private static final Logger LOG = Logger.getLogger(MensajeConversacionDAO.class.getName());

    private static final String SELECT_COLUMNAS =
            "id_mensaje_conversacion, orden_mensaje_conversacion, rol_mensaje_conversacion, "
            + "texto_mensaje_conversacion, url_audio_mensaje_conversacion, timestamp_mensaje_conversacion, "
            + "origen_mensaje_conversacion, estado_mensaje_conversacion, clave_idempotencia_mensaje, "
            + "id_sesion_evaluacion_oral ";

    public MensajeConversacion buscarPorId(int idMensajeConversacion) {
        try (Connection conn = Conexion.getConnection()) {
            return buscarPorId(conn, idMensajeConversacion);
        } catch (SQLException e) {
            LogUtil.error(LOG, "MensajeConversacionDAO.buscarPorId", e);
        }
        return null;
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
        try (Connection conn = Conexion.getConnection()) {
            return buscarPorSesionEvaluacionOral(conn, idSesionEvaluacionOral);
        } catch (SQLException e) {
            LogUtil.error(LOG, "MensajeConversacionDAO.buscarPorSesionEvaluacionOral", e);
        }
        return new ArrayList<>();
    }

    public List<MensajeConversacion> buscarPorSesionEvaluacionOral(Connection conn, int idSesionEvaluacionOral)
            throws SQLException {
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
        try (Connection conn = Conexion.getConnection()) {
            return crearMensajeConversacion(conn, m);
        } catch (SQLException e) {
            LogUtil.error(LOG, "MensajeConversacionDAO.crearMensajeConversacion", e);
        }
        return false;
    }

    public boolean crearMensajeConversacion(Connection conn, MensajeConversacion m) throws SQLException {
        return crearMensajeConversacion(conn, m, false);
    }

    /**
     * Inserta un mensaje. En modo idempotente, si la clave ya existe, la
     * operacion no duplica la fila ni lanza error. Se usa al recuperar el
     * respaldo local, donde una transaccion pudo haber confirmado sin que se
     * borrara el archivo.
     */
    public boolean crearMensajeConversacion(Connection conn, MensajeConversacion m, boolean idempotente)
            throws SQLException {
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
        String sql = "UPDATE mensaje_conversacion SET orden_mensaje_conversacion = ?, rol_mensaje_conversacion = ?, "
                   + "texto_mensaje_conversacion = ?, url_audio_mensaje_conversacion = ? WHERE id_mensaje_conversacion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, m.ordenMensajeConversacion);
            ps.setString(2, m.rolMensajeConversacion != null ? m.rolMensajeConversacion.name() : null);
            ps.setString(3, m.textoMensajeConversacion);
            ps.setString(4, m.urlAudioMensajeConversacion);
            ps.setInt(5, m.getIdMensajeConversacion());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "MensajeConversacionDAO.actualizarMensajeConversacion", e);
        }
        return false;
    }

    public boolean eliminarMensajeConversacion(int idMensajeConversacion) {
        String sql = "DELETE FROM mensaje_conversacion WHERE id_mensaje_conversacion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idMensajeConversacion);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "MensajeConversacionDAO.eliminarMensajeConversacion", e);
        }
        return false;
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

    /** Siguiente posicion dentro de la sesion. Se usa dentro de una transaccion. */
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
        } catch (Exception e) {
        }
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
