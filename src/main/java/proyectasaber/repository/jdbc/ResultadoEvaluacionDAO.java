package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import proyectasaber.domain.ResultadoEvaluacion;
import proyectasaber.domain.ResultadoOralPendiente;
import proyectasaber.domain.enums.EstadoResultado;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

public class ResultadoEvaluacionDAO {

    private static final Logger LOG = Logger.getLogger(ResultadoEvaluacionDAO.class.getName());

    public ResultadoEvaluacion buscarPorId(int idResultadoEvaluacion) {
        String sql = "SELECT id_resultado_evaluacion, fecha_realizacion_resultado_evaluacion, nota_resultado_evaluacion, "
                   + "respuesta_texto_resultado_evaluacion, url_audio_resultado_evaluacion, estado_resultado_evaluacion, "
                   + "id_evaluacion, id_inscripcion FROM resultado_evaluacion WHERE id_resultado_evaluacion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idResultadoEvaluacion);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "ResultadoEvaluacionDAO.buscarPorId", e);
        }
        return null;
    }

    /** True si el estudiante ya presento (tiene resultado de) la evaluacion indicada. */
    public boolean existeResultadoParaEstudiante(int idEvaluacion, int idEstudiante) {
        String sql = "SELECT COUNT(*) FROM resultado_evaluacion r "
                   + "INNER JOIN inscripcion i ON r.id_inscripcion = i.id_inscripcion "
                   + "WHERE r.id_evaluacion = ? AND i.id_aprendiz = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idEvaluacion);
            ps.setInt(2, idEstudiante);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "ResultadoEvaluacionDAO.existeResultadoParaEstudiante", e);
        }
        return false;
    }

    public List<ResultadoEvaluacion> buscarPorInscripcion(int idInscripcion) {
        List<ResultadoEvaluacion> lista = new ArrayList<>();
        String sql = "SELECT id_resultado_evaluacion, fecha_realizacion_resultado_evaluacion, nota_resultado_evaluacion, "
                   + "respuesta_texto_resultado_evaluacion, url_audio_resultado_evaluacion, estado_resultado_evaluacion, "
                   + "id_evaluacion, id_inscripcion FROM resultado_evaluacion WHERE id_inscripcion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idInscripcion);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "ResultadoEvaluacionDAO.buscarPorInscripcion", e);
        }
        return lista;
    }

    public List<ResultadoEvaluacion> buscarPorAprendiz(int idAprendiz) {
        List<ResultadoEvaluacion> lista = new ArrayList<>();
        String sql = "SELECT r.id_resultado_evaluacion, r.fecha_realizacion_resultado_evaluacion, r.nota_resultado_evaluacion, "
                   + "r.respuesta_texto_resultado_evaluacion, r.url_audio_resultado_evaluacion, r.estado_resultado_evaluacion, "
                   + "r.id_evaluacion, r.id_inscripcion FROM resultado_evaluacion r "
                   + "INNER JOIN inscripcion i ON r.id_inscripcion = i.id_inscripcion WHERE i.id_aprendiz = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idAprendiz);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "ResultadoEvaluacionDAO.buscarPorAprendiz", e);
        }
        return lista;
    }

    public boolean crearResultadoEvaluacion(ResultadoEvaluacion r) {
        try (Connection conn = Conexion.getConnection()) {
            return crearResultadoEvaluacion(conn, r);
        } catch (SQLException e) {
            LogUtil.error(LOG, "ResultadoEvaluacionDAO.crearResultadoEvaluacion", e);
        }
        return false;
    }

    public boolean crearResultadoEvaluacion(Connection conn, ResultadoEvaluacion r) throws SQLException {
        String sql = "INSERT INTO resultado_evaluacion (fecha_realizacion_resultado_evaluacion, nota_resultado_evaluacion, "
                   + "respuesta_texto_resultado_evaluacion, url_audio_resultado_evaluacion, estado_resultado_evaluacion, "
                   + "id_evaluacion, id_inscripcion) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setTimestamp(1, r.fechaRealizacionResultadoEvaluacion != null ? new Timestamp(r.fechaRealizacionResultadoEvaluacion.getTime()) : new Timestamp(System.currentTimeMillis()));
            ps.setFloat(2, r.notaResultadoEvaluacion);
            ps.setString(3, r.respuestaTextoResultadoEvaluacion);
            ps.setString(4, r.urlAudioResultadoEvaluacion);
            ps.setString(5, r.estadoResultadoEvaluacion != null ? r.estadoResultadoEvaluacion.name() : "PENDIENTE");
            ps.setInt(6, r.idEvaluacion);
            ps.setInt(7, r.idInscripcion);
            if (ps.executeUpdate() == 0) return false;
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) r.setIdResultadoEvaluacion(keys.getInt(1));
            }
            return true;
        }
    }

    public ResultadoEvaluacion buscarPorEvaluacionEInscripcion(int idEvaluacion, int idInscripcion) {
        try (Connection conn = Conexion.getConnection()) {
            return buscarPorEvaluacionEInscripcion(conn, idEvaluacion, idInscripcion);
        } catch (SQLException e) {
            LogUtil.error(LOG, "ResultadoEvaluacionDAO.buscarPorEvaluacionEInscripcion", e);
        }
        return null;
    }

    public ResultadoEvaluacion buscarPorEvaluacionEInscripcion(Connection conn, int idEvaluacion, int idInscripcion)
            throws SQLException {
        String sql = "SELECT id_resultado_evaluacion, fecha_realizacion_resultado_evaluacion, nota_resultado_evaluacion, "
                   + "respuesta_texto_resultado_evaluacion, url_audio_resultado_evaluacion, estado_resultado_evaluacion, "
                   + "id_evaluacion, id_inscripcion FROM resultado_evaluacion "
                   + "WHERE id_evaluacion = ? AND id_inscripcion = ? ORDER BY id_resultado_evaluacion LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idEvaluacion);
            ps.setInt(2, idInscripcion);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        }
        return null;
    }

    public boolean actualizarResultadoEvaluacion(ResultadoEvaluacion r) {
        String sql = "UPDATE resultado_evaluacion SET fecha_realizacion_resultado_evaluacion = ?, nota_resultado_evaluacion = ?, "
                   + "respuesta_texto_resultado_evaluacion = ?, url_audio_resultado_evaluacion = ?, estado_resultado_evaluacion = ?, "
                   + "id_evaluacion = ?, id_inscripcion = ? WHERE id_resultado_evaluacion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, r.fechaRealizacionResultadoEvaluacion != null ? new Timestamp(r.fechaRealizacionResultadoEvaluacion.getTime()) : null);
            ps.setFloat(2, r.notaResultadoEvaluacion);
            ps.setString(3, r.respuestaTextoResultadoEvaluacion);
            ps.setString(4, r.urlAudioResultadoEvaluacion);
            ps.setString(5, r.estadoResultadoEvaluacion != null ? r.estadoResultadoEvaluacion.name() : null);
            ps.setInt(6, r.idEvaluacion);
            ps.setInt(7, r.idInscripcion);
            ps.setInt(8, r.getIdResultadoEvaluacion());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "ResultadoEvaluacionDAO.actualizarResultadoEvaluacion", e);
        }
        return false;
    }

    public boolean eliminarResultadoEvaluacion(int idResultadoEvaluacion) {
        String sql = "DELETE FROM resultado_evaluacion WHERE id_resultado_evaluacion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idResultadoEvaluacion);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "ResultadoEvaluacionDAO.eliminarResultadoEvaluacion", e);
        }
        return false;
    }

    public boolean registrarRespuestaResultadoEvaluacion(int idResultadoEvaluacion, String respuestaResultadoEvaluacion) {
        String sql = "UPDATE resultado_evaluacion SET respuesta_texto_resultado_evaluacion = ? WHERE id_resultado_evaluacion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, respuestaResultadoEvaluacion);
            ps.setInt(2, idResultadoEvaluacion);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "ResultadoEvaluacionDAO.registrarRespuestaResultadoEvaluacion", e);
        }
        return false;
    }

    public boolean asignarNotaResultadoEvaluacion(int idResultadoEvaluacion, float notaResultadoEvaluacion) {
        String sql = "UPDATE resultado_evaluacion SET nota_resultado_evaluacion = ? WHERE id_resultado_evaluacion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setFloat(1, notaResultadoEvaluacion);
            ps.setInt(2, idResultadoEvaluacion);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "ResultadoEvaluacionDAO.asignarNotaResultadoEvaluacion", e);
        }
        return false;
    }

    public boolean ajustarNotaResultadoEvaluacion(int idResultadoEvaluacion, float nuevaNotaResultadoEvaluacion, String motivoResultadoEvaluacion) {
        String sql = "UPDATE resultado_evaluacion SET nota_resultado_evaluacion = ?, estado_resultado_evaluacion = 'EN_REVISION' WHERE id_resultado_evaluacion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setFloat(1, nuevaNotaResultadoEvaluacion);
            ps.setInt(2, idResultadoEvaluacion);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "ResultadoEvaluacionDAO.ajustarNotaResultadoEvaluacion", e);
        }
        return false;
    }

    public boolean aprobadoResultadoEvaluacion(int idResultadoEvaluacion, float umbralResultadoEvaluacion) {
        ResultadoEvaluacion r = buscarPorId(idResultadoEvaluacion);
        return r != null && r.notaResultadoEvaluacion >= umbralResultadoEvaluacion;
    }

    /** Resultados orales EN_REVISION de los cursos del docente (0 = todos, admin). */
    public List<ResultadoOralPendiente> listarOralesPendientes(int idDocente) {
        List<ResultadoOralPendiente> lista = new ArrayList<>();
        String sql = "SELECT r.id_resultado_evaluacion, r.id_evaluacion, r.id_inscripcion, "
                   + "r.nota_resultado_evaluacion, r.estado_resultado_evaluacion, "
                   + "r.fecha_realizacion_resultado_evaluacion, r.respuesta_texto_resultado_evaluacion, "
                   + "u.nombre_usuario, u.email_usuario, cv.titulo_curso_version, t.titulo_tema, "
                   + "e.instrucciones_evaluacion, cv.umbral_aprobacion_curso_version "
                   + "FROM resultado_evaluacion r "
                   + "JOIN evaluacion e ON e.id_evaluacion = r.id_evaluacion "
                   + "JOIN evaluacion_oral eo ON eo.id_evaluacion_oral = e.id_evaluacion "
                   + "JOIN tema t ON t.id_tema = e.id_tema "
                   + "JOIN modulo m ON m.id_modulo = t.id_modulo "
                   + "JOIN curso_version cv ON cv.id_curso_version = m.id_curso_version "
                   + "JOIN curso c ON c.id_curso = cv.id_curso "
                   + "JOIN inscripcion i ON i.id_inscripcion = r.id_inscripcion "
                   + "JOIN usuario u ON u.id_usuario = i.id_aprendiz "
                   + "WHERE r.estado_resultado_evaluacion = 'EN_REVISION' AND e.tipo = 'ORAL' "
                   + "AND (? = 0 OR c.id_docente = ?) "
                   + "ORDER BY r.fecha_realizacion_resultado_evaluacion";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idDocente);
            ps.setInt(2, idDocente);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ResultadoOralPendiente r = new ResultadoOralPendiente();
                    r.idResultado = rs.getInt("id_resultado_evaluacion");
                    r.idEvaluacion = rs.getInt("id_evaluacion");
                    r.idInscripcion = rs.getInt("id_inscripcion");
                    r.notaSugerida = rs.getFloat("nota_resultado_evaluacion");
                    r.estado = rs.getString("estado_resultado_evaluacion");
                    r.fecha = String.valueOf(rs.getTimestamp("fecha_realizacion_resultado_evaluacion"));
                    r.respuestaTexto = rs.getString("respuesta_texto_resultado_evaluacion");
                    r.estudianteNombre = rs.getString("nombre_usuario");
                    r.estudianteEmail = rs.getString("email_usuario");
                    r.tituloCurso = rs.getString("titulo_curso_version");
                    r.tituloTema = rs.getString("titulo_tema");
                    r.instrucciones = rs.getString("instrucciones_evaluacion");
                    r.umbral = rs.getFloat("umbral_aprobacion_curso_version");
                    lista.add(r);
                }
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "ResultadoEvaluacionDAO.listarOralesPendientes", e);
        }
        return lista;
    }

    /** True si el resultado oral pertenece a un curso del docente. */
    public boolean perteneceADocente(int idResultado, int idDocente) {
        String sql = "SELECT COUNT(*) FROM resultado_evaluacion r "
                   + "JOIN evaluacion e ON e.id_evaluacion = r.id_evaluacion "
                   + "JOIN tema t ON t.id_tema = e.id_tema "
                   + "JOIN modulo m ON m.id_modulo = t.id_modulo "
                   + "JOIN curso_version cv ON cv.id_curso_version = m.id_curso_version "
                   + "JOIN curso c ON c.id_curso = cv.id_curso "
                   + "WHERE r.id_resultado_evaluacion = ? AND c.id_docente = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idResultado);
            ps.setInt(2, idDocente);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "ResultadoEvaluacionDAO.perteneceADocente", e);
        }
        return false;
    }

    /** Confirma la nota de una evaluacion oral pendiente. */
    public boolean resolverRevisionOral(int idResultado, float nota) {
        String sql = "UPDATE resultado_evaluacion r "
                   + "JOIN inscripcion i ON i.id_inscripcion = r.id_inscripcion "
                   + "JOIN curso_version cv ON cv.id_curso_version = i.id_curso_version "
                   + "SET r.nota_resultado_evaluacion = ?, "
                   + "r.estado_resultado_evaluacion = IF(? >= cv.umbral_aprobacion_curso_version, "
                   + "'APROBADO', 'REPROBADO') "
                   + "WHERE r.id_resultado_evaluacion = ? "
                   + "AND r.estado_resultado_evaluacion = 'EN_REVISION'";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setFloat(1, nota);
            ps.setFloat(2, nota);
            ps.setInt(3, idResultado);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            LogUtil.error(LOG, "ResultadoEvaluacionDAO.resolverRevisionOral", e);
        }
        return false;
    }

    private ResultadoEvaluacion mapear(ResultSet rs) throws SQLException {
        ResultadoEvaluacion r = new ResultadoEvaluacion();
        r.setIdResultadoEvaluacion(rs.getInt("id_resultado_evaluacion"));
        r.fechaRealizacionResultadoEvaluacion = rs.getTimestamp("fecha_realizacion_resultado_evaluacion");
        r.notaResultadoEvaluacion = rs.getFloat("nota_resultado_evaluacion");
        r.respuestaTextoResultadoEvaluacion = rs.getString("respuesta_texto_resultado_evaluacion");
        r.urlAudioResultadoEvaluacion = rs.getString("url_audio_resultado_evaluacion");
        try { r.estadoResultadoEvaluacion = EstadoResultado.valueOf(rs.getString("estado_resultado_evaluacion")); } catch (Exception e) {}
        r.idEvaluacion = rs.getInt("id_evaluacion");
        r.idInscripcion = rs.getInt("id_inscripcion");
        return r;
    }
}
