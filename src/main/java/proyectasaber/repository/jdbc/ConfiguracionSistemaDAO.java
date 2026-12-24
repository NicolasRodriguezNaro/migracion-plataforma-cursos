package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.*;
import proyectasaber.domain.ConfiguracionSistema;
import proyectasaber.domain.SecretosUtil;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

public class ConfiguracionSistemaDAO {

    private static final Logger LOG = Logger.getLogger(ConfiguracionSistemaDAO.class.getName());

    public ConfiguracionSistema buscar() {
        String sql = "SELECT id_configuracion_sistema, proveedor_ia_configuracion_sistema, modelo_ia_configuracion_sistema, "
                   + "api_key_ia_configuracion_sistema, umbral_aprobacion_por_defecto_configuracion_sistema, "
                   + "duracion_maxima_evaluacion_oral_configuracion_sistema FROM configuracion_sistema LIMIT 1";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return mapear(rs);
        } catch (SQLException e) {
            LogUtil.error(LOG, "ConfiguracionSistemaDAO.buscar", e);
        }
        return null;
    }

    public ConfiguracionSistema buscarPorId(int idConfiguracionSistema) {
        String sql = "SELECT id_configuracion_sistema, proveedor_ia_configuracion_sistema, modelo_ia_configuracion_sistema, "
                   + "api_key_ia_configuracion_sistema, umbral_aprobacion_por_defecto_configuracion_sistema, "
                   + "duracion_maxima_evaluacion_oral_configuracion_sistema "
                   + "FROM configuracion_sistema WHERE id_configuracion_sistema = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idConfiguracionSistema);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "ConfiguracionSistemaDAO.buscarPorId", e);
        }
        return null;
    }

    public boolean crearConfiguracionSistema(ConfiguracionSistema c) {
        String sql = "INSERT INTO configuracion_sistema (proveedor_ia_configuracion_sistema, modelo_ia_configuracion_sistema, "
                   + "api_key_ia_configuracion_sistema, umbral_aprobacion_por_defecto_configuracion_sistema, "
                   + "duracion_maxima_evaluacion_oral_configuracion_sistema) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, c.proveedorIAConfiguracionSistema);
            ps.setString(2, c.modeloIAConfiguracionSistema);
            ps.setString(3, cifrar(c.apiKeyIAConfiguracionSistema));
            ps.setFloat(4, c.umbralAprobacionPorDefectoConfiguracionSistema);
            ps.setInt(5, c.duracionMaximaEvaluacionOralConfiguracionSistema);
            int filas = ps.executeUpdate();
            if (filas > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) c.setIdConfiguracionSistema(keys.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "ConfiguracionSistemaDAO.crearConfiguracionSistema", e);
        }
        return false;
    }

    public boolean actualizarConfiguracionSistema(ConfiguracionSistema c) {
        String sql = "UPDATE configuracion_sistema SET proveedor_ia_configuracion_sistema = ?, "
                   + "modelo_ia_configuracion_sistema = ?, api_key_ia_configuracion_sistema = ?, "
                   + "umbral_aprobacion_por_defecto_configuracion_sistema = ?, "
                   + "duracion_maxima_evaluacion_oral_configuracion_sistema = ? WHERE id_configuracion_sistema = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, c.proveedorIAConfiguracionSistema);
            ps.setString(2, c.modeloIAConfiguracionSistema);
            ps.setString(3, cifrar(c.apiKeyIAConfiguracionSistema));
            ps.setFloat(4, c.umbralAprobacionPorDefectoConfiguracionSistema);
            ps.setInt(5, c.duracionMaximaEvaluacionOralConfiguracionSistema);
            ps.setInt(6, c.getIdConfiguracionSistema());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "ConfiguracionSistemaDAO.actualizarConfiguracionSistema", e);
        }
        return false;
    }

    public boolean eliminarConfiguracionSistema(int idConfiguracionSistema) {
        String sql = "DELETE FROM configuracion_sistema WHERE id_configuracion_sistema = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idConfiguracionSistema);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "ConfiguracionSistemaDAO.eliminarConfiguracionSistema", e);
        }
        return false;
    }

    public boolean validarConfiguracionSistema(int idConfiguracionSistema) {
        ConfiguracionSistema c = buscarPorId(idConfiguracionSistema);
        return c != null && c.proveedorIAConfiguracionSistema != null && !c.proveedorIAConfiguracionSistema.trim().isEmpty();
    }

    private String cifrar(String valor) {
        if (valor == null || valor.trim().isEmpty()) return null;
        return SecretosUtil.cifrar(valor.trim());
    }

    private String descifrar(String valor) {
        if (valor == null || valor.isEmpty()) return "";
        return SecretosUtil.descifrar(valor);
    }

    private ConfiguracionSistema mapear(ResultSet rs) throws SQLException {
        ConfiguracionSistema c = new ConfiguracionSistema();
        c.setIdConfiguracionSistema(rs.getInt("id_configuracion_sistema"));
        c.proveedorIAConfiguracionSistema = rs.getString("proveedor_ia_configuracion_sistema");
        c.modeloIAConfiguracionSistema = rs.getString("modelo_ia_configuracion_sistema");
        c.apiKeyIAConfiguracionSistema = descifrar(rs.getString("api_key_ia_configuracion_sistema"));
        c.umbralAprobacionPorDefectoConfiguracionSistema = rs.getFloat("umbral_aprobacion_por_defecto_configuracion_sistema");
        c.duracionMaximaEvaluacionOralConfiguracionSistema = rs.getInt("duracion_maxima_evaluacion_oral_configuracion_sistema");
        return c;
    }
}
