package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import proyectasaber.domain.Administrador;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

public class AdministradorDAO {

    private static final Logger LOG = Logger.getLogger(AdministradorDAO.class.getName());

    public Administrador buscarPorId(int idAdministrador) {
        String sql = "SELECT a.id_administrador, a.cargo_administrador, "
                   + "u.nombre_usuario, u.email_usuario, u.contrasena_hash_usuario, u.activo_usuario, u.rol_usuario "
                   + "FROM administrador a INNER JOIN usuario u ON a.id_administrador = u.id_usuario WHERE a.id_administrador = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idAdministrador);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "AdministradorDAO.buscarPorId", e);
        }
        return null;
    }

    public List<Administrador> listarTodos() {
        List<Administrador> lista = new ArrayList<>();
        String sql = "SELECT a.id_administrador, a.cargo_administrador, "
                   + "u.nombre_usuario, u.email_usuario, u.contrasena_hash_usuario, u.activo_usuario, u.rol_usuario "
                   + "FROM administrador a INNER JOIN usuario u ON a.id_administrador = u.id_usuario";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
        } catch (SQLException e) {
            LogUtil.error(LOG, "AdministradorDAO.listarTodos", e);
        }
        return lista;
    }

    public boolean crearAdministrador(Administrador a) {
        try (Connection conn = Conexion.getConnection()) {
            return crearAdministrador(conn, a);
        } catch (SQLException ex) {
            LogUtil.error(LOG, "AdministradorDAO.crearAdministrador", ex);
        }
        return false;
    }

    public boolean crearAdministrador(Connection conn, Administrador a) throws SQLException {
        String sql = "INSERT INTO administrador (id_administrador, cargo_administrador) VALUES (?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, a.getIdUsuario());
            ps.setString(2, a.cargoAdministrador);
            return ps.executeUpdate() == 1;
        }
    }

    public boolean actualizarAdministrador(Administrador a) {
        try (Connection conn = Conexion.getConnection()) {
            return actualizarAdministrador(conn, a);
        } catch (SQLException ex) {
            LogUtil.error(LOG, "AdministradorDAO.actualizarAdministrador", ex);
        }
        return false;
    }

    public boolean actualizarAdministrador(Connection conn, Administrador a)
            throws SQLException {
        String sql = "UPDATE administrador SET cargo_administrador = ? WHERE id_administrador = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, a.cargoAdministrador);
            ps.setInt(2, a.getIdUsuario());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean eliminarAdministrador(int idAdministrador) {
        String sql = "DELETE FROM administrador WHERE id_administrador = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idAdministrador);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            LogUtil.error(LOG, "AdministradorDAO.eliminarAdministrador", ex);
        }
        return false;
    }

    private Administrador mapear(ResultSet rs) throws SQLException {
        Administrador a = new Administrador();
        a.setIdAdministrador(rs.getInt("id_administrador"));
        a.setIdUsuario(rs.getInt("id_administrador"));
        a.nombreUsuario = rs.getString("nombre_usuario");
        a.emailUsuario = rs.getString("email_usuario");
        a.contrasenaHashUsuario = rs.getString("contrasena_hash_usuario");
        a.activoUsuario = rs.getBoolean("activo_usuario");
        try { a.rolUsuario = proyectasaber.domain.enums.Rol.valueOf(rs.getString("rol_usuario")); } catch (Exception ex) { }
        a.cargoAdministrador = rs.getString("cargo_administrador");
        return a;
    }
}
