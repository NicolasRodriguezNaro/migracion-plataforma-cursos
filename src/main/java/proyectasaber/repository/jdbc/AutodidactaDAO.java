package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import proyectasaber.domain.Autodidacta;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

public class AutodidactaDAO {

    private static final Logger LOG = Logger.getLogger(AutodidactaDAO.class.getName());

    public Autodidacta buscarPorId(int idAutodidacta) {
        String sql = "SELECT a.id_autodidacta, a.cargo_autodidacta, a.area_interes_autodidacta, "
                   + "u.nombre_usuario, u.email_usuario, u.contrasena_hash_usuario, u.activo_usuario, u.rol_usuario "
                   + "FROM autodidacta a INNER JOIN usuario u ON a.id_autodidacta = u.id_usuario WHERE a.id_autodidacta = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idAutodidacta);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "AutodidactaDAO.buscarPorId", e);
        }
        return null;
    }

    public List<Autodidacta> listarTodos() {
        List<Autodidacta> lista = new ArrayList<>();
        String sql = "SELECT a.id_autodidacta, a.cargo_autodidacta, a.area_interes_autodidacta, "
                   + "u.nombre_usuario, u.email_usuario, u.contrasena_hash_usuario, u.activo_usuario, u.rol_usuario "
                   + "FROM autodidacta a INNER JOIN usuario u ON a.id_autodidacta = u.id_usuario";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
        } catch (SQLException e) {
            LogUtil.error(LOG, "AutodidactaDAO.listarTodos", e);
        }
        return lista;
    }

    public boolean crearAutodidacta(Autodidacta a) {
        try (Connection conn = Conexion.getConnection()) {
            return crearAutodidacta(conn, a);
        } catch (SQLException ex) {
            LogUtil.error(LOG, "AutodidactaDAO.crearAutodidacta", ex);
        }
        return false;
    }

    public boolean crearAutodidacta(Connection conn, Autodidacta a) throws SQLException {
        String sql = "INSERT INTO autodidacta (id_autodidacta, cargo_autodidacta, area_interes_autodidacta) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, a.getIdUsuario());
            ps.setString(2, a.cargoAutodidacta);
            ps.setString(3, a.areaInteresAutodidacta);
            return ps.executeUpdate() == 1;
        }
    }

    public boolean actualizarAutodidacta(Autodidacta a) {
        String sql = "UPDATE autodidacta SET cargo_autodidacta = ?, area_interes_autodidacta = ? WHERE id_autodidacta = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, a.cargoAutodidacta);
            ps.setString(2, a.areaInteresAutodidacta);
            ps.setInt(3, a.getIdUsuario());
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            LogUtil.error(LOG, "AutodidactaDAO.actualizarAutodidacta", ex);
        }
        return false;
    }

    public boolean eliminarAutodidacta(int idAutodidacta) {
        String sql = "DELETE FROM autodidacta WHERE id_autodidacta = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idAutodidacta);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            LogUtil.error(LOG, "AutodidactaDAO.eliminarAutodidacta", ex);
        }
        return false;
    }

    private Autodidacta mapear(ResultSet rs) throws SQLException {
        Autodidacta a = new Autodidacta();
        a.setIdAutodidacta(rs.getInt("id_autodidacta"));
        a.setIdUsuario(rs.getInt("id_autodidacta"));
        a.nombreUsuario = rs.getString("nombre_usuario");
        a.emailUsuario = rs.getString("email_usuario");
        a.contrasenaHashUsuario = rs.getString("contrasena_hash_usuario");
        a.activoUsuario = rs.getBoolean("activo_usuario");
        try { a.rolUsuario = proyectasaber.domain.enums.Rol.valueOf(rs.getString("rol_usuario")); } catch (Exception ex) { }
        a.cargoAutodidacta = rs.getString("cargo_autodidacta");
        a.areaInteresAutodidacta = rs.getString("area_interes_autodidacta");
        return a;
    }
}
