package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import proyectasaber.domain.PlanSuscripcion;
import proyectasaber.domain.enums.Rol;
import proyectasaber.domain.enums.TipoPlan;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

public class PlanSuscripcionDAO {

    private static final Logger LOG = Logger.getLogger(PlanSuscripcionDAO.class.getName());

    public PlanSuscripcion buscarPorId(int idPlanSuscripcion) {
        String sql = "SELECT id_plan_suscripcion, nombre_plan_suscripcion, rol_aplicable_plan_suscripcion, "
                   + "tipo_plan_plan_suscripcion, precio_mensual_plan_suscripcion, beneficios_plan_suscripcion, "
                   + "activo_plan_suscripcion FROM plan_suscripcion WHERE id_plan_suscripcion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPlanSuscripcion);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "PlanSuscripcionDAO.buscarPorId", e);
        }
        return null;
    }

    public List<PlanSuscripcion> listarTodos() {
        return listar(false);
    }

    public List<PlanSuscripcion> listarActivos() {
        return listar(true);
    }

    private List<PlanSuscripcion> listar(boolean soloActivos) {
        List<PlanSuscripcion> lista = new ArrayList<>();
        String sql = "SELECT id_plan_suscripcion, nombre_plan_suscripcion, rol_aplicable_plan_suscripcion, "
                   + "tipo_plan_plan_suscripcion, precio_mensual_plan_suscripcion, beneficios_plan_suscripcion, "
                   + "activo_plan_suscripcion FROM plan_suscripcion";
        if (soloActivos) sql += " WHERE activo_plan_suscripcion = TRUE";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
        } catch (SQLException e) {
            LogUtil.error(LOG, "PlanSuscripcionDAO.listar", e);
        }
        return lista;
    }

    public PlanSuscripcion buscarPorRolYTipo(String rolPlanSuscripcion, String tipoPlan) {
        String sql = "SELECT id_plan_suscripcion, nombre_plan_suscripcion, rol_aplicable_plan_suscripcion, "
                   + "tipo_plan_plan_suscripcion, precio_mensual_plan_suscripcion, beneficios_plan_suscripcion, "
                   + "activo_plan_suscripcion FROM plan_suscripcion "
                   + "WHERE rol_aplicable_plan_suscripcion = ? AND tipo_plan_plan_suscripcion = ? LIMIT 1";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, rolPlanSuscripcion);
            ps.setString(2, tipoPlan);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "PlanSuscripcionDAO.buscarPorRolYTipo", e);
        }
        return null;
    }

    public List<PlanSuscripcion> listarPorRol(String rolPlanSuscripcion) {
        return listarPorRol(rolPlanSuscripcion, false);
    }

    public List<PlanSuscripcion> listarActivosPorRol(String rolPlanSuscripcion) {
        return listarPorRol(rolPlanSuscripcion, true);
    }

    private List<PlanSuscripcion> listarPorRol(String rolPlanSuscripcion, boolean soloActivos) {
        List<PlanSuscripcion> lista = new ArrayList<>();
        String sql = "SELECT id_plan_suscripcion, nombre_plan_suscripcion, rol_aplicable_plan_suscripcion, "
                   + "tipo_plan_plan_suscripcion, precio_mensual_plan_suscripcion, beneficios_plan_suscripcion, "
                   + "activo_plan_suscripcion FROM plan_suscripcion WHERE rol_aplicable_plan_suscripcion = ?";
        if (soloActivos) sql += " AND activo_plan_suscripcion = TRUE";
        sql += " ORDER BY FIELD(tipo_plan_plan_suscripcion, 'FREE', 'GO', 'PREMIUM')";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, rolPlanSuscripcion);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "PlanSuscripcionDAO.listarPorRol", e);
        }
        return lista;
    }

    public int contarActivosPorRol(String rolPlanSuscripcion) {
        String sql = "SELECT COUNT(*) FROM plan_suscripcion WHERE rol_aplicable_plan_suscripcion = ? "
                   + "AND activo_plan_suscripcion = TRUE";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, rolPlanSuscripcion);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "PlanSuscripcionDAO.contarActivosPorRol", e);
        }
        return 0;
    }

    public boolean crearPlanSuscripcion(PlanSuscripcion p) {
        String sql = "INSERT INTO plan_suscripcion (nombre_plan_suscripcion, rol_aplicable_plan_suscripcion, "
                   + "tipo_plan_plan_suscripcion, precio_mensual_plan_suscripcion, beneficios_plan_suscripcion, "
                   + "activo_plan_suscripcion) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, p.nombrePlanSuscripcion);
            ps.setString(2, p.rolAplicablePlanSuscripcion != null ? p.rolAplicablePlanSuscripcion.name() : null);
            ps.setString(3, p.tipoPlanPlanSuscripcion != null ? p.tipoPlanPlanSuscripcion.name() : "FREE");
            ps.setBigDecimal(4, p.precioMensualPlanSuscripcion);
            ps.setString(5, beneficiosTexto(p));
            ps.setBoolean(6, p.activoPlanSuscripcion);
            int filas = ps.executeUpdate();
            if (filas > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) p.setIdPlanSuscripcion(keys.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "PlanSuscripcionDAO.crearPlanSuscripcion", e);
        }
        return false;
    }

    public boolean actualizarPlanSuscripcion(PlanSuscripcion p) {
        String sql = "UPDATE plan_suscripcion SET nombre_plan_suscripcion = ?, rol_aplicable_plan_suscripcion = ?, "
                   + "tipo_plan_plan_suscripcion = ?, precio_mensual_plan_suscripcion = ?, beneficios_plan_suscripcion = ?, "
                   + "activo_plan_suscripcion = ? WHERE id_plan_suscripcion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, p.nombrePlanSuscripcion);
            ps.setString(2, p.rolAplicablePlanSuscripcion != null ? p.rolAplicablePlanSuscripcion.name() : null);
            ps.setString(3, p.tipoPlanPlanSuscripcion != null ? p.tipoPlanPlanSuscripcion.name() : null);
            ps.setBigDecimal(4, p.precioMensualPlanSuscripcion);
            ps.setString(5, beneficiosTexto(p));
            ps.setBoolean(6, p.activoPlanSuscripcion);
            ps.setInt(7, p.getIdPlanSuscripcion());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "PlanSuscripcionDAO.actualizarPlanSuscripcion", e);
        }
        return false;
    }

    public boolean eliminarPlanSuscripcion(int idPlanSuscripcion) {
        String sql = "DELETE FROM plan_suscripcion WHERE id_plan_suscripcion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPlanSuscripcion);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "PlanSuscripcionDAO.eliminarPlanSuscripcion", e);
        }
        return false;
    }

    public boolean activarPlanSuscripcion(int idPlanSuscripcion) {
        return cambiarActivo(idPlanSuscripcion, true);
    }

    public boolean desactivarPlanSuscripcion(int idPlanSuscripcion) {
        return cambiarActivo(idPlanSuscripcion, false);
    }

    private boolean cambiarActivo(int idPlanSuscripcion, boolean activo) {
        String sql = "UPDATE plan_suscripcion SET activo_plan_suscripcion = ? WHERE id_plan_suscripcion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, activo);
            ps.setInt(2, idPlanSuscripcion);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "PlanSuscripcionDAO.cambiarActivo", e);
        }
        return false;
    }

    public boolean esGratuitoPlanSuscripcion(int idPlanSuscripcion) {
        PlanSuscripcion p = buscarPorId(idPlanSuscripcion);
        return p != null && p.tipoPlanPlanSuscripcion == TipoPlan.FREE;
    }

    public boolean aplicaARolPlanSuscripcion(int idPlanSuscripcion, String rolPlanSuscripcion) {
        PlanSuscripcion p = buscarPorId(idPlanSuscripcion);
        return p != null && p.rolAplicablePlanSuscripcion != null
            && p.rolAplicablePlanSuscripcion.name().equals(rolPlanSuscripcion);
    }

    private String beneficiosTexto(PlanSuscripcion p) {
        if (p.beneficiosPlanSuscripcion == null) return null;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < p.beneficiosPlanSuscripcion.size(); i++) {
            sb.append(p.beneficiosPlanSuscripcion.get(i));
            if (i < p.beneficiosPlanSuscripcion.size() - 1) sb.append(", ");
        }
        return sb.toString();
    }

    private PlanSuscripcion mapear(ResultSet rs) throws SQLException {
        PlanSuscripcion p = new PlanSuscripcion();
        p.setIdPlanSuscripcion(rs.getInt("id_plan_suscripcion"));
        p.nombrePlanSuscripcion = rs.getString("nombre_plan_suscripcion");
        try { p.rolAplicablePlanSuscripcion = Rol.valueOf(rs.getString("rol_aplicable_plan_suscripcion")); } catch (Exception e) {}
        try { p.tipoPlanPlanSuscripcion = TipoPlan.valueOf(rs.getString("tipo_plan_plan_suscripcion")); } catch (Exception e) {}
        p.precioMensualPlanSuscripcion = rs.getBigDecimal("precio_mensual_plan_suscripcion");
        p.activoPlanSuscripcion = rs.getBoolean("activo_plan_suscripcion");
        String beneficios = rs.getString("beneficios_plan_suscripcion");
        if (beneficios != null && !beneficios.trim().isEmpty()) {
            for (String b : beneficios.split(",")) {
                p.beneficiosPlanSuscripcion.add(b.trim());
            }
        }
        return p;
    }
}
