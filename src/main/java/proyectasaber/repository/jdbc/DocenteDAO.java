package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import proyectasaber.domain.Docente;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

public class DocenteDAO {

    private static final Logger LOG = Logger.getLogger(DocenteDAO.class.getName());

    public Docente buscarPorId(int idDocente) {
        String sql = "SELECT d.id_docente, d.materia_docente, d.institucion_docente, d.biografia_docente, "
                   + "d.aprobado_docente, d.fecha_aprobacion_docente, d.cuota_almacenamiento_bytes_docente, "
                   + "u.nombre_usuario, u.email_usuario, u.contrasena_hash_usuario, u.activo_usuario, u.rol_usuario, "
                   + "u.correo_verificado_usuario "
                   + "FROM docente d INNER JOIN usuario u ON d.id_docente = u.id_usuario WHERE d.id_docente = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idDocente);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "DocenteDAO.buscarPorId", e);
        }
        return null;
    }

    public List<Docente> listarTodos() {
        List<Docente> lista = new ArrayList<>();
        String sql = "SELECT d.id_docente, d.materia_docente, d.institucion_docente, d.biografia_docente, "
                   + "d.aprobado_docente, d.fecha_aprobacion_docente, d.cuota_almacenamiento_bytes_docente, "
                   + "u.nombre_usuario, u.email_usuario, u.contrasena_hash_usuario, u.activo_usuario, u.rol_usuario, "
                   + "u.correo_verificado_usuario "
                   + "FROM docente d INNER JOIN usuario u ON d.id_docente = u.id_usuario";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
        } catch (SQLException e) {
            LogUtil.error(LOG, "DocenteDAO.listarTodos", e);
        }
        return lista;
    }

    public boolean crearDocente(Docente d) {
        try (Connection conn = Conexion.getConnection()) {
            return crearDocente(conn, d);
        } catch (SQLException ex) {
            LogUtil.error(LOG, "DocenteDAO.crearDocente", ex);
        }
        return false;
    }

    public boolean crearDocente(Connection conn, Docente d) throws SQLException {
        String sql = "INSERT INTO docente (id_docente, materia_docente, institucion_docente, biografia_docente, "
                + "aprobado_docente, fecha_aprobacion_docente, cuota_almacenamiento_bytes_docente) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, d.getIdUsuario());
            ps.setString(2, d.materiaDocente);
            ps.setString(3, d.institucionDocente);
            ps.setString(4, d.biografiaDocente);
            ps.setBoolean(5, d.aprobadoDocente);
            if (d.fechaAprobacionDocente != null) {
                ps.setTimestamp(6, new Timestamp(d.fechaAprobacionDocente.getTime()));
            } else {
                ps.setTimestamp(6, null);
            }
            ps.setLong(7, d.cuotaAlmacenamientoBytesDocente > 0 ? d.cuotaAlmacenamientoBytesDocente : 2147483648L);
            return ps.executeUpdate() == 1;
        }
    }

    public boolean actualizarDocente(Docente d) {
        try (Connection conn = Conexion.getConnection()) {
            return actualizarDocente(conn, d);
        } catch (SQLException ex) {
            LogUtil.error(LOG, "DocenteDAO.actualizarDocente", ex);
        }
        return false;
    }

    public boolean actualizarDocente(Connection conn, Docente d) throws SQLException {
        String sql = "UPDATE docente SET materia_docente = ?, institucion_docente = ?, biografia_docente = ? WHERE id_docente = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, d.materiaDocente);
            ps.setString(2, d.institucionDocente);
            ps.setString(3, d.biografiaDocente);
            ps.setInt(4, d.getIdUsuario());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean eliminarDocente(int idDocente) {
        String sql = "DELETE FROM docente WHERE id_docente = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idDocente);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            LogUtil.error(LOG, "DocenteDAO.eliminarDocente", ex);
        }
        return false;
    }

    public boolean actualizarBiografiaDocente(int idDocente, String biografiaDocente) {
        String sql = "UPDATE docente SET biografia_docente = ? WHERE id_docente = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, biografiaDocente);
            ps.setInt(2, idDocente);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            LogUtil.error(LOG, "DocenteDAO.actualizarBiografiaDocente", ex);
        }
        return false;
    }

    public boolean aprobarDocente(int idDocente) {
        String sqlDoc = "UPDATE docente SET aprobado_docente = 1, fecha_aprobacion_docente = NOW() WHERE id_docente = ?";
        String sqlUsu = "UPDATE usuario SET activo_usuario = 1 WHERE id_usuario = ?";
        try (Connection conn = Conexion.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps1 = conn.prepareStatement(sqlDoc);
                 PreparedStatement ps2 = conn.prepareStatement(sqlUsu)) {
                ps1.setInt(1, idDocente);
                ps1.executeUpdate();
                ps2.setInt(1, idDocente);
                ps2.executeUpdate();
                conn.commit();
                return true;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            LogUtil.error(LOG, "DocenteDAO.aprobarDocente", ex);
        }
        return false;
    }

    public boolean actualizarCuota(int idDocente, long cuotaBytes) {
        if (cuotaBytes < 0) return false;
        String sql = "UPDATE docente SET cuota_almacenamiento_bytes_docente = ? WHERE id_docente = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, cuotaBytes);
            ps.setInt(2, idDocente);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            LogUtil.error(LOG, "DocenteDAO.actualizarCuota", ex);
        }
        return false;
    }

    /** Suma de bytes de todos los recursos de los cursos del docente. */
    public long usoAlmacenamiento(int idDocente) {
        String sql = "SELECT COALESCE(SUM(r.tamano_bytes_recurso_multimedia),0) "
                + "FROM recurso_multimedia r "
                + "JOIN tema t ON t.id_tema = r.id_tema "
                + "JOIN modulo m ON m.id_modulo = t.id_modulo "
                + "JOIN curso_version cv ON cv.id_curso_version = m.id_curso_version "
                + "JOIN curso c ON c.id_curso = cv.id_curso "
                + "WHERE c.id_docente = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idDocente);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getLong(1);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "DocenteDAO.usoAlmacenamiento", e);
        }
        return 0L;
    }

    private Docente mapear(ResultSet rs) throws SQLException {
        Docente d = new Docente();
        d.setIdDocente(rs.getInt("id_docente"));
        d.setIdUsuario(rs.getInt("id_docente"));
        d.nombreUsuario = rs.getString("nombre_usuario");
        d.emailUsuario = rs.getString("email_usuario");
        d.contrasenaHashUsuario = rs.getString("contrasena_hash_usuario");
        d.activoUsuario = rs.getBoolean("activo_usuario");
        try { d.rolUsuario = proyectasaber.domain.enums.Rol.valueOf(rs.getString("rol_usuario")); } catch (Exception ex) { }
        d.materiaDocente = rs.getString("materia_docente");
        d.institucionDocente = rs.getString("institucion_docente");
        d.biografiaDocente = rs.getString("biografia_docente");
        try { d.aprobadoDocente = rs.getInt("aprobado_docente") == 1; } catch (SQLException e) { d.aprobadoDocente = true; }
        try { d.fechaAprobacionDocente = rs.getTimestamp("fecha_aprobacion_docente"); } catch (SQLException e) { d.fechaAprobacionDocente = null; }
        try { d.cuotaAlmacenamientoBytesDocente = rs.getLong("cuota_almacenamiento_bytes_docente"); } catch (SQLException e) { d.cuotaAlmacenamientoBytesDocente = 2147483648L; }
        try { d.correoVerificadoUsuario = rs.getBoolean("correo_verificado_usuario"); } catch (SQLException e) { d.correoVerificadoUsuario = true; }
        return d;
    }
}
