package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

public class ServicioEvaluacionIADAO {

    private static final Logger LOG = Logger.getLogger(ServicioEvaluacionIADAO.class.getName());

    public int crearServicioEvaluacionIA() {
        String sql = "INSERT INTO servicio_evaluacion_ia () VALUES ()";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            int filas = ps.executeUpdate();
            if (filas > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) return keys.getInt(1);
                }
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "ServicioEvaluacionIADAO.crearServicioEvaluacionIA", e);
        }
        return -1;
    }

    public boolean existeServicioEvaluacionIA(int idServicioEvaluacionIA) {
        String sql = "SELECT COUNT(*) FROM servicio_evaluacion_ia WHERE id_servicio_evaluacion_ia = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idServicioEvaluacionIA);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "ServicioEvaluacionIADAO.existeServicioEvaluacionIA", e);
        }
        return false;
    }

    public List<Integer> listarTodos() {
        List<Integer> lista = new ArrayList<>();
        String sql = "SELECT id_servicio_evaluacion_ia FROM servicio_evaluacion_ia";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(rs.getInt("id_servicio_evaluacion_ia"));
        } catch (SQLException e) {
            LogUtil.error(LOG, "ServicioEvaluacionIADAO.listarTodos", e);
        }
        return lista;
    }

    public boolean eliminarServicioEvaluacionIA(int idServicioEvaluacionIA) {
        String sql = "DELETE FROM servicio_evaluacion_ia WHERE id_servicio_evaluacion_ia = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idServicioEvaluacionIA);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "ServicioEvaluacionIADAO.eliminarServicioEvaluacionIA", e);
        }
        return false;
    }
}
