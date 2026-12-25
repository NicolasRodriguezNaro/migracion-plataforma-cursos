package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.*;

/**
 * Consultas de propiedad para autorizacion. Devuelve null/false si no puede
 * resolver la relacion: la autorizacion falla cerrada.
 */
public class AutorizacionDAO {

    public Integer docenteDeCurso(int cursoId) {
        return entero("SELECT id_docente FROM curso WHERE id_curso = ?", cursoId);
    }

    public Integer docenteDeVersion(int versionId) {
        return entero("SELECT c.id_docente FROM curso_version cv "
                + "JOIN curso c ON c.id_curso = cv.id_curso WHERE cv.id_curso_version = ?", versionId);
    }

    public Integer docenteDeModulo(int moduloId) {
        return entero("SELECT c.id_docente FROM modulo m "
                + "JOIN curso_version cv ON cv.id_curso_version = m.id_curso_version "
                + "JOIN curso c ON c.id_curso = cv.id_curso WHERE m.id_modulo = ?", moduloId);
    }

    public Integer docenteDeTema(int temaId) {
        return entero("SELECT c.id_docente FROM tema t "
                + "JOIN modulo m ON m.id_modulo = t.id_modulo "
                + "JOIN curso_version cv ON cv.id_curso_version = m.id_curso_version "
                + "JOIN curso c ON c.id_curso = cv.id_curso WHERE t.id_tema = ?", temaId);
    }

    public Integer docenteDeEvaluacion(int evaluacionId) {
        return entero("SELECT c.id_docente FROM evaluacion e "
                + "JOIN tema t ON t.id_tema = e.id_tema "
                + "JOIN modulo m ON m.id_modulo = t.id_modulo "
                + "JOIN curso_version cv ON cv.id_curso_version = m.id_curso_version "
                + "JOIN curso c ON c.id_curso = cv.id_curso WHERE e.id_evaluacion = ?", evaluacionId);
    }

    public Integer docenteDePregunta(int preguntaId) {
        return entero("SELECT c.id_docente FROM pregunta p "
                + "JOIN evaluacion e ON e.id_evaluacion = p.id_evaluacion "
                + "JOIN tema t ON t.id_tema = e.id_tema "
                + "JOIN modulo m ON m.id_modulo = t.id_modulo "
                + "JOIN curso_version cv ON cv.id_curso_version = m.id_curso_version "
                + "JOIN curso c ON c.id_curso = cv.id_curso WHERE p.id_pregunta = ?", preguntaId);
    }

    public Integer docenteDeResultado(int resultadoId) {
        return entero("SELECT c.id_docente FROM resultado_evaluacion r "
                + "JOIN evaluacion e ON e.id_evaluacion = r.id_evaluacion "
                + "JOIN tema t ON t.id_tema = e.id_tema "
                + "JOIN modulo m ON m.id_modulo = t.id_modulo "
                + "JOIN curso_version cv ON cv.id_curso_version = m.id_curso_version "
                + "JOIN curso c ON c.id_curso = cv.id_curso WHERE r.id_resultado_evaluacion = ?", resultadoId);
    }

    public Integer docenteDeInscripcion(int inscripcionId) {
        return entero("SELECT c.id_docente FROM inscripcion i "
                + "JOIN curso_version cv ON cv.id_curso_version = i.id_curso_version "
                + "JOIN curso c ON c.id_curso = cv.id_curso WHERE i.id_inscripcion = ?", inscripcionId);
    }

    public Integer versionDeEvaluacion(int evaluacionId) {
        return entero("SELECT m.id_curso_version FROM evaluacion e "
                + "JOIN tema t ON t.id_tema = e.id_tema "
                + "JOIN modulo m ON m.id_modulo = t.id_modulo WHERE e.id_evaluacion = ?", evaluacionId);
    }

    public Integer versionDeTema(int temaId) {
        return entero("SELECT m.id_curso_version FROM tema t "
                + "JOIN modulo m ON m.id_modulo = t.id_modulo WHERE t.id_tema = ?", temaId);
    }

    public Integer versionDeModulo(int moduloId) {
        return entero("SELECT id_curso_version FROM modulo WHERE id_modulo = ?", moduloId);
    }

    public Integer cursoDeVersion(int versionId) {
        return entero("SELECT id_curso FROM curso_version WHERE id_curso_version = ?", versionId);
    }

    public Integer docenteDeReporte(int reporteId) {
        return entero("SELECT c.id_docente FROM reporte_desempeno r "
                + "JOIN curso_version cv ON cv.id_curso_version = r.id_curso_version "
                + "JOIN curso c ON c.id_curso = cv.id_curso WHERE r.id_reporte_desempeno = ?", reporteId);
    }

    public Integer versionDePregunta(int preguntaId) {
        return entero("SELECT m.id_curso_version FROM pregunta p "
                + "JOIN evaluacion e ON e.id_evaluacion = p.id_evaluacion "
                + "JOIN tema t ON t.id_tema = e.id_tema "
                + "JOIN modulo m ON m.id_modulo = t.id_modulo WHERE p.id_pregunta = ?", preguntaId);
    }

    public Integer versionDeRecurso(int recursoId) {
        return entero("SELECT m.id_curso_version FROM recurso_multimedia r "
                + "JOIN tema t ON t.id_tema = r.id_tema "
                + "JOIN modulo m ON m.id_modulo = t.id_modulo WHERE r.id_recurso_multimedia = ?", recursoId);
    }

    public Integer versionDeInscripcion(int inscripcionId) {
        return entero("SELECT id_curso_version FROM inscripcion WHERE id_inscripcion = ?", inscripcionId);
    }

    public Integer estudianteDeInscripcion(int inscripcionId) {
        return entero("SELECT id_aprendiz FROM inscripcion WHERE id_inscripcion = ?", inscripcionId);
    }

    public String estadoVersion(int versionId) {
        String sql = "SELECT estado_curso_version FROM curso_version WHERE id_curso_version = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, versionId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getString(1);
            }
        } catch (Exception e) {
            return null;
        }
        return null;
    }

    public boolean cursoActivo(int cursoId) {
        String sql = "SELECT activo_curso FROM curso WHERE id_curso = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, cursoId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getBoolean(1);
            }
        } catch (Exception e) {
            return false;
        }
        return false;
    }

    public boolean estudianteEnVersion(int estudianteId, int versionId) {
        return existe("SELECT 1 FROM inscripcion WHERE id_aprendiz = ? AND id_curso_version = ? LIMIT 1",
                estudianteId, versionId);
    }

    public boolean estudianteEnCursoDeDocente(int estudianteId, int docenteId) {
        String sql = "SELECT 1 FROM inscripcion i "
                + "JOIN curso_version cv ON cv.id_curso_version = i.id_curso_version "
                + "JOIN curso c ON c.id_curso = cv.id_curso "
                + "WHERE i.id_aprendiz = ? AND c.id_docente = ? LIMIT 1";
        return existe(sql, estudianteId, docenteId);
    }

    public boolean versionPerteneceACurso(int versionId, int cursoId) {
        return existe("SELECT 1 FROM curso_version WHERE id_curso_version = ? AND id_curso = ? LIMIT 1",
                versionId, cursoId);
    }

    public boolean esColaboradorDeCurso(int idUsuario, int idCurso) {
        return existe("SELECT 1 FROM usuario_rol ur "
                + "JOIN rol r ON r.id_rol = ur.id_rol "
                + "WHERE ur.id_usuario = ? AND ur.activo_usuario_rol = 1 "
                + "AND r.codigo_rol = 'COLABORADOR_ACADEMICO' AND r.activo_rol = 1 "
                + "AND ur.ambito_usuario_rol = 'CURSO' AND ur.id_ambito_usuario_rol = ? LIMIT 1",
                idUsuario, idCurso);
    }

    public Integer versionAprobadaDeCurso(int cursoId) {
        return entero("SELECT id_curso_version FROM curso_version "
                + "WHERE id_curso = ? AND estado_curso_version = 'APROBADO' "
                + "ORDER BY numero_version_curso_version DESC LIMIT 1", cursoId);
    }

    public boolean existeUsuarioDocente(int usuarioId) {
        return existe("SELECT 1 FROM usuario WHERE id_usuario = ? AND rol_usuario = 'DOCENTE' LIMIT 1",
                usuarioId);
    }

    private Integer entero(String sql, int parametro) {
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, parametro);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int v = rs.getInt(1);
                    return rs.wasNull() ? null : v;
                }
            }
        } catch (Exception e) {
            return null;
        }
        return null;
    }

    private boolean existe(String sql, int p1, int p2) {
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, p1);
            ps.setInt(2, p2);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (Exception e) {
            return false;
        }
    }

    private boolean existe(String sql, int parametro) {
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, parametro);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (Exception e) {
            return false;
        }
    }
}
