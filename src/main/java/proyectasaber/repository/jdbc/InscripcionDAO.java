package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import proyectasaber.domain.Inscripcion;
import proyectasaber.domain.enums.EstadoInscripcion;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

public class InscripcionDAO {

    private static final Logger LOG = Logger.getLogger(InscripcionDAO.class.getName());

    public Inscripcion buscarPorId(int idInscripcion) {
        String sql = "SELECT id_inscripcion, fecha_inscripcion, estado_inscripcion, progreso_porcentaje_inscripcion, "
                   + "temas_completados_inscripcion, id_aprendiz, id_curso_version FROM inscripcion WHERE id_inscripcion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idInscripcion);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "InscripcionDAO.buscarPorId", e);
        }
        return null;
    }

    public List<Inscripcion> buscarPorAprendiz(int idAprendiz) {
        List<Inscripcion> lista = new ArrayList<>();
        String sql = "SELECT id_inscripcion, fecha_inscripcion, estado_inscripcion, progreso_porcentaje_inscripcion, "
                   + "temas_completados_inscripcion, id_aprendiz, id_curso_version FROM inscripcion WHERE id_aprendiz = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idAprendiz);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "InscripcionDAO.buscarPorAprendiz", e);
        }
        return lista;
    }

    public List<Inscripcion> buscarPorCursoVersion(int idCursoVersion) {
        List<Inscripcion> lista = new ArrayList<>();
        String sql = "SELECT id_inscripcion, fecha_inscripcion, estado_inscripcion, progreso_porcentaje_inscripcion, "
                   + "temas_completados_inscripcion, id_aprendiz, id_curso_version FROM inscripcion WHERE id_curso_version = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCursoVersion);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "InscripcionDAO.buscarPorCursoVersion", e);
        }
        return lista;
    }

    public Inscripcion buscarPorAprendizYCursoVersion(int idAprendiz, int idCursoVersion) {
        String sql = "SELECT id_inscripcion, fecha_inscripcion, estado_inscripcion, progreso_porcentaje_inscripcion, "
                   + "temas_completados_inscripcion, id_aprendiz, id_curso_version FROM inscripcion "
                   + "WHERE id_aprendiz = ? AND id_curso_version = ? LIMIT 1";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idAprendiz);
            ps.setInt(2, idCursoVersion);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "InscripcionDAO.buscarPorAprendizYCursoVersion", e);
        }
        return null;
    }

    public boolean crearInscripcion(int idAprendiz, int idCursoVersion) {
        String sql = "INSERT INTO inscripcion (fecha_inscripcion, estado_inscripcion, progreso_porcentaje_inscripcion, "
                   + "temas_completados_inscripcion, id_aprendiz, id_curso_version) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setTimestamp(1, new Timestamp(System.currentTimeMillis()));
            ps.setString(2, "EN_CURSO");
            ps.setFloat(3, 0f);
            ps.setInt(4, 0);
            ps.setInt(5, idAprendiz);
            ps.setInt(6, idCursoVersion);
            int filas = ps.executeUpdate();
            if (filas > 0) return true;
        } catch (SQLException e) {
            LogUtil.error(LOG, "InscripcionDAO.crearInscripcion", e);
        }
        return false;
    }

    public boolean crearInscripcion(Inscripcion i) {
        String sql = "INSERT INTO inscripcion (fecha_inscripcion, estado_inscripcion, progreso_porcentaje_inscripcion, "
                   + "temas_completados_inscripcion, id_aprendiz, id_curso_version) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setTimestamp(1, i.fechaInscripcion != null ? new Timestamp(i.fechaInscripcion.getTime()) : new Timestamp(System.currentTimeMillis()));
            ps.setString(2, i.estadoInscripcion != null ? i.estadoInscripcion.name() : "EN_CURSO");
            ps.setFloat(3, i.progresoPorcentajeInscripcion);
            ps.setInt(4, i.temasCompletadosInscripcion);
            ps.setInt(5, i.idAprendiz);
            ps.setInt(6, i.idCursoVersion);
            int filas = ps.executeUpdate();
            if (filas > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) i.setIdInscripcion(keys.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "InscripcionDAO.crearInscripcion", e);
        }
        return false;
    }

    public boolean actualizarInscripcion(Inscripcion i) {
        String sql = "UPDATE inscripcion SET fecha_inscripcion = ?, estado_inscripcion = ?, "
                   + "progreso_porcentaje_inscripcion = ?, temas_completados_inscripcion = ?, "
                   + "id_aprendiz = ?, id_curso_version = ? WHERE id_inscripcion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, i.fechaInscripcion != null ? new Timestamp(i.fechaInscripcion.getTime()) : null);
            ps.setString(2, i.estadoInscripcion != null ? i.estadoInscripcion.name() : null);
            ps.setFloat(3, i.progresoPorcentajeInscripcion);
            ps.setInt(4, i.temasCompletadosInscripcion);
            ps.setInt(5, i.idAprendiz);
            ps.setInt(6, i.idCursoVersion);
            ps.setInt(7, i.getIdInscripcion());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "InscripcionDAO.actualizarInscripcion", e);
        }
        return false;
    }

    public boolean eliminarInscripcion(int idInscripcion) {
        String sql = "DELETE FROM inscripcion WHERE id_inscripcion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idInscripcion);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "InscripcionDAO.eliminarInscripcion", e);
        }
        return false;
    }

    public boolean actualizarProgresoInscripcion(int idInscripcion, int temasCompletadosInscripcion) {
        float progreso = calcularProgresoInscripcion(idInscripcion, temasCompletadosInscripcion);
        String sql = "UPDATE inscripcion SET temas_completados_inscripcion = ?, progreso_porcentaje_inscripcion = ? WHERE id_inscripcion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, temasCompletadosInscripcion);
            ps.setFloat(2, progreso);
            ps.setInt(3, idInscripcion);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "InscripcionDAO.actualizarProgresoInscripcion", e);
        }
        return false;
    }

    public float calcularProgresoInscripcion(int idInscripcion) {
        Inscripcion i = buscarPorId(idInscripcion);
        if (i == null) return 0f;
        return calcularProgresoInscripcion(idInscripcion, i.temasCompletadosInscripcion);
    }

    private float calcularProgresoInscripcion(int idInscripcion, int temasCompletados) {
        Inscripcion i = buscarPorId(idInscripcion);
        if (i == null) return 0f;
        int totalTemas = contarTemasDeCursoVersion(i.idCursoVersion);
        if (totalTemas == 0) return 0f;
        return Math.round((temasCompletados * 100f) / totalTemas);
    }

    private int contarTemasDeCursoVersion(int idCursoVersion) {
        String sql = "SELECT COUNT(*) FROM tema t "
                   + "INNER JOIN modulo m ON t.id_modulo = m.id_modulo "
                   + "WHERE m.id_curso_version = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCursoVersion);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "InscripcionDAO.contarTemasDeCursoVersion", e);
        }
        return 0;
    }

    public boolean cumpleUmbralInscripcion(int idInscripcion) {
        Inscripcion i = buscarPorId(idInscripcion);
        if (i == null) return false;
        Float umbral = obtenerUmbralCursoVersion(i.idCursoVersion);
        if (umbral == null) return false;
        return i.progresoPorcentajeInscripcion >= umbral;
    }

    private Float obtenerUmbralCursoVersion(int idCursoVersion) {
        String sql = "SELECT umbral_aprobacion_curso_version FROM curso_version WHERE id_curso_version = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCursoVersion);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getFloat(1);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "InscripcionDAO.obtenerUmbralCursoVersion", e);
        }
        return null;
    }

    public boolean finalizarInscripcion(int idInscripcion) {
        if (!estaCursoCompletado(idInscripcion)) return false;
        String sql = "UPDATE inscripcion SET estado_inscripcion = 'COMPLETADO', progreso_porcentaje_inscripcion = 100 WHERE id_inscripcion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idInscripcion);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "InscripcionDAO.finalizarInscripcion", e);
        }
        return false;
    }

    // ===== Registro real de temas completados (CU-010: lo dispara la evaluacion aprobada) =====

    /** JAVA-002: el tema debe pertenecer a la version de la inscripcion. */
    public boolean temaPerteneceAInscripcion(int idInscripcion, int idTema) {
        String sql = "SELECT 1 FROM tema t "
                + "JOIN modulo m ON m.id_modulo = t.id_modulo "
                + "JOIN inscripcion i ON i.id_inscripcion = ? "
                + "AND i.id_curso_version = m.id_curso_version "
                + "WHERE t.id_tema = ? LIMIT 1";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idInscripcion);
            ps.setInt(2, idTema);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "InscripcionDAO.temaPerteneceAInscripcion", e);
        }
        return false;
    }

    /** Marca un tema como completado para la inscripcion (idempotente). */
    public boolean marcarTemaCompletado(int idInscripcion, int idTema) {
        if (!temaPerteneceAInscripcion(idInscripcion, idTema)) return false;
        String sql = "INSERT INTO tema_completado (id_inscripcion, id_tema) VALUES (?, ?) "
                + "ON DUPLICATE KEY UPDATE fecha_completado_tema = fecha_completado_tema";
        try (Connection conn = Conexion.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, idInscripcion);
                ps.setInt(2, idTema);
                ps.executeUpdate();
                return true;
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "InscripcionDAO.marcarTemaCompletado", e);
        }
        return false;
    }

    public int contarTemasCompletados(int idInscripcion) {
        // Solo cuenta temas de la version de la inscripcion. Filas invalidas
        // de datos antiguos no inflan el progreso.
        String sql = "SELECT COUNT(DISTINCT tc.id_tema) "
                + "FROM tema_completado tc "
                + "JOIN tema t ON t.id_tema = tc.id_tema "
                + "JOIN modulo m ON m.id_modulo = t.id_modulo "
                + "JOIN inscripcion i ON i.id_inscripcion = tc.id_inscripcion "
                + "AND i.id_curso_version = m.id_curso_version "
                + "WHERE tc.id_inscripcion = ?";
        try (Connection conn = Conexion.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, idInscripcion);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "InscripcionDAO.contarTemasCompletados", e);
        }
        return 0;
    }

    /**
     * Recalcula el progreso de la inscripcion en el servidor a partir de los
     * temas realmente completados (nunca de datos enviados por el cliente).
     * Si llega al 100% la inscripcion pasa a COMPLETADO.
     */
    public float recalcularProgresoInscripcion(int idInscripcion) {
        Inscripcion i = buscarPorId(idInscripcion);
        if (i == null) return 0f;
        int completados = contarTemasCompletados(idInscripcion);
        int total = contarTemasDeCursoVersion(i.idCursoVersion);
        float progreso = total == 0 ? 0f : Math.round((completados * 100f) / total);
        if (progreso > 100f) progreso = 100f;
        String sql = "UPDATE inscripcion SET temas_completados_inscripcion = ?, progreso_porcentaje_inscripcion = ?, "
                + "estado_inscripcion = CASE "
                + "  WHEN ? >= 100 THEN 'COMPLETADO' "
                + "  WHEN estado_inscripcion = 'COMPLETADO' THEN 'EN_CURSO' "
                + "  ELSE estado_inscripcion END "
                + "WHERE id_inscripcion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, completados);
            ps.setFloat(2, progreso);
            ps.setFloat(3, progreso);
            ps.setInt(4, idInscripcion);
            ps.executeUpdate();
        } catch (SQLException e) {
            LogUtil.error(LOG, "InscripcionDAO.recalcularProgresoInscripcion", e);
        }
        return progreso;
    }

    public boolean puedeCertificarseInscripcion(int idInscripcion) {
        Inscripcion i = buscarPorId(idInscripcion);
        if (i == null) return false;
        int total = contarTemasDeCursoVersion(i.idCursoVersion);
        int completados = contarTemasCompletados(idInscripcion);
        if (total <= 0 || completados < total) return false;
        Float umbral = obtenerUmbralCursoVersion(i.idCursoVersion);
        if (umbral == null) return false;
        float progreso = Math.round((completados * 100f) / total);
        return progreso >= umbral;
    }

    /** JAVA-002: el curso esta realmente completo solo con temas de su version. */
    public boolean estaCursoCompletado(int idInscripcion) {
        Inscripcion i = buscarPorId(idInscripcion);
        if (i == null) return false;
        int total = contarTemasDeCursoVersion(i.idCursoVersion);
        int completados = contarTemasCompletados(idInscripcion);
        return total > 0 && completados >= total;
    }

    private Inscripcion mapear(ResultSet rs) throws SQLException {
        Inscripcion i = new Inscripcion();
        i.setIdInscripcion(rs.getInt("id_inscripcion"));
        i.fechaInscripcion = rs.getTimestamp("fecha_inscripcion");
        try { i.estadoInscripcion = EstadoInscripcion.valueOf(rs.getString("estado_inscripcion")); } catch (Exception e) {}
        i.progresoPorcentajeInscripcion = rs.getFloat("progreso_porcentaje_inscripcion");
        i.temasCompletadosInscripcion = rs.getInt("temas_completados_inscripcion");
        i.idAprendiz = rs.getInt("id_aprendiz");
        i.idCursoVersion = rs.getInt("id_curso_version");
        return i;
    }
}
