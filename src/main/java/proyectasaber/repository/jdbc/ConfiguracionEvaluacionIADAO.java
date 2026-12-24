package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import proyectasaber.domain.ConfiguracionEvaluacionIA;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

public class ConfiguracionEvaluacionIADAO {

    private static final Logger LOG = Logger.getLogger(ConfiguracionEvaluacionIADAO.class.getName());

    public ConfiguracionEvaluacionIA buscarPorId(int idConfiguracionEvaluacionIA) {
        String sql = "SELECT id_configuracion_evaluacion_ia, prompt_comportamiento_configuracion_evaluacion_ia, "
                   + "instrucciones_voz_configuracion_evaluacion_ia, criterio_calificacion_configuracion_evaluacion_ia, "
                   + "porcentaje_minimo_aprobacion_configuracion_evaluacion_ia, duracion_maxima_segundos_configuracion_evaluacion_ia, "
                   + "id_evaluacion_oral FROM configuracion_evaluacion_ia WHERE id_configuracion_evaluacion_ia = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idConfiguracionEvaluacionIA);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "ConfiguracionEvaluacionIADAO.buscarPorId", e);
        }
        return null;
    }

    public ConfiguracionEvaluacionIA buscarPorEvaluacionOral(int idEvaluacionOral) {
        String sql = "SELECT id_configuracion_evaluacion_ia, prompt_comportamiento_configuracion_evaluacion_ia, "
                   + "instrucciones_voz_configuracion_evaluacion_ia, criterio_calificacion_configuracion_evaluacion_ia, "
                   + "porcentaje_minimo_aprobacion_configuracion_evaluacion_ia, duracion_maxima_segundos_configuracion_evaluacion_ia, "
                   + "id_evaluacion_oral FROM configuracion_evaluacion_ia WHERE id_evaluacion_oral = ? "
                   + "ORDER BY id_configuracion_evaluacion_ia DESC LIMIT 1";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idEvaluacionOral);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "ConfiguracionEvaluacionIADAO.buscarPorEvaluacionOral", e);
        }
        return null;
    }

    public List<ConfiguracionEvaluacionIA> listarPorEvaluacionOral(int idEvaluacionOral) {
        List<ConfiguracionEvaluacionIA> lista = new ArrayList<>();
        String sql = "SELECT id_configuracion_evaluacion_ia, prompt_comportamiento_configuracion_evaluacion_ia, "
                   + "instrucciones_voz_configuracion_evaluacion_ia, criterio_calificacion_configuracion_evaluacion_ia, "
                   + "porcentaje_minimo_aprobacion_configuracion_evaluacion_ia, duracion_maxima_segundos_configuracion_evaluacion_ia, "
                   + "id_evaluacion_oral FROM configuracion_evaluacion_ia WHERE id_evaluacion_oral = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idEvaluacionOral);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "ConfiguracionEvaluacionIADAO.listarPorEvaluacionOral", e);
        }
        return lista;
    }

    public boolean crearConfiguracionEvaluacionIA(ConfiguracionEvaluacionIA c) {
        // SQL-002: una sola configuracion por evaluacion oral. Si ya existe
        // (o si otra peticion gano la carrera), se actualiza en lugar de duplicar.
        if (c.idEvaluacionOral > 0) {
            ConfiguracionEvaluacionIA existente = buscarPorEvaluacionOral(c.idEvaluacionOral);
            if (existente != null) {
                c.setIdConfiguracionEvaluacionIA(existente.getIdConfiguracionEvaluacionIA());
                return actualizarConfiguracionEvaluacionIA(c);
            }
        }
        String sql = "INSERT INTO configuracion_evaluacion_ia (prompt_comportamiento_configuracion_evaluacion_ia, "
                   + "instrucciones_voz_configuracion_evaluacion_ia, criterio_calificacion_configuracion_evaluacion_ia, "
                   + "porcentaje_minimo_aprobacion_configuracion_evaluacion_ia, duracion_maxima_segundos_configuracion_evaluacion_ia, "
                   + "id_evaluacion_oral) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, c.promptComportamientoConfiguracionEvaluacionIA);
            ps.setString(2, c.instruccionesVozConfiguracionEvaluacionIA);
            ps.setString(3, c.criterioCalificacionConfiguracionEvaluacionIA);
            ps.setFloat(4, c.porcentajeMinimoAprobacionConfiguracionEvaluacionIA);
            ps.setInt(5, c.duracionMaximaSegundosConfiguracionEvaluacionIA);
            if (c.idEvaluacionOral > 0) ps.setInt(6, c.idEvaluacionOral); else ps.setNull(6, Types.INTEGER);
            int filas = ps.executeUpdate();
            if (filas > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) c.setIdConfiguracionEvaluacionIA(keys.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062 && c.idEvaluacionOral > 0) {
                ConfiguracionEvaluacionIA existente = buscarPorEvaluacionOral(c.idEvaluacionOral);
                if (existente != null) {
                    c.setIdConfiguracionEvaluacionIA(existente.getIdConfiguracionEvaluacionIA());
                    return actualizarConfiguracionEvaluacionIA(c);
                }
            }
            LogUtil.error(LOG, "ConfiguracionEvaluacionIADAO.crearConfiguracionEvaluacionIA", e);
        }
        return false;
    }

    public boolean actualizarConfiguracionEvaluacionIA(ConfiguracionEvaluacionIA c) {
        String sql = "UPDATE configuracion_evaluacion_ia SET prompt_comportamiento_configuracion_evaluacion_ia = ?, "
                   + "instrucciones_voz_configuracion_evaluacion_ia = ?, criterio_calificacion_configuracion_evaluacion_ia = ?, "
                   + "porcentaje_minimo_aprobacion_configuracion_evaluacion_ia = ?, duracion_maxima_segundos_configuracion_evaluacion_ia = ?, "
                   + "id_evaluacion_oral = ? WHERE id_configuracion_evaluacion_ia = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, c.promptComportamientoConfiguracionEvaluacionIA);
            ps.setString(2, c.instruccionesVozConfiguracionEvaluacionIA);
            ps.setString(3, c.criterioCalificacionConfiguracionEvaluacionIA);
            ps.setFloat(4, c.porcentajeMinimoAprobacionConfiguracionEvaluacionIA);
            ps.setInt(5, c.duracionMaximaSegundosConfiguracionEvaluacionIA);
            if (c.idEvaluacionOral > 0) ps.setInt(6, c.idEvaluacionOral); else ps.setNull(6, Types.INTEGER);
            ps.setInt(7, c.getIdConfiguracionEvaluacionIA());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "ConfiguracionEvaluacionIADAO.actualizarConfiguracionEvaluacionIA", e);
        }
        return false;
    }

    public boolean eliminarConfiguracionEvaluacionIA(int idConfiguracionEvaluacionIA) {
        String sql = "DELETE FROM configuracion_evaluacion_ia WHERE id_configuracion_evaluacion_ia = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idConfiguracionEvaluacionIA);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "ConfiguracionEvaluacionIADAO.eliminarConfiguracionEvaluacionIA", e);
        }
        return false;
    }

    public boolean asignarConfiguracionEvaluacionIA(int idConfiguracionEvaluacionIA, int idEvaluacionOral) {
        String sql = "UPDATE configuracion_evaluacion_ia SET id_evaluacion_oral = ? WHERE id_configuracion_evaluacion_ia = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idEvaluacionOral);
            ps.setInt(2, idConfiguracionEvaluacionIA);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "ConfiguracionEvaluacionIADAO.asignarConfiguracionEvaluacionIA", e);
        }
        return false;
    }

    public boolean desasignarConfiguracionEvaluacionIA(int idConfiguracionEvaluacionIA) {
        String sql = "UPDATE configuracion_evaluacion_ia SET id_evaluacion_oral = NULL WHERE id_configuracion_evaluacion_ia = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idConfiguracionEvaluacionIA);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "ConfiguracionEvaluacionIADAO.desasignarConfiguracionEvaluacionIA", e);
        }
        return false;
    }

    public String generarPromptConfiguracionEvaluacionIA(int idConfiguracionEvaluacionIA) {
        ConfiguracionEvaluacionIA c = buscarPorId(idConfiguracionEvaluacionIA);
        if (c == null) return "";
        StringBuilder sb = new StringBuilder();
        sb.append("Comportamiento: ").append(c.promptComportamientoConfiguracionEvaluacionIA).append("\n");
        sb.append("Instrucciones de voz: ").append(c.instruccionesVozConfiguracionEvaluacionIA).append("\n");
        sb.append("Criterio: ").append(c.criterioCalificacionConfiguracionEvaluacionIA);
        return sb.toString();
    }

    public boolean validarConfiguracionEvaluacionIA(int idConfiguracionEvaluacionIA) {
        ConfiguracionEvaluacionIA c = buscarPorId(idConfiguracionEvaluacionIA);
        return c != null && c.porcentajeMinimoAprobacionConfiguracionEvaluacionIA > 0;
    }

    private ConfiguracionEvaluacionIA mapear(ResultSet rs) throws SQLException {
        ConfiguracionEvaluacionIA c = new ConfiguracionEvaluacionIA();
        c.setIdConfiguracionEvaluacionIA(rs.getInt("id_configuracion_evaluacion_ia"));
        c.promptComportamientoConfiguracionEvaluacionIA = rs.getString("prompt_comportamiento_configuracion_evaluacion_ia");
        c.instruccionesVozConfiguracionEvaluacionIA = rs.getString("instrucciones_voz_configuracion_evaluacion_ia");
        c.criterioCalificacionConfiguracionEvaluacionIA = rs.getString("criterio_calificacion_configuracion_evaluacion_ia");
        c.porcentajeMinimoAprobacionConfiguracionEvaluacionIA = rs.getFloat("porcentaje_minimo_aprobacion_configuracion_evaluacion_ia");
        c.duracionMaximaSegundosConfiguracionEvaluacionIA = rs.getInt("duracion_maxima_segundos_configuracion_evaluacion_ia");
        c.idEvaluacionOral = rs.getInt("id_evaluacion_oral");
        return c;
    }
}
