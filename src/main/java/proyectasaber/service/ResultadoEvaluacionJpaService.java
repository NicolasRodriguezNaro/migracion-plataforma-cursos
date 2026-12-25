package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.domain.ResultadoEvaluacion;
import proyectasaber.domain.ResultadoOralPendiente;
import proyectasaber.domain.enums.EstadoResultado;
import proyectasaber.repository.jpa.ResultadoEvaluacionRepository;
import proyectasaber.util.LogUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.logging.Logger;

/**
 * Persistencia de resultados de evaluacion sobre Spring Data JPA. Conserva
 * las variantes con Connection para participar en las transacciones JDBC
 * existentes de SesionOralService.
 */
@Service
public class ResultadoEvaluacionJpaService {

    private static final Logger LOG = Logger.getLogger(ResultadoEvaluacionJpaService.class.getName());

    private final ResultadoEvaluacionRepository repository;

    public ResultadoEvaluacionJpaService(ResultadoEvaluacionRepository repository) {
        this.repository = repository;
    }

    public ResultadoEvaluacion buscarPorId(int idResultadoEvaluacion) {
        try {
            return repository.findById(idResultadoEvaluacion).orElse(null);
        } catch (Exception e) {
            LogUtil.error(LOG, "ResultadoEvaluacionJpaService.buscarPorId", e);
            return null;
        }
    }

    /** True si el estudiante ya presento (tiene resultado de) la evaluacion indicada. */
    public boolean existeResultadoParaEstudiante(int idEvaluacion, int idEstudiante) {
        try {
            return repository.contarPorEvaluacionYEstudiante(idEvaluacion, idEstudiante) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "ResultadoEvaluacionJpaService.existeResultadoParaEstudiante", e);
            return false;
        }
    }

    public List<ResultadoEvaluacion> buscarPorInscripcion(int idInscripcion) {
        try {
            return repository.buscarPorInscripcion(idInscripcion);
        } catch (Exception e) {
            LogUtil.error(LOG, "ResultadoEvaluacionJpaService.buscarPorInscripcion", e);
            return new ArrayList<>();
        }
    }

    public List<ResultadoEvaluacion> buscarPorAprendiz(int idAprendiz) {
        try {
            return repository.buscarPorAprendiz(idAprendiz);
        } catch (Exception e) {
            LogUtil.error(LOG, "ResultadoEvaluacionJpaService.buscarPorAprendiz", e);
            return new ArrayList<>();
        }
    }

    public boolean crearResultadoEvaluacion(ResultadoEvaluacion r) {
        if (r == null) return false;
        try {
            if (r.fechaRealizacionResultadoEvaluacion == null) {
                r.fechaRealizacionResultadoEvaluacion = new Date();
            }
            if (r.estadoResultadoEvaluacion == null) {
                r.estadoResultadoEvaluacion = EstadoResultado.PENDIENTE;
            }
            ResultadoEvaluacion guardado = repository.saveAndFlush(r);
            if (guardado != null) {
                r.setIdResultadoEvaluacion(guardado.getIdResultadoEvaluacion());
                return true;
            }
        } catch (Exception e) {
            LogUtil.error(LOG, "ResultadoEvaluacionJpaService.crearResultadoEvaluacion", e);
        }
        return false;
    }

    /** Inserta el resultado participando en la transaccion JDBC del llamador. */
    public boolean crearResultadoEvaluacion(Connection conn, ResultadoEvaluacion r) throws SQLException {
        String sql = "INSERT INTO resultado_evaluacion (fecha_realizacion_resultado_evaluacion, nota_resultado_evaluacion, "
                + "respuesta_texto_resultado_evaluacion, url_audio_resultado_evaluacion, estado_resultado_evaluacion, "
                + "id_evaluacion, id_inscripcion) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setTimestamp(1, r.fechaRealizacionResultadoEvaluacion != null
                    ? new Timestamp(r.fechaRealizacionResultadoEvaluacion.getTime())
                    : new Timestamp(System.currentTimeMillis()));
            ps.setFloat(2, r.notaResultadoEvaluacion);
            ps.setString(3, r.respuestaTextoResultadoEvaluacion);
            ps.setString(4, r.urlAudioResultadoEvaluacion);
            ps.setString(5, r.estadoResultadoEvaluacion != null
                    ? r.estadoResultadoEvaluacion.name() : "PENDIENTE");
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
        try {
            List<ResultadoEvaluacion> lista = repository.buscarPorEvaluacionEInscripcion(idEvaluacion, idInscripcion);
            return lista.isEmpty() ? null : lista.get(0);
        } catch (Exception e) {
            LogUtil.error(LOG, "ResultadoEvaluacionJpaService.buscarPorEvaluacionEInscripcion", e);
            return null;
        }
    }

    /** Busca el resultado dentro de la transaccion JDBC del llamador. */
    public ResultadoEvaluacion buscarPorEvaluacionEInscripcion(Connection conn,
            int idEvaluacion, int idInscripcion) throws SQLException {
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
        if (r == null) return false;
        try {
            return repository.actualizarCampos(
                    r.getIdResultadoEvaluacion(), r.fechaRealizacionResultadoEvaluacion,
                    r.notaResultadoEvaluacion, r.respuestaTextoResultadoEvaluacion,
                    r.urlAudioResultadoEvaluacion, r.estadoResultadoEvaluacion,
                    r.idEvaluacion, r.idInscripcion) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "ResultadoEvaluacionJpaService.actualizarResultadoEvaluacion", e);
            return false;
        }
    }

    public boolean eliminarResultadoEvaluacion(int idResultadoEvaluacion) {
        try {
            if (!repository.existsById(idResultadoEvaluacion)) return false;
            repository.deleteById(idResultadoEvaluacion);
            return true;
        } catch (Exception e) {
            LogUtil.error(LOG, "ResultadoEvaluacionJpaService.eliminarResultadoEvaluacion", e);
            return false;
        }
    }

    public boolean registrarRespuestaResultadoEvaluacion(int idResultadoEvaluacion,
            String respuestaResultadoEvaluacion) {
        try {
            return repository.actualizarRespuesta(idResultadoEvaluacion,
                    respuestaResultadoEvaluacion) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "ResultadoEvaluacionJpaService.registrarRespuestaResultadoEvaluacion", e);
            return false;
        }
    }

    public boolean asignarNotaResultadoEvaluacion(int idResultadoEvaluacion, float notaResultadoEvaluacion) {
        try {
            return repository.actualizarNota(idResultadoEvaluacion, notaResultadoEvaluacion) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "ResultadoEvaluacionJpaService.asignarNotaResultadoEvaluacion", e);
            return false;
        }
    }

    public boolean ajustarNotaResultadoEvaluacion(int idResultadoEvaluacion,
            float nuevaNotaResultadoEvaluacion, String motivoResultadoEvaluacion) {
        try {
            return repository.ajustarNota(idResultadoEvaluacion, nuevaNotaResultadoEvaluacion) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "ResultadoEvaluacionJpaService.ajustarNotaResultadoEvaluacion", e);
            return false;
        }
    }

    public boolean aprobadoResultadoEvaluacion(int idResultadoEvaluacion, float umbralResultadoEvaluacion) {
        ResultadoEvaluacion r = buscarPorId(idResultadoEvaluacion);
        return r != null && r.notaResultadoEvaluacion >= umbralResultadoEvaluacion;
    }

    /** Resultados orales EN_REVISION de los cursos del docente (0 = todos, admin). */
    public List<ResultadoOralPendiente> listarOralesPendientes(int idDocente) {
        List<ResultadoOralPendiente> lista = new ArrayList<>();
        try {
            for (Object[] fila : repository.listarOralesPendientes(idDocente)) {
                ResultadoOralPendiente r = new ResultadoOralPendiente();
                r.idResultado = entero(fila[0]);
                r.idEvaluacion = entero(fila[1]);
                r.idInscripcion = entero(fila[2]);
                r.notaSugerida = flotante(fila[3]);
                r.estado = texto(fila[4]);
                r.fecha = fechaTexto(fila[5]);
                r.respuestaTexto = texto(fila[6]);
                r.estudianteNombre = texto(fila[7]);
                r.estudianteEmail = texto(fila[8]);
                r.tituloCurso = texto(fila[9]);
                r.tituloTema = texto(fila[10]);
                r.instrucciones = texto(fila[11]);
                r.umbral = flotante(fila[12]);
                lista.add(r);
            }
        } catch (Exception e) {
            LogUtil.error(LOG, "ResultadoEvaluacionJpaService.listarOralesPendientes", e);
        }
        return lista;
    }

    /** True si el resultado oral pertenece a un curso del docente. */
    public boolean perteneceADocente(int idResultado, int idDocente) {
        try {
            return repository.contarPertenenciaDocente(idResultado, idDocente) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "ResultadoEvaluacionJpaService.perteneceADocente", e);
            return false;
        }
    }

    /** Confirma la nota de una evaluacion oral pendiente. */
    public boolean resolverRevisionOral(int idResultado, float nota) {
        try {
            return repository.resolverRevisionOral(idResultado, nota) == 1;
        } catch (Exception e) {
            LogUtil.error(LOG, "ResultadoEvaluacionJpaService.resolverRevisionOral", e);
            return false;
        }
    }

    private static int entero(Object o) {
        return o instanceof Number n ? n.intValue() : 0;
    }

    private static float flotante(Object o) {
        return o instanceof Number n ? n.floatValue() : 0f;
    }

    private static String texto(Object o) {
        return o != null ? String.valueOf(o) : null;
    }

    private static String fechaTexto(Object o) {
        if (o == null) return "null";
        if (o instanceof Timestamp ts) return String.valueOf(ts);
        if (o instanceof LocalDateTime ldt) return String.valueOf(Timestamp.valueOf(ldt));
        return String.valueOf(o);
    }

    private ResultadoEvaluacion mapear(ResultSet rs) throws SQLException {
        ResultadoEvaluacion r = new ResultadoEvaluacion();
        r.setIdResultadoEvaluacion(rs.getInt("id_resultado_evaluacion"));
        r.fechaRealizacionResultadoEvaluacion = rs.getTimestamp("fecha_realizacion_resultado_evaluacion");
        r.notaResultadoEvaluacion = rs.getFloat("nota_resultado_evaluacion");
        r.respuestaTextoResultadoEvaluacion = rs.getString("respuesta_texto_resultado_evaluacion");
        r.urlAudioResultadoEvaluacion = rs.getString("url_audio_resultado_evaluacion");
        try {
            r.estadoResultadoEvaluacion = EstadoResultado.valueOf(
                    rs.getString("estado_resultado_evaluacion"));
        } catch (Exception e) { }
        r.idEvaluacion = rs.getInt("id_evaluacion");
        r.idInscripcion = rs.getInt("id_inscripcion");
        return r;
    }
}
