package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.*;
import proyectasaber.domain.RetroalimentacionCurso;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

public class RetroalimentacionCursoDAO {

    private static final Logger LOG = Logger.getLogger(RetroalimentacionCursoDAO.class.getName());

    public RetroalimentacionCurso buscarPorId(int idRetroalimentacionCurso) {
        String sql = "SELECT id_retroalimentacion_curso, fecha_generacion_retroalimentacion_curso, "
                   + "fortalezas_retroalimentacion_curso, oportunidades_mejora_retroalimentacion_curso, "
                   + "recomendaciones_retroalimentacion_curso, id_inscripcion, id_servicio_evaluacion_ia "
                   + "FROM retroalimentacion_curso WHERE id_retroalimentacion_curso = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idRetroalimentacionCurso);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "RetroalimentacionCursoDAO.buscarPorId", e);
        }
        return null;
    }

    public RetroalimentacionCurso buscarPorInscripcion(int idInscripcion) {
        String sql = "SELECT id_retroalimentacion_curso, fecha_generacion_retroalimentacion_curso, "
                   + "fortalezas_retroalimentacion_curso, oportunidades_mejora_retroalimentacion_curso, "
                   + "recomendaciones_retroalimentacion_curso, id_inscripcion, id_servicio_evaluacion_ia "
                   + "FROM retroalimentacion_curso WHERE id_inscripcion = ? LIMIT 1";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idInscripcion);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "RetroalimentacionCursoDAO.buscarPorInscripcion", e);
        }
        return null;
    }

    public boolean crearRetroalimentacionCurso(RetroalimentacionCurso r) {
        String sql = "INSERT INTO retroalimentacion_curso (fecha_generacion_retroalimentacion_curso, "
                   + "fortalezas_retroalimentacion_curso, oportunidades_mejora_retroalimentacion_curso, "
                   + "recomendaciones_retroalimentacion_curso, id_inscripcion, id_servicio_evaluacion_ia) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setTimestamp(1, r.fechaGeneracionRetroalimentacionCurso != null ? new Timestamp(r.fechaGeneracionRetroalimentacionCurso.getTime()) : new Timestamp(System.currentTimeMillis()));
            ps.setString(2, r.fortalezasRetroalimentacionCurso);
            ps.setString(3, r.oportunidadesMejoraRetroalimentacionCurso);
            ps.setString(4, r.recomendacionesRetroalimentacionCurso);
            ps.setInt(5, r.idInscripcion);
            if (r.idServicioEvaluacionIA > 0) ps.setInt(6, r.idServicioEvaluacionIA); else ps.setNull(6, Types.INTEGER);
            int filas = ps.executeUpdate();
            if (filas > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) r.setIdRetroalimentacionCurso(keys.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "RetroalimentacionCursoDAO.crearRetroalimentacionCurso", e);
        }
        return false;
    }

    public boolean actualizarRetroalimentacionCurso(RetroalimentacionCurso r) {
        String sql = "UPDATE retroalimentacion_curso SET fortalezas_retroalimentacion_curso = ?, "
                   + "oportunidades_mejora_retroalimentacion_curso = ?, recomendaciones_retroalimentacion_curso = ? "
                   + "WHERE id_retroalimentacion_curso = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, r.fortalezasRetroalimentacionCurso);
            ps.setString(2, r.oportunidadesMejoraRetroalimentacionCurso);
            ps.setString(3, r.recomendacionesRetroalimentacionCurso);
            ps.setInt(4, r.getIdRetroalimentacionCurso());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "RetroalimentacionCursoDAO.actualizarRetroalimentacionCurso", e);
        }
        return false;
    }

    public boolean eliminarRetroalimentacionCurso(int idRetroalimentacionCurso) {
        String sql = "DELETE FROM retroalimentacion_curso WHERE id_retroalimentacion_curso = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idRetroalimentacionCurso);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "RetroalimentacionCursoDAO.eliminarRetroalimentacionCurso", e);
        }
        return false;
    }

    public String mostrarResumenRetroalimentacionCurso(int idRetroalimentacionCurso) {
        RetroalimentacionCurso r = buscarPorId(idRetroalimentacionCurso);
        if (r == null) return "";
        StringBuilder sb = new StringBuilder();
        sb.append("Fortalezas: ").append(r.fortalezasRetroalimentacionCurso).append("\n");
        sb.append("Oportunidades de mejora: ").append(r.oportunidadesMejoraRetroalimentacionCurso).append("\n");
        sb.append("Recomendaciones: ").append(r.recomendacionesRetroalimentacionCurso);
        return sb.toString();
    }

    private RetroalimentacionCurso mapear(ResultSet rs) throws SQLException {
        RetroalimentacionCurso r = new RetroalimentacionCurso();
        r.setIdRetroalimentacionCurso(rs.getInt("id_retroalimentacion_curso"));
        r.fechaGeneracionRetroalimentacionCurso = rs.getTimestamp("fecha_generacion_retroalimentacion_curso");
        r.fortalezasRetroalimentacionCurso = rs.getString("fortalezas_retroalimentacion_curso");
        r.oportunidadesMejoraRetroalimentacionCurso = rs.getString("oportunidades_mejora_retroalimentacion_curso");
        r.recomendacionesRetroalimentacionCurso = rs.getString("recomendaciones_retroalimentacion_curso");
        r.idInscripcion = rs.getInt("id_inscripcion");
        r.idServicioEvaluacionIA = rs.getInt("id_servicio_evaluacion_ia");
        return r;
    }
}
