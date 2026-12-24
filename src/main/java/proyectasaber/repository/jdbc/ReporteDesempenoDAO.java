package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import proyectasaber.domain.ReporteDesempeno;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

public class ReporteDesempenoDAO {

    private static final Logger LOG = Logger.getLogger(ReporteDesempenoDAO.class.getName());

    public ReporteDesempeno buscarPorId(int idReporteDesempeno) {
        String sql = "SELECT id_reporte_desempeno, periodo_reporte_desempeno, fecha_generacion_reporte_desempeno, "
                   + "promedio_notas_reporte_desempeno, total_inscripciones_reporte_desempeno, archivo_url_reporte_desempeno, "
                   + "id_curso_version FROM reporte_desempeno WHERE id_reporte_desempeno = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idReporteDesempeno);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "ReporteDesempenoDAO.buscarPorId", e);
        }
        return null;
    }

    public List<ReporteDesempeno> buscarPorCursoVersion(int idCursoVersion) {
        List<ReporteDesempeno> lista = new ArrayList<>();
        String sql = "SELECT id_reporte_desempeno, periodo_reporte_desempeno, fecha_generacion_reporte_desempeno, "
                   + "promedio_notas_reporte_desempeno, total_inscripciones_reporte_desempeno, archivo_url_reporte_desempeno, "
                   + "id_curso_version FROM reporte_desempeno WHERE id_curso_version = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCursoVersion);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "ReporteDesempenoDAO.buscarPorCursoVersion", e);
        }
        return lista;
    }

    public boolean crearReporteDesempeno(ReporteDesempeno r) {
        String sql = "INSERT INTO reporte_desempeno (periodo_reporte_desempeno, fecha_generacion_reporte_desempeno, "
                   + "promedio_notas_reporte_desempeno, total_inscripciones_reporte_desempeno, archivo_url_reporte_desempeno, "
                   + "id_curso_version) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, r.periodoReporteDesempeno);
            ps.setTimestamp(2, r.fechaGeneracionReporteDesempeno != null ? new Timestamp(r.fechaGeneracionReporteDesempeno.getTime()) : new Timestamp(System.currentTimeMillis()));
            ps.setFloat(3, r.promedioNotasReporteDesempeno);
            ps.setInt(4, r.totalInscripcionesReporteDesempeno);
            ps.setString(5, r.archivoUrlReporteDesempeno);
            ps.setInt(6, r.idCursoVersion);
            int filas = ps.executeUpdate();
            if (filas > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) r.setIdReporteDesempeno(keys.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "ReporteDesempenoDAO.crearReporteDesempeno", e);
        }
        return false;
    }

    public boolean actualizarReporteDesempeno(ReporteDesempeno r) {
        String sql = "UPDATE reporte_desempeno SET periodo_reporte_desempeno = ?, promedio_notas_reporte_desempeno = ?, "
                   + "total_inscripciones_reporte_desempeno = ?, archivo_url_reporte_desempeno = ? WHERE id_reporte_desempeno = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, r.periodoReporteDesempeno);
            ps.setFloat(2, r.promedioNotasReporteDesempeno);
            ps.setInt(3, r.totalInscripcionesReporteDesempeno);
            ps.setString(4, r.archivoUrlReporteDesempeno);
            ps.setInt(5, r.getIdReporteDesempeno());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "ReporteDesempenoDAO.actualizarReporteDesempeno", e);
        }
        return false;
    }

    public boolean eliminarReporteDesempeno(int idReporteDesempeno) {
        String sql = "DELETE FROM reporte_desempeno WHERE id_reporte_desempeno = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idReporteDesempeno);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "ReporteDesempenoDAO.eliminarReporteDesempeno", e);
        }
        return false;
    }

    public ReporteDesempeno generarReporteDesempeno(int idCursoVersion) {
        InscripcionDAO insDAO = new InscripcionDAO();
        ResultadoEvaluacionDAO resDAO = new ResultadoEvaluacionDAO();
        List<proyectasaber.domain.Inscripcion> inscripciones = insDAO.buscarPorCursoVersion(idCursoVersion);

        float suma = 0f;
        int total = 0;
        for (proyectasaber.domain.Inscripcion ins : inscripciones) {
            List<proyectasaber.domain.ResultadoEvaluacion> resultados = resDAO.buscarPorInscripcion(ins.getIdInscripcion());
            for (proyectasaber.domain.ResultadoEvaluacion res : resultados) {
                suma += res.notaResultadoEvaluacion;
                total++;
            }
        }
        float promedio = total > 0 ? suma / total : 0f;

        ReporteDesempeno r = new ReporteDesempeno();
        r.periodoReporteDesempeno = "Periodo " + java.time.LocalDate.now();
        r.fechaGeneracionReporteDesempeno = new java.util.Date();
        r.promedioNotasReporteDesempeno = promedio;
        r.totalInscripcionesReporteDesempeno = inscripciones.size();
        r.idCursoVersion = idCursoVersion;

        if (crearReporteDesempeno(r)) return r;
        return null;
    }

    public String obtenerResumenReporteDesempeno(int idReporteDesempeno) {
        ReporteDesempeno r = buscarPorId(idReporteDesempeno);
        if (r == null) return "";
        StringBuilder sb = new StringBuilder();
        sb.append("Periodo: ").append(r.periodoReporteDesempeno).append("\n");
        sb.append("Promedio de notas: ").append(r.promedioNotasReporteDesempeno).append("\n");
        sb.append("Total inscripciones: ").append(r.totalInscripcionesReporteDesempeno);
        return sb.toString();
    }

    private ReporteDesempeno mapear(ResultSet rs) throws SQLException {
        ReporteDesempeno r = new ReporteDesempeno();
        r.setIdReporteDesempeno(rs.getInt("id_reporte_desempeno"));
        r.periodoReporteDesempeno = rs.getString("periodo_reporte_desempeno");
        r.fechaGeneracionReporteDesempeno = rs.getTimestamp("fecha_generacion_reporte_desempeno");
        r.promedioNotasReporteDesempeno = rs.getFloat("promedio_notas_reporte_desempeno");
        r.totalInscripcionesReporteDesempeno = rs.getInt("total_inscripciones_reporte_desempeno");
        r.archivoUrlReporteDesempeno = rs.getString("archivo_url_reporte_desempeno");
        r.idCursoVersion = rs.getInt("id_curso_version");
        return r;
    }
}
