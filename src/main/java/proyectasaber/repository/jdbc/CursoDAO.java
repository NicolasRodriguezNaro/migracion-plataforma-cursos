package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import proyectasaber.domain.Curso;
import proyectasaber.domain.CursoVersion;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

public class CursoDAO {

    private static final Logger LOG = Logger.getLogger(CursoDAO.class.getName());

    public Curso buscarPorId(int idCurso) {
        String sql = "SELECT id_curso, fecha_creacion_curso, activo_curso, precio_curso, id_docente FROM curso WHERE id_curso = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCurso);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "CursoDAO.buscarPorId", e);
        }
        return null;
    }

    public List<Curso> listarTodos() {
        List<Curso> lista = new ArrayList<>();
        String sql = "SELECT id_curso, fecha_creacion_curso, activo_curso, precio_curso, id_docente FROM curso";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
        } catch (SQLException e) {
            LogUtil.error(LOG, "CursoDAO.listarTodos", e);
        }
        return lista;
    }

    public List<Curso> listarPorDocente(int idDocente) {
        List<Curso> lista = new ArrayList<>();
        String sql = "SELECT id_curso, fecha_creacion_curso, activo_curso, precio_curso, id_docente FROM curso WHERE id_docente = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idDocente);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "CursoDAO.listarPorDocente", e);
        }
        return lista;
    }

    public boolean crearCurso(int idDocente, Curso c) {
        String sql = "INSERT INTO curso (fecha_creacion_curso, activo_curso, precio_curso, id_docente) VALUES (?, ?, ?, ?)";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setTimestamp(1, c.fechaCreacionCurso != null ? new Timestamp(c.fechaCreacionCurso.getTime()) : new Timestamp(System.currentTimeMillis()));
            ps.setBoolean(2, c.activoCurso);
            ps.setBigDecimal(3, c.precioCurso != null ? c.precioCurso : java.math.BigDecimal.ZERO);
            ps.setInt(4, idDocente);
            int filas = ps.executeUpdate();
            if (filas > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) c.setIdCurso(keys.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "CursoDAO.crearCurso", e);
        }
        return false;
    }

    public boolean actualizarCurso(Curso c) {
        String sql = "UPDATE curso SET fecha_creacion_curso = ?, activo_curso = ?, precio_curso = ?, id_docente = ? WHERE id_curso = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, c.fechaCreacionCurso != null ? new Timestamp(c.fechaCreacionCurso.getTime()) : null);
            ps.setBoolean(2, c.activoCurso);
            ps.setBigDecimal(3, c.precioCurso != null ? c.precioCurso : java.math.BigDecimal.ZERO);
            ps.setInt(4, c.idDocente);
            ps.setInt(5, c.getIdCurso());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "CursoDAO.actualizarCurso", e);
        }
        return false;
    }

    public boolean eliminarCurso(int idCurso) {
        String sql = "DELETE FROM curso WHERE id_curso = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCurso);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "CursoDAO.eliminarCurso", e);
        }
        return false;
    }

    /**
     * True si el curso tiene historial que no debe perderse al eliminar:
     * inscripciones, certificados, resultados, reportes, retroalimentacion o
     * sesiones orales.
     */
    public boolean tieneHistorialCurso(int idCurso) {
        String sql = "SELECT "
                + "(SELECT COUNT(*) FROM inscripcion i JOIN curso_version cv ON cv.id_curso_version=i.id_curso_version WHERE cv.id_curso=?)"
                + " + (SELECT COUNT(*) FROM certificado ce JOIN curso_version cv ON cv.id_curso_version=ce.id_curso_version WHERE cv.id_curso=?)"
                + " + (SELECT COUNT(*) FROM resultado_evaluacion r JOIN inscripcion i ON i.id_inscripcion=r.id_inscripcion "
                + "    JOIN curso_version cv ON cv.id_curso_version=i.id_curso_version WHERE cv.id_curso=?)"
                + " + (SELECT COUNT(*) FROM reporte_desempeno rp JOIN curso_version cv ON cv.id_curso_version=rp.id_curso_version WHERE cv.id_curso=?)"
                + " + (SELECT COUNT(*) FROM retroalimentacion_curso rt JOIN inscripcion i ON i.id_inscripcion=rt.id_inscripcion "
                + "    JOIN curso_version cv ON cv.id_curso_version=i.id_curso_version WHERE cv.id_curso=?)"
                + " + (SELECT COUNT(*) FROM sesion_evaluacion_oral so JOIN inscripcion i ON i.id_inscripcion=so.id_inscripcion "
                + "    JOIN curso_version cv ON cv.id_curso_version=i.id_curso_version WHERE cv.id_curso=?)";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 1; i <= 6; i++) ps.setInt(i, idCurso);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getLong(1) > 0;
            }
        } catch (SQLException e) {
            // Si no se puede comprobar, se bloquea el borrado por precaucion.
            LogUtil.error(LOG, "CursoDAO.tieneHistorialCurso", e);
            return true;
        }
        return true;
    }

    public boolean activarCurso(int idCurso) {
        String sql = "UPDATE curso SET activo_curso = TRUE WHERE id_curso = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCurso);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "CursoDAO.activarCurso", e);
        }
        return false;
    }

    public boolean desactivarCurso(int idCurso) {
        String sql = "UPDATE curso SET activo_curso = FALSE WHERE id_curso = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCurso);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "CursoDAO.desactivarCurso", e);
        }
        return false;
    }

    public CursoVersion obtenerVersionAprobadaCurso(int idCurso) {
        String sql = "SELECT id_curso_version, numero_version_curso_version, titulo_curso_version, descripcion_curso_version, "
                   + "nivel_dificultad_curso_version, estado_curso_version, fecha_aprobacion_curso_version, "
                   + "umbral_aprobacion_curso_version, id_curso FROM curso_version "
                   + "WHERE id_curso = ? AND estado_curso_version = 'APROBADO' ORDER BY numero_version_curso_version DESC LIMIT 1";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCurso);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    CursoVersion cv = new CursoVersion();
                    cv.setIdCursoVersion(rs.getInt("id_curso_version"));
                    cv.numeroVersionCursoVersion = rs.getInt("numero_version_curso_version");
                    cv.tituloCursoVersion = rs.getString("titulo_curso_version");
                    cv.descripcionCursoVersion = rs.getString("descripcion_curso_version");
                    cv.nivelDificultadCursoVersion = rs.getString("nivel_dificultad_curso_version");
                    cv.fechaAprobacionCursoVersion = rs.getTimestamp("fecha_aprobacion_curso_version");
                    cv.umbralAprobacionCursoVersion = rs.getFloat("umbral_aprobacion_curso_version");
                    cv.idCurso = rs.getInt("id_curso");
                    try { cv.estadoCursoVersion = proyectasaber.domain.enums.EstadoCursoVersion.valueOf(rs.getString("estado_curso_version")); } catch (Exception ex) {}
                    return cv;
                }
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "CursoDAO.obtenerVersionAprobadaCurso", e);
        }
        return null;
    }

    public int contarCursosActivos(int idDocente) {
        String sql = "SELECT COUNT(*) FROM curso WHERE id_docente = ? AND activo_curso = 1";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idDocente);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "CursoDAO.contarCursosActivos", e);
        }
        return 0;
    }

    public int contarInscritosTotales(int idDocente) {
        String sql = "SELECT COUNT(*) FROM inscripcion i "
                   + "INNER JOIN curso_version cv ON i.id_curso_version = cv.id_curso_version "
                   + "INNER JOIN curso c ON cv.id_curso = c.id_curso "
                   + "WHERE c.id_docente = ? AND c.activo_curso = 1";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idDocente);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "CursoDAO.contarInscritosTotales", e);
        }
        return 0;
    }

    public float promedioProgresoInscripciones(int idDocente) {
        String sql = "SELECT AVG(i.progreso_porcentaje_inscripcion) FROM inscripcion i "
                   + "INNER JOIN curso_version cv ON i.id_curso_version = cv.id_curso_version "
                   + "INNER JOIN curso c ON cv.id_curso = c.id_curso "
                   + "WHERE c.id_docente = ? AND c.activo_curso = 1";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idDocente);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getFloat(1);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "CursoDAO.promedioProgresoInscripciones", e);
        }
        return 0f;
    }

    public int contarCertificados(int idDocente) {
        String sql = "SELECT COUNT(*) FROM certificado ce "
                   + "INNER JOIN curso_version cv ON ce.id_curso_version = cv.id_curso_version "
                   + "INNER JOIN curso c ON cv.id_curso = c.id_curso "
                   + "WHERE c.id_docente = ? AND c.activo_curso = 1";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idDocente);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "CursoDAO.contarCertificados", e);
        }
        return 0;
    }

    private Curso mapear(ResultSet rs) throws SQLException {
        Curso c = new Curso();
        c.setIdCurso(rs.getInt("id_curso"));
        c.fechaCreacionCurso = rs.getTimestamp("fecha_creacion_curso");
        c.activoCurso = rs.getBoolean("activo_curso");
        c.precioCurso = rs.getBigDecimal("precio_curso");
        if (c.precioCurso == null) c.precioCurso = java.math.BigDecimal.ZERO;
        c.idDocente = rs.getInt("id_docente");
        return c;
    }
}
