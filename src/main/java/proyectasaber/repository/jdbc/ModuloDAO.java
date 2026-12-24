package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import proyectasaber.domain.Modulo;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

public class ModuloDAO {

    private static final Logger LOG = Logger.getLogger(ModuloDAO.class.getName());

    public Modulo buscarPorId(int idModulo) {
        String sql = "SELECT id_modulo, titulo_modulo, orden_modulo, id_curso_version FROM modulo WHERE id_modulo = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idModulo);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "ModuloDAO.buscarPorId", e);
        }
        return null;
    }

    public List<Modulo> buscarPorCursoVersion(int idCursoVersion) {
        List<Modulo> lista = new ArrayList<>();
        String sql = "SELECT id_modulo, titulo_modulo, orden_modulo, id_curso_version FROM modulo WHERE id_curso_version = ? ORDER BY orden_modulo";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCursoVersion);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "ModuloDAO.buscarPorCursoVersion", e);
        }
        return lista;
    }

    public boolean crearModulo(Modulo m) {
        String sql = "INSERT INTO modulo (titulo_modulo, orden_modulo, id_curso_version) VALUES (?, ?, ?)";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, m.tituloModulo);
            ps.setInt(2, m.ordenModulo);
            ps.setInt(3, m.idCursoVersion);
            int filas = ps.executeUpdate();
            if (filas > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) m.setIdModulo(keys.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "ModuloDAO.crearModulo", e);
        }
        return false;
    }

    public boolean actualizarModulo(Modulo m) {
        String sql = "UPDATE modulo SET titulo_modulo = ?, orden_modulo = ? WHERE id_modulo = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, m.tituloModulo);
            ps.setInt(2, m.ordenModulo);
            ps.setInt(3, m.getIdModulo());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "ModuloDAO.actualizarModulo", e);
        }
        return false;
    }

    public boolean eliminarModulo(int idModulo) {
        String sql = "DELETE FROM modulo WHERE id_modulo = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idModulo);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "ModuloDAO.eliminarModulo", e);
        }
        return false;
    }

    public boolean asignarModulo(int idModulo, int idCursoVersion) {
        String sql = "UPDATE modulo SET id_curso_version = ? WHERE id_modulo = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCursoVersion);
            ps.setInt(2, idModulo);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "ModuloDAO.asignarModulo", e);
        }
        return false;
    }

    public boolean desasignarModulo(int idModulo) {
        String sql = "UPDATE modulo SET id_curso_version = NULL WHERE id_modulo = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idModulo);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "ModuloDAO.desasignarModulo", e);
        }
        return false;
    }

    public boolean actualizarOrdenModulo(int idModulo, int ordenModulo) {
        String sql = "UPDATE modulo SET orden_modulo = ? WHERE id_modulo = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, ordenModulo);
            ps.setInt(2, idModulo);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "ModuloDAO.actualizarOrdenModulo", e);
        }
        return false;
    }

    private Modulo mapear(ResultSet rs) throws SQLException {
        Modulo m = new Modulo();
        m.setIdModulo(rs.getInt("id_modulo"));
        m.tituloModulo = rs.getString("titulo_modulo");
        m.ordenModulo = rs.getInt("orden_modulo");
        m.idCursoVersion = rs.getInt("id_curso_version");
        return m;
    }
}
