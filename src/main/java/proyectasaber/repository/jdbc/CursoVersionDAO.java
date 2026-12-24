package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import proyectasaber.domain.CursoVersion;
import proyectasaber.domain.enums.EstadoCursoVersion;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

public class CursoVersionDAO {

    private static final Logger LOG = Logger.getLogger(CursoVersionDAO.class.getName());

    public CursoVersion buscarPorId(int idCursoVersion) {
        String sql = "SELECT id_curso_version, numero_version_curso_version, titulo_curso_version, descripcion_curso_version, "
                   + "nivel_dificultad_curso_version, estado_curso_version, fecha_aprobacion_curso_version, "
                   + "umbral_aprobacion_curso_version, id_curso FROM curso_version WHERE id_curso_version = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCursoVersion);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "CursoVersionDAO.buscarPorId", e);
        }
        return null;
    }

    public List<CursoVersion> buscarPorCurso(int idCurso) {
        List<CursoVersion> lista = new ArrayList<>();
        String sql = "SELECT id_curso_version, numero_version_curso_version, titulo_curso_version, descripcion_curso_version, "
                   + "nivel_dificultad_curso_version, estado_curso_version, fecha_aprobacion_curso_version, "
                   + "umbral_aprobacion_curso_version, id_curso FROM curso_version WHERE id_curso = ? "
                   + "ORDER BY numero_version_curso_version DESC";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCurso);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "CursoVersionDAO.buscarPorCurso", e);
        }
        return lista;
    }

    public List<CursoVersion> listarAprobadas() {
        return listarPorEstado("APROBADO");
    }

    /** True si el curso tiene al menos una version aprobada (requisito para activarlo, CU-031). */
    public boolean tieneVersionAprobada(int idCurso) {
        String sql = "SELECT COUNT(*) FROM curso_version WHERE id_curso = ? AND estado_curso_version = 'APROBADO'";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCurso);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "CursoVersionDAO.tieneVersionAprobada", e);
        }
        return false;
    }

    public List<CursoVersion> listarTodas() {
        return listarPorEstado(null);
    }

    private List<CursoVersion> listarPorEstado(String estado) {
        List<CursoVersion> lista = new ArrayList<>();
        String sql = "SELECT id_curso_version, numero_version_curso_version, titulo_curso_version, descripcion_curso_version, "
                   + "nivel_dificultad_curso_version, estado_curso_version, fecha_aprobacion_curso_version, "
                   + "umbral_aprobacion_curso_version, id_curso FROM curso_version";
        if (estado != null) sql += " WHERE estado_curso_version = ?";
        sql += " ORDER BY id_curso_version DESC";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (estado != null) ps.setString(1, estado);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "CursoVersionDAO.listarPorEstado", e);
        }
        return lista;
    }

    public boolean crearCursoVersion(int idCurso, CursoVersion cv) {
        String sql = "INSERT INTO curso_version (numero_version_curso_version, titulo_curso_version, descripcion_curso_version, "
                   + "nivel_dificultad_curso_version, estado_curso_version, fecha_aprobacion_curso_version, "
                   + "umbral_aprobacion_curso_version, id_curso) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, cv.numeroVersionCursoVersion);
            ps.setString(2, cv.tituloCursoVersion);
            ps.setString(3, cv.descripcionCursoVersion);
            ps.setString(4, cv.nivelDificultadCursoVersion);
            ps.setString(5, cv.estadoCursoVersion != null ? cv.estadoCursoVersion.name() : "PENDIENTE");
            ps.setTimestamp(6, cv.fechaAprobacionCursoVersion != null ? new Timestamp(cv.fechaAprobacionCursoVersion.getTime()) : null);
            ps.setFloat(7, cv.umbralAprobacionCursoVersion);
            ps.setInt(8, idCurso);
            int filas = ps.executeUpdate();
            if (filas > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) cv.setIdCursoVersion(keys.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "CursoVersionDAO.crearCursoVersion", e);
        }
        return false;
    }

    public boolean actualizarCursoVersion(CursoVersion cv) {
        String sql = "UPDATE curso_version SET numero_version_curso_version = ?, titulo_curso_version = ?, "
                   + "descripcion_curso_version = ?, nivel_dificultad_curso_version = ?, estado_curso_version = ?, "
                   + "fecha_aprobacion_curso_version = ?, umbral_aprobacion_curso_version = ?, id_curso = ? "
                   + "WHERE id_curso_version = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, cv.numeroVersionCursoVersion);
            ps.setString(2, cv.tituloCursoVersion);
            ps.setString(3, cv.descripcionCursoVersion);
            ps.setString(4, cv.nivelDificultadCursoVersion);
            ps.setString(5, cv.estadoCursoVersion != null ? cv.estadoCursoVersion.name() : null);
            ps.setTimestamp(6, cv.fechaAprobacionCursoVersion != null ? new Timestamp(cv.fechaAprobacionCursoVersion.getTime()) : null);
            ps.setFloat(7, cv.umbralAprobacionCursoVersion);
            ps.setInt(8, cv.idCurso);
            ps.setInt(9, cv.getIdCursoVersion());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "CursoVersionDAO.actualizarCursoVersion", e);
        }
        return false;
    }

    public boolean eliminarCursoVersion(int idCursoVersion) {
        String sql = "DELETE FROM curso_version WHERE id_curso_version = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCursoVersion);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "CursoVersionDAO.eliminarCursoVersion", e);
        }
        return false;
    }

    public boolean asignarCursoVersion(int idCursoVersion, int idCurso) {
        String sql = "UPDATE curso_version SET id_curso = ? WHERE id_curso_version = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCurso);
            ps.setInt(2, idCursoVersion);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "CursoVersionDAO.asignarCursoVersion", e);
        }
        return false;
    }

    public boolean desasignarCursoVersion(int idCursoVersion) {
        String sql = "UPDATE curso_version SET id_curso = NULL WHERE id_curso_version = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCursoVersion);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "CursoVersionDAO.desasignarCursoVersion", e);
        }
        return false;
    }

    public boolean actualizarUmbralCursoVersion(int idCursoVersion, float umbralCursoVersion) {
        String sql = "UPDATE curso_version SET umbral_aprobacion_curso_version = ? WHERE id_curso_version = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setFloat(1, umbralCursoVersion);
            ps.setInt(2, idCursoVersion);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "CursoVersionDAO.actualizarUmbralCursoVersion", e);
        }
        return false;
    }

    public boolean aprobarCursoVersion(int idCursoVersion) {
        String sql = "UPDATE curso_version SET estado_curso_version = 'APROBADO', fecha_aprobacion_curso_version = NOW() WHERE id_curso_version = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCursoVersion);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "CursoVersionDAO.aprobarCursoVersion", e);
        }
        return false;
    }

    public boolean devolverAPendienteCursoVersion(int idCursoVersion) {
        String sql = "UPDATE curso_version SET estado_curso_version = 'PENDIENTE', fecha_aprobacion_curso_version = NULL WHERE id_curso_version = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCursoVersion);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "CursoVersionDAO.devolverAPendienteCursoVersion", e);
        }
        return false;
    }

    public boolean enviarARevisionCursoVersion(int idCursoVersion) {
        String sql = "UPDATE curso_version SET estado_curso_version = 'PENDIENTE', fecha_aprobacion_curso_version = NULL WHERE id_curso_version = ? AND estado_curso_version = 'BORRADOR'";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCursoVersion);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "CursoVersionDAO.enviarARevisionCursoVersion", e);
        }
        return false;
    }

    public boolean marcarBorradorCursoVersion(int idCursoVersion) {
        String sql = "UPDATE curso_version SET estado_curso_version = 'BORRADOR', fecha_aprobacion_curso_version = NULL WHERE id_curso_version = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCursoVersion);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "CursoVersionDAO.marcarBorradorCursoVersion", e);
        }
        return false;
    }

    public boolean estaAprobadoCursoVersion(int idCursoVersion) {
        CursoVersion cv = buscarPorId(idCursoVersion);
        return cv != null && cv.estadoCursoVersion == EstadoCursoVersion.APROBADO;
    }

    public String obtenerContextoIACursoVersion(int idCursoVersion) {
        CursoVersion cv = buscarPorId(idCursoVersion);
        if (cv == null) return "";
        StringBuilder sb = new StringBuilder();
        sb.append("Curso: ").append(cv.tituloCursoVersion).append("\n");
        sb.append("Descripcion: ").append(cv.descripcionCursoVersion).append("\n");
        sb.append("Nivel: ").append(cv.nivelDificultadCursoVersion).append("\n");
        return sb.toString();
    }

    private CursoVersion mapear(ResultSet rs) throws SQLException {
        CursoVersion cv = new CursoVersion();
        cv.setIdCursoVersion(rs.getInt("id_curso_version"));
        cv.numeroVersionCursoVersion = rs.getInt("numero_version_curso_version");
        cv.tituloCursoVersion = rs.getString("titulo_curso_version");
        cv.descripcionCursoVersion = rs.getString("descripcion_curso_version");
        cv.nivelDificultadCursoVersion = rs.getString("nivel_dificultad_curso_version");
        try { cv.estadoCursoVersion = EstadoCursoVersion.valueOf(rs.getString("estado_curso_version")); } catch (Exception e) {}
        cv.fechaAprobacionCursoVersion = rs.getTimestamp("fecha_aprobacion_curso_version");
        cv.umbralAprobacionCursoVersion = rs.getFloat("umbral_aprobacion_curso_version");
        cv.idCurso = rs.getInt("id_curso");
        return cv;
    }
}
