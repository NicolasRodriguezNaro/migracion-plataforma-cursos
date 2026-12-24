package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import proyectasaber.domain.Tema;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

public class TemaDAO {

    private static final Logger LOG = Logger.getLogger(TemaDAO.class.getName());

    public Tema buscarPorId(int idTema) {
        String sql = "SELECT id_tema, titulo_tema, contenido_tema, orden_tema, id_modulo FROM tema WHERE id_tema = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idTema);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "TemaDAO.buscarPorId", e);
        }
        return null;
    }

    public List<Tema> buscarPorModulo(int idModulo) {
        List<Tema> lista = new ArrayList<>();
        String sql = "SELECT id_tema, titulo_tema, contenido_tema, orden_tema, id_modulo FROM tema WHERE id_modulo = ? ORDER BY orden_tema";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idModulo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "TemaDAO.buscarPorModulo", e);
        }
        return lista;
    }

    public boolean crearTema(Tema t) {
        String sql = "INSERT INTO tema (titulo_tema, contenido_tema, orden_tema, id_modulo) VALUES (?, ?, ?, ?)";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, t.tituloTema);
            ps.setString(2, t.contenidoTema);
            ps.setInt(3, t.ordenTema);
            ps.setInt(4, t.idModulo);
            int filas = ps.executeUpdate();
            if (filas > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) t.setIdTema(keys.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "TemaDAO.crearTema", e);
        }
        return false;
    }

    public boolean actualizarTema(Tema t) {
        String sql = "UPDATE tema SET titulo_tema = ?, contenido_tema = ?, orden_tema = ? WHERE id_tema = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, t.tituloTema);
            ps.setString(2, t.contenidoTema);
            ps.setInt(3, t.ordenTema);
            ps.setInt(4, t.getIdTema());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "TemaDAO.actualizarTema", e);
        }
        return false;
    }

    public boolean eliminarTema(int idTema) {
        String sql = "DELETE FROM tema WHERE id_tema = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idTema);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "TemaDAO.eliminarTema", e);
        }
        return false;
    }

    public boolean asignarTema(int idTema, int idModulo) {
        String sql = "UPDATE tema SET id_modulo = ? WHERE id_tema = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idModulo);
            ps.setInt(2, idTema);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "TemaDAO.asignarTema", e);
        }
        return false;
    }

    public boolean desasignarTema(int idTema) {
        String sql = "UPDATE tema SET id_modulo = NULL WHERE id_tema = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idTema);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "TemaDAO.desasignarTema", e);
        }
        return false;
    }

    public boolean actualizarOrdenTema(int idTema, int ordenTema) {
        String sql = "UPDATE tema SET orden_tema = ? WHERE id_tema = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, ordenTema);
            ps.setInt(2, idTema);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "TemaDAO.actualizarOrdenTema", e);
        }
        return false;
    }

    public boolean validarTema(int idTema) {
        Tema t = buscarPorId(idTema);
        return t != null && t.tituloTema != null && !t.tituloTema.trim().isEmpty();
    }

    private Tema mapear(ResultSet rs) throws SQLException {
        Tema t = new Tema();
        t.setIdTema(rs.getInt("id_tema"));
        t.tituloTema = rs.getString("titulo_tema");
        t.contenidoTema = rs.getString("contenido_tema");
        t.ordenTema = rs.getInt("orden_tema");
        t.idModulo = rs.getInt("id_modulo");
        return t;
    }
}
