package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import proyectasaber.domain.SesionEvaluacionOral;
import proyectasaber.domain.enums.EstadoSesionOral;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

public class SesionEvaluacionOralDAO {

    private static final Logger LOG = Logger.getLogger(SesionEvaluacionOralDAO.class.getName());

    public SesionEvaluacionOral buscarPorId(int idSesionEvaluacionOral) {
        String sql = "SELECT id_sesion_evaluacion_oral, fecha_inicio_sesion_evaluacion_oral, fecha_fin_sesion_evaluacion_oral, "
                   + "estado_sesion_evaluacion_oral, proveedor_ia_sesion_evaluacion_oral, modelo_ia_sesion_evaluacion_oral, "
                   + "nota_ia_sesion_evaluacion_oral, justificacion_nota_sesion_evaluacion_oral, "
                   + "porcentaje_aprobacion_aplicado_sesion_evaluacion_oral, id_evaluacion_oral, id_inscripcion, id_servicio_evaluacion_ia "
                   + "FROM sesion_evaluacion_oral WHERE id_sesion_evaluacion_oral = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idSesionEvaluacionOral);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "SesionEvaluacionOralDAO.buscarPorId", e);
        }
        return null;
    }

    /** Bloquea la fila para finalizar la sesion de forma atomica. */
    public SesionEvaluacionOral buscarPorIdParaActualizar(Connection conn, int idSesionEvaluacionOral)
            throws SQLException {
        String sql = "SELECT id_sesion_evaluacion_oral, fecha_inicio_sesion_evaluacion_oral, fecha_fin_sesion_evaluacion_oral, "
                   + "estado_sesion_evaluacion_oral, proveedor_ia_sesion_evaluacion_oral, modelo_ia_sesion_evaluacion_oral, "
                   + "nota_ia_sesion_evaluacion_oral, justificacion_nota_sesion_evaluacion_oral, "
                   + "porcentaje_aprobacion_aplicado_sesion_evaluacion_oral, id_evaluacion_oral, id_inscripcion, id_servicio_evaluacion_ia "
                   + "FROM sesion_evaluacion_oral WHERE id_sesion_evaluacion_oral = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idSesionEvaluacionOral);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        }
        return null;
    }

    /**
     * JAVA-04: busca la sesion activa de una inscripcion/evaluacion y la
     * bloquea hasta el final de la transaccion del llamador.
     */
    public SesionEvaluacionOral buscarActivaParaActualizar(Connection conn,
            int idInscripcion, int idEvaluacionOral) throws SQLException {
        String sql = "SELECT id_sesion_evaluacion_oral, fecha_inicio_sesion_evaluacion_oral, fecha_fin_sesion_evaluacion_oral, "
                   + "estado_sesion_evaluacion_oral, proveedor_ia_sesion_evaluacion_oral, modelo_ia_sesion_evaluacion_oral, "
                   + "nota_ia_sesion_evaluacion_oral, justificacion_nota_sesion_evaluacion_oral, "
                   + "porcentaje_aprobacion_aplicado_sesion_evaluacion_oral, id_evaluacion_oral, id_inscripcion, id_servicio_evaluacion_ia "
                   + "FROM sesion_evaluacion_oral "
                   + "WHERE id_inscripcion = ? AND id_evaluacion_oral = ? "
                   + "AND estado_sesion_evaluacion_oral IN ('INICIADA','EN_CURSO') "
                   + "ORDER BY fecha_inicio_sesion_evaluacion_oral DESC, id_sesion_evaluacion_oral DESC "
                   + "LIMIT 1 FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idInscripcion);
            ps.setInt(2, idEvaluacionOral);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        }
        return null;
    }

    /** JAVA-04: variante sin bloqueo para lecturas y recuperacion tras un choque. */
    public SesionEvaluacionOral buscarActiva(int idInscripcion, int idEvaluacionOral) {
        String sql = "SELECT id_sesion_evaluacion_oral, fecha_inicio_sesion_evaluacion_oral, fecha_fin_sesion_evaluacion_oral, "
                   + "estado_sesion_evaluacion_oral, proveedor_ia_sesion_evaluacion_oral, modelo_ia_sesion_evaluacion_oral, "
                   + "nota_ia_sesion_evaluacion_oral, justificacion_nota_sesion_evaluacion_oral, "
                   + "porcentaje_aprobacion_aplicado_sesion_evaluacion_oral, id_evaluacion_oral, id_inscripcion, id_servicio_evaluacion_ia "
                   + "FROM sesion_evaluacion_oral "
                   + "WHERE id_inscripcion = ? AND id_evaluacion_oral = ? "
                   + "AND estado_sesion_evaluacion_oral IN ('INICIADA','EN_CURSO') "
                   + "ORDER BY fecha_inicio_sesion_evaluacion_oral DESC, id_sesion_evaluacion_oral DESC "
                   + "LIMIT 1";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idInscripcion);
            ps.setInt(2, idEvaluacionOral);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "SesionEvaluacionOralDAO.buscarActiva", e);
        }
        return null;
    }

    public List<SesionEvaluacionOral> buscarPorInscripcion(int idInscripcion) {
        List<SesionEvaluacionOral> lista = new ArrayList<>();
        String sql = "SELECT id_sesion_evaluacion_oral, fecha_inicio_sesion_evaluacion_oral, fecha_fin_sesion_evaluacion_oral, "
                   + "estado_sesion_evaluacion_oral, proveedor_ia_sesion_evaluacion_oral, modelo_ia_sesion_evaluacion_oral, "
                   + "nota_ia_sesion_evaluacion_oral, justificacion_nota_sesion_evaluacion_oral, "
                   + "porcentaje_aprobacion_aplicado_sesion_evaluacion_oral, id_evaluacion_oral, id_inscripcion, id_servicio_evaluacion_ia "
                   + "FROM sesion_evaluacion_oral WHERE id_inscripcion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idInscripcion);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "SesionEvaluacionOralDAO.buscarPorInscripcion", e);
        }
        return lista;
    }

    public boolean crearSesionEvaluacionOral(SesionEvaluacionOral s) {
        try (Connection conn = Conexion.getConnection()) {
            return crearSesionEvaluacionOral(conn, s);
        } catch (SQLException e) {
            LogUtil.error(LOG, "SesionEvaluacionOralDAO.crearSesionEvaluacionOral", e);
        }
        return false;
    }

    /** JAVA-04: crea la sesion dentro de la transaccion del llamador. */
    public boolean crearSesionEvaluacionOral(Connection conn, SesionEvaluacionOral s)
            throws SQLException {
        String sql = "INSERT INTO sesion_evaluacion_oral (fecha_inicio_sesion_evaluacion_oral, fecha_fin_sesion_evaluacion_oral, "
                   + "estado_sesion_evaluacion_oral, proveedor_ia_sesion_evaluacion_oral, modelo_ia_sesion_evaluacion_oral, "
                   + "nota_ia_sesion_evaluacion_oral, justificacion_nota_sesion_evaluacion_oral, "
                   + "porcentaje_aprobacion_aplicado_sesion_evaluacion_oral, id_evaluacion_oral, id_inscripcion, id_servicio_evaluacion_ia) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setTimestamp(1, s.fechaInicioSesionEvaluacionOral != null ? new Timestamp(s.fechaInicioSesionEvaluacionOral.getTime()) : new Timestamp(System.currentTimeMillis()));
            ps.setTimestamp(2, s.fechaFinSesionEvaluacionOral != null ? new Timestamp(s.fechaFinSesionEvaluacionOral.getTime()) : null);
            ps.setString(3, s.estadoSesionEvaluacionOral != null ? s.estadoSesionEvaluacionOral.name() : "INICIADA");
            ps.setString(4, s.proveedorIASesionEvaluacionOral);
            ps.setString(5, s.modeloIASesionEvaluacionOral);
            ps.setFloat(6, s.notaIASesionEvaluacionOral);
            ps.setString(7, s.justificacionNotaSesionEvaluacionOral);
            ps.setFloat(8, s.porcentajeAprobacionAplicadoSesionEvaluacionOral);
            ps.setInt(9, s.idEvaluacionOral);
            ps.setInt(10, s.idInscripcion);
            if (s.idServicioEvaluacionIA > 0) ps.setInt(11, s.idServicioEvaluacionIA); else ps.setNull(11, Types.INTEGER);
            int filas = ps.executeUpdate();
            if (filas <= 0) return false;
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    s.setIdSesionEvaluacionOral(keys.getInt(1));
                } else {
                    throw new SQLException("No se obtuvo el id de la sesion oral");
                }
            }
            return true;
        }
    }

    public boolean actualizarSesionEvaluacionOral(SesionEvaluacionOral s) {
        String sql = "UPDATE sesion_evaluacion_oral SET fecha_inicio_sesion_evaluacion_oral = ?, fecha_fin_sesion_evaluacion_oral = ?, "
                   + "estado_sesion_evaluacion_oral = ?, proveedor_ia_sesion_evaluacion_oral = ?, modelo_ia_sesion_evaluacion_oral = ?, "
                   + "nota_ia_sesion_evaluacion_oral = ?, justificacion_nota_sesion_evaluacion_oral = ?, "
                   + "porcentaje_aprobacion_aplicado_sesion_evaluacion_oral = ? WHERE id_sesion_evaluacion_oral = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, s.fechaInicioSesionEvaluacionOral != null ? new Timestamp(s.fechaInicioSesionEvaluacionOral.getTime()) : null);
            ps.setTimestamp(2, s.fechaFinSesionEvaluacionOral != null ? new Timestamp(s.fechaFinSesionEvaluacionOral.getTime()) : null);
            ps.setString(3, s.estadoSesionEvaluacionOral != null ? s.estadoSesionEvaluacionOral.name() : null);
            ps.setString(4, s.proveedorIASesionEvaluacionOral);
            ps.setString(5, s.modeloIASesionEvaluacionOral);
            ps.setFloat(6, s.notaIASesionEvaluacionOral);
            ps.setString(7, s.justificacionNotaSesionEvaluacionOral);
            ps.setFloat(8, s.porcentajeAprobacionAplicadoSesionEvaluacionOral);
            ps.setInt(9, s.getIdSesionEvaluacionOral());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "SesionEvaluacionOralDAO.actualizarSesionEvaluacionOral", e);
        }
        return false;
    }

    public boolean eliminarSesionEvaluacionOral(int idSesionEvaluacionOral) {
        String sql = "DELETE FROM sesion_evaluacion_oral WHERE id_sesion_evaluacion_oral = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idSesionEvaluacionOral);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "SesionEvaluacionOralDAO.eliminarSesionEvaluacionOral", e);
        }
        return false;
    }

    public boolean finalizarSesionEvaluacionOral(int idSesionEvaluacionOral, float notaIASesionEvaluacionOral, String justificacionSesionEvaluacionOral) {
        String sql = "UPDATE sesion_evaluacion_oral SET estado_sesion_evaluacion_oral = 'FINALIZADA', fecha_fin_sesion_evaluacion_oral = NOW(), "
                   + "nota_ia_sesion_evaluacion_oral = ?, justificacion_nota_sesion_evaluacion_oral = ? WHERE id_sesion_evaluacion_oral = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setFloat(1, notaIASesionEvaluacionOral);
            ps.setString(2, justificacionSesionEvaluacionOral);
            ps.setInt(3, idSesionEvaluacionOral);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "SesionEvaluacionOralDAO.finalizarSesionEvaluacionOral", e);
        }
        return false;
    }

    public boolean finalizarSesionEvaluacionOral(Connection conn, int idSesionEvaluacionOral,
            float notaIASesionEvaluacionOral, String justificacionSesionEvaluacionOral) throws SQLException {
        String sql = "UPDATE sesion_evaluacion_oral SET estado_sesion_evaluacion_oral = 'FINALIZADA', "
                   + "fecha_fin_sesion_evaluacion_oral = NOW(), nota_ia_sesion_evaluacion_oral = ?, "
                   + "justificacion_nota_sesion_evaluacion_oral = ? WHERE id_sesion_evaluacion_oral = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setFloat(1, notaIASesionEvaluacionOral);
            ps.setString(2, justificacionSesionEvaluacionOral);
            ps.setInt(3, idSesionEvaluacionOral);
            return ps.executeUpdate() == 1;
        }
    }

    public boolean marcarErrorSesionEvaluacionOral(int idSesionEvaluacionOral, String motivoErrorSesionEvaluacionOral) {
        try (Connection conn = Conexion.getConnection()) {
            return marcarErrorSesionEvaluacionOral(conn, idSesionEvaluacionOral, motivoErrorSesionEvaluacionOral);
        } catch (SQLException e) {
            LogUtil.error(LOG, "SesionEvaluacionOralDAO.marcarErrorSesionEvaluacionOral", e);
        }
        return false;
    }

    /** JAVA-04: marca error dentro de la transaccion del llamador. */
    public boolean marcarErrorSesionEvaluacionOral(Connection conn, int idSesionEvaluacionOral,
            String motivoErrorSesionEvaluacionOral) throws SQLException {
        String sql = "UPDATE sesion_evaluacion_oral SET estado_sesion_evaluacion_oral = 'ERROR', "
                   + "justificacion_nota_sesion_evaluacion_oral = ? WHERE id_sesion_evaluacion_oral = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, motivoErrorSesionEvaluacionOral);
            ps.setInt(2, idSesionEvaluacionOral);
            return ps.executeUpdate() > 0;
        }
    }

    private SesionEvaluacionOral mapear(ResultSet rs) throws SQLException {
        SesionEvaluacionOral s = new SesionEvaluacionOral();
        s.setIdSesionEvaluacionOral(rs.getInt("id_sesion_evaluacion_oral"));
        s.fechaInicioSesionEvaluacionOral = rs.getTimestamp("fecha_inicio_sesion_evaluacion_oral");
        s.fechaFinSesionEvaluacionOral = rs.getTimestamp("fecha_fin_sesion_evaluacion_oral");
        try { s.estadoSesionEvaluacionOral = EstadoSesionOral.valueOf(rs.getString("estado_sesion_evaluacion_oral")); } catch (Exception e) {}
        s.proveedorIASesionEvaluacionOral = rs.getString("proveedor_ia_sesion_evaluacion_oral");
        s.modeloIASesionEvaluacionOral = rs.getString("modelo_ia_sesion_evaluacion_oral");
        s.notaIASesionEvaluacionOral = rs.getFloat("nota_ia_sesion_evaluacion_oral");
        s.justificacionNotaSesionEvaluacionOral = rs.getString("justificacion_nota_sesion_evaluacion_oral");
        s.porcentajeAprobacionAplicadoSesionEvaluacionOral = rs.getFloat("porcentaje_aprobacion_aplicado_sesion_evaluacion_oral");
        s.idEvaluacionOral = rs.getInt("id_evaluacion_oral");
        s.idInscripcion = rs.getInt("id_inscripcion");
        s.idServicioEvaluacionIA = rs.getInt("id_servicio_evaluacion_ia");
        return s;
    }
}
