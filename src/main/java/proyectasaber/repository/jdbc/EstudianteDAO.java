package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import proyectasaber.domain.Estudiante;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

public class EstudianteDAO {

    private static final Logger LOG = Logger.getLogger(EstudianteDAO.class.getName());

    public Estudiante buscarPorId(int idEstudiante) {
        String sql = "SELECT e.id_estudiante, e.grado_estudiante, e.institucion_estudiante, "
                   + "u.nombre_usuario, u.email_usuario, u.contrasena_hash_usuario, u.activo_usuario, u.rol_usuario "
                   + "FROM estudiante e INNER JOIN usuario u ON e.id_estudiante = u.id_usuario WHERE e.id_estudiante = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idEstudiante);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "EstudianteDAO.buscarPorId", e);
        }
        return null;
    }

    public List<Estudiante> listarTodos() {
        List<Estudiante> lista = new ArrayList<>();
        String sql = "SELECT e.id_estudiante, e.grado_estudiante, e.institucion_estudiante, "
                   + "u.nombre_usuario, u.email_usuario, u.contrasena_hash_usuario, u.activo_usuario, u.rol_usuario "
                   + "FROM estudiante e INNER JOIN usuario u ON e.id_estudiante = u.id_usuario";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
        } catch (SQLException e) {
            LogUtil.error(LOG, "EstudianteDAO.listarTodos", e);
        }
        return lista;
    }

    public boolean crearEstudiante(Estudiante e) {
        try (Connection conn = Conexion.getConnection()) {
            return crearEstudiante(conn, e);
        } catch (SQLException ex) {
            LogUtil.error(LOG, "EstudianteDAO.crearEstudiante", ex);
        }
        return false;
    }

    public boolean crearEstudiante(Connection conn, Estudiante e) throws SQLException {
        String sql = "INSERT INTO estudiante (id_estudiante, grado_estudiante, institucion_estudiante) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, e.getIdUsuario());
            ps.setString(2, e.gradoEstudiante);
            ps.setString(3, e.institucionEstudiante);
            return ps.executeUpdate() == 1;
        }
    }

    public boolean actualizarEstudiante(Estudiante e) {
        try (Connection conn = Conexion.getConnection()) {
            return actualizarEstudiante(conn, e);
        } catch (SQLException ex) {
            LogUtil.error(LOG, "EstudianteDAO.actualizarEstudiante", ex);
        }
        return false;
    }

    public boolean actualizarEstudiante(Connection conn, Estudiante e)
            throws SQLException {
        String sql = "UPDATE estudiante SET grado_estudiante = ?, institucion_estudiante = ? WHERE id_estudiante = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, e.gradoEstudiante);
            ps.setString(2, e.institucionEstudiante);
            ps.setInt(3, e.getIdUsuario());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean eliminarEstudiante(int idEstudiante) {
        String sql = "DELETE FROM estudiante WHERE id_estudiante = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idEstudiante);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            LogUtil.error(LOG, "EstudianteDAO.eliminarEstudiante", ex);
        }
        return false;
    }

    private Estudiante mapear(ResultSet rs) throws SQLException {
        Estudiante e = new Estudiante();
        e.setIdEstudiante(rs.getInt("id_estudiante"));
        e.setIdUsuario(rs.getInt("id_estudiante"));
        e.nombreUsuario = rs.getString("nombre_usuario");
        e.emailUsuario = rs.getString("email_usuario");
        e.contrasenaHashUsuario = rs.getString("contrasena_hash_usuario");
        e.activoUsuario = rs.getBoolean("activo_usuario");
        try { e.rolUsuario = proyectasaber.domain.enums.Rol.valueOf(rs.getString("rol_usuario")); } catch (Exception ex) { }
        e.gradoEstudiante = rs.getString("grado_estudiante");
        e.institucionEstudiante = rs.getString("institucion_estudiante");
        return e;
    }
}
