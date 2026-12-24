package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import proyectasaber.domain.Pregunta;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

public class PreguntaDAO {

    private static final Logger LOG = Logger.getLogger(PreguntaDAO.class.getName());

    public Pregunta buscarPorId(int idPregunta) {
        String sql = "SELECT id_pregunta, enunciado_pregunta, opciones_pregunta, respuesta_correcta_pregunta, id_evaluacion FROM pregunta WHERE id_pregunta = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPregunta);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "PreguntaDAO.buscarPorId", e);
        }
        return null;
    }

    public List<Pregunta> buscarPorEvaluacion(int idEvaluacion) {
        List<Pregunta> lista = new ArrayList<>();
        String sql = "SELECT id_pregunta, enunciado_pregunta, opciones_pregunta, respuesta_correcta_pregunta, id_evaluacion FROM pregunta WHERE id_evaluacion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idEvaluacion);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "PreguntaDAO.buscarPorEvaluacion", e);
        }
        return lista;
    }

    public boolean crearPregunta(Pregunta p) {
        String sql = "INSERT INTO pregunta (enunciado_pregunta, opciones_pregunta, respuesta_correcta_pregunta, id_evaluacion) VALUES (?, ?, ?, ?)";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, p.enunciadoPregunta);
            ps.setString(2, opcionesAJson(p));
            ps.setString(3, p.respuestaCorrectaPregunta);
            ps.setInt(4, p.idEvaluacion);
            int filas = ps.executeUpdate();
            if (filas > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) p.setIdPregunta(keys.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "PreguntaDAO.crearPregunta", e);
        }
        return false;
    }

    public boolean actualizarPregunta(Pregunta p) {
        String sql = "UPDATE pregunta SET enunciado_pregunta = ?, opciones_pregunta = ?, respuesta_correcta_pregunta = ? WHERE id_pregunta = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, p.enunciadoPregunta);
            ps.setString(2, opcionesAJson(p));
            ps.setString(3, p.respuestaCorrectaPregunta);
            ps.setInt(4, p.getIdPregunta());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "PreguntaDAO.actualizarPregunta", e);
        }
        return false;
    }

    public boolean eliminarPregunta(int idPregunta) {
        String sql = "DELETE FROM pregunta WHERE id_pregunta = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPregunta);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "PreguntaDAO.eliminarPregunta", e);
        }
        return false;
    }

    public boolean asignarPregunta(int idPregunta, int idEvaluacion) {
        String sql = "UPDATE pregunta SET id_evaluacion = ? WHERE id_pregunta = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idEvaluacion);
            ps.setInt(2, idPregunta);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "PreguntaDAO.asignarPregunta", e);
        }
        return false;
    }

    public boolean desasignarPregunta(int idPregunta) {
        String sql = "UPDATE pregunta SET id_evaluacion = NULL WHERE id_pregunta = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPregunta);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "PreguntaDAO.desasignarPregunta", e);
        }
        return false;
    }

    public boolean validarPregunta(int idPregunta) {
        Pregunta p = buscarPorId(idPregunta);
        return p != null && p.enunciadoPregunta != null && !p.enunciadoPregunta.trim().isEmpty();
    }

    private String opcionesAJson(Pregunta p) {
        if (p.opcionesPregunta == null || p.opcionesPregunta.isEmpty()) return "[]";
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < p.opcionesPregunta.size(); i++) {
            String o = p.opcionesPregunta.get(i).replace("\\", "\\\\").replace("\"", "\\\"");
            sb.append("\"").append(o).append("\"");
            if (i < p.opcionesPregunta.size() - 1) sb.append(",");
        }
        sb.append("]");
        return sb.toString();
    }

    private Pregunta mapear(ResultSet rs) throws SQLException {
        Pregunta p = new Pregunta();
        p.setIdPregunta(rs.getInt("id_pregunta"));
        p.enunciadoPregunta = rs.getString("enunciado_pregunta");
        p.respuestaCorrectaPregunta = rs.getString("respuesta_correcta_pregunta");
        p.idEvaluacion = rs.getInt("id_evaluacion");
        String opciones = rs.getString("opciones_pregunta");
        if (opciones != null && opciones.trim().startsWith("[")) {
            String limpio = opciones.trim().replaceAll("^\\[|\\]$", "");
            if (!limpio.trim().isEmpty()) {
                for (String o : limpio.split(",")) {
                    p.opcionesPregunta.add(o.trim().replaceAll("^\"|\"$", ""));
                }
            }
        }
        return p;
    }
}
