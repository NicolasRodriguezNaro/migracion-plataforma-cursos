package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.*;
import proyectasaber.domain.EvaluacionOral;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

public class EvaluacionOralDAO {

    private static final Logger LOG = Logger.getLogger(EvaluacionOralDAO.class.getName());

    private static final Set<String> ESTADOS = new HashSet<>(Arrays.asList(
            "PENDIENTE", "EN_PROCESO", "FINALIZADA", "ERROR"));

    private static String normalizarEstado(String estado) {
        if (estado == null) return "PENDIENTE";
        String e = estado.trim().toUpperCase();
        return ESTADOS.contains(e) ? e : "PENDIENTE";
    }

    public EvaluacionOral buscarPorId(int idEvaluacionOral) {
        String sql = "SELECT e.id_evaluacion, e.instrucciones_evaluacion, e.tipo, e.id_tema, "
                   + "eo.estado_evaluacion_oral "
                   + "FROM evaluacion e INNER JOIN evaluacion_oral eo ON e.id_evaluacion = eo.id_evaluacion_oral "
                   + "WHERE e.id_evaluacion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idEvaluacionOral);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "EvaluacionOralDAO.buscarPorId", e);
        }
        return null;
    }

    public boolean crearEvaluacionOral(EvaluacionOral e) {
        String sql = "INSERT INTO evaluacion_oral (id_evaluacion_oral, estado_evaluacion_oral) VALUES (?, ?)";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, e.getIdEvaluacionOral());
            ps.setString(2, normalizarEstado(e.estadoEvaluacionOral));
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            LogUtil.error(LOG, "EvaluacionOralDAO.crearEvaluacionOral", ex);
        }
        return false;
    }

    public boolean actualizarEvaluacionOral(EvaluacionOral e) {
        String sql = "UPDATE evaluacion_oral SET estado_evaluacion_oral = ? WHERE id_evaluacion_oral = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, normalizarEstado(e.estadoEvaluacionOral));
            ps.setInt(2, e.getIdEvaluacionOral());
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            LogUtil.error(LOG, "EvaluacionOralDAO.actualizarEvaluacionOral", ex);
        }
        return false;
    }

    public boolean eliminarEvaluacionOral(int idEvaluacionOral) {
        String sql = "DELETE FROM evaluacion_oral WHERE id_evaluacion_oral = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idEvaluacionOral);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            LogUtil.error(LOG, "EvaluacionOralDAO.eliminarEvaluacionOral", ex);
        }
        return false;
    }

    public boolean validarConfiguracionEvaluacionOral(int idEvaluacionOral) {
        String sql = "SELECT COUNT(*) FROM configuracion_evaluacion_ia WHERE id_evaluacion_oral = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idEvaluacionOral);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1) > 0;
            }
        } catch (SQLException ex) {
            LogUtil.error(LOG, "EvaluacionOralDAO.validarConfiguracionEvaluacionOral", ex);
        }
        return false;
    }

    private EvaluacionOral mapear(ResultSet rs) throws SQLException {
        EvaluacionOral e = new EvaluacionOral();
        e.setIdEvaluacion(rs.getInt("id_evaluacion"));
        e.instruccionesEvaluacion = rs.getString("instrucciones_evaluacion");
        e.tipo = rs.getString("tipo");
        e.idTema = rs.getInt("id_tema");
        e.setIdEvaluacionOral(rs.getInt("id_evaluacion"));
        e.estadoEvaluacionOral = normalizarEstado(rs.getString("estado_evaluacion_oral"));
        return e;
    }
}
