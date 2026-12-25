package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.*;
import java.util.Map;
import proyectasaber.domain.EvaluacionEscrita;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

public class EvaluacionEscritaDAO {

    private static final Logger LOG = Logger.getLogger(EvaluacionEscritaDAO.class.getName());

    public EvaluacionEscrita buscarPorId(int idEvaluacionEscrita) {
        String sql = "SELECT e.id_evaluacion, e.instrucciones_evaluacion, e.tipo, e.id_tema, "
                   + "ee.tiempo_limite_minutos_evaluacion_escrita "
                   + "FROM evaluacion e INNER JOIN evaluacion_escrita ee ON e.id_evaluacion = ee.id_evaluacion_escrita "
                   + "WHERE e.id_evaluacion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idEvaluacionEscrita);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "EvaluacionEscritaDAO.buscarPorId", e);
        }
        return null;
    }

    public boolean crearEvaluacionEscrita(EvaluacionEscrita e) {
        String sql = "INSERT INTO evaluacion_escrita (id_evaluacion_escrita, tiempo_limite_minutos_evaluacion_escrita) VALUES (?, ?)";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, e.getIdEvaluacionEscrita());
            ps.setInt(2, e.tiempoLimiteMinutosEvaluacionEscrita);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            LogUtil.error(LOG, "EvaluacionEscritaDAO.crearEvaluacionEscrita", ex);
        }
        return false;
    }

    public boolean actualizarEvaluacionEscrita(EvaluacionEscrita e) {
        String sql = "UPDATE evaluacion_escrita SET tiempo_limite_minutos_evaluacion_escrita = ? WHERE id_evaluacion_escrita = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, e.tiempoLimiteMinutosEvaluacionEscrita);
            ps.setInt(2, e.getIdEvaluacionEscrita());
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            LogUtil.error(LOG, "EvaluacionEscritaDAO.actualizarEvaluacionEscrita", ex);
        }
        return false;
    }

    public boolean eliminarEvaluacionEscrita(int idEvaluacionEscrita) {
        String sql = "DELETE FROM evaluacion_escrita WHERE id_evaluacion_escrita = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idEvaluacionEscrita);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            LogUtil.error(LOG, "EvaluacionEscritaDAO.eliminarEvaluacionEscrita", ex);
        }
        return false;
    }

    public float calificarRespuestasEvaluacionEscrita(int idEvaluacionEscrita, Map<Integer, String> respuestasEvaluacionEscrita) {
        if (respuestasEvaluacionEscrita == null || respuestasEvaluacionEscrita.isEmpty()) return 0f;
        int correctas = 0;
        int total = 0;
        String sql = "SELECT respuesta_correcta_pregunta FROM pregunta WHERE id_pregunta = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Map.Entry<Integer, String> entrada : respuestasEvaluacionEscrita.entrySet()) {
                total++;
                ps.setInt(1, entrada.getKey());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        String correcta = rs.getString(1);
                        if (correcta != null && correcta.equalsIgnoreCase(entrada.getValue())) {
                            correctas++;
                        }
                    }
                }
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "EvaluacionEscritaDAO.calificarRespuestasEvaluacionEscrita", e);
        }
        return total > 0 ? (correctas * 100f) / total : 0f;
    }

    private EvaluacionEscrita mapear(ResultSet rs) throws SQLException {
        EvaluacionEscrita e = new EvaluacionEscrita();
        e.setIdEvaluacion(rs.getInt("id_evaluacion"));
        e.instruccionesEvaluacion = rs.getString("instrucciones_evaluacion");
        e.tipo = rs.getString("tipo");
        e.idTema = rs.getInt("id_tema");
        e.setIdEvaluacionEscrita(rs.getInt("id_evaluacion"));
        e.tiempoLimiteMinutosEvaluacionEscrita = rs.getInt("tiempo_limite_minutos_evaluacion_escrita");
        return e;
    }
}
