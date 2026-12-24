package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import proyectasaber.domain.Evaluacion;
import proyectasaber.domain.EvaluacionEscrita;
import proyectasaber.domain.EvaluacionOral;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

public class EvaluacionDAO {

    private static final Logger LOG = Logger.getLogger(EvaluacionDAO.class.getName());

    public Evaluacion buscarPorId(int idEvaluacion) {
        String sql = "SELECT id_evaluacion, instrucciones_evaluacion, tipo, id_tema FROM evaluacion WHERE id_evaluacion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idEvaluacion);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String tipo = rs.getString("tipo");
                    if ("ESCRITA".equalsIgnoreCase(tipo)) {
                        return new EvaluacionEscritaDAO().buscarPorId(idEvaluacion);
                    } else if ("ORAL".equalsIgnoreCase(tipo)) {
                        return new EvaluacionOralDAO().buscarPorId(idEvaluacion);
                    }
                }
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "EvaluacionDAO.buscarPorId", e);
        }
        return null;
    }

    public List<Evaluacion> buscarPorTema(int idTema) {
        List<Evaluacion> lista = new ArrayList<>();
        String sql = "SELECT id_evaluacion, instrucciones_evaluacion, tipo, id_tema FROM evaluacion WHERE id_tema = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idTema);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Evaluacion e = mapear(rs);
                    if (e != null) lista.add(e);
                }
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "EvaluacionDAO.buscarPorTema", e);
        }
        return lista;
    }

    public List<Evaluacion> buscarPorCursoVersion(int idCursoVersion) {
        List<Evaluacion> lista = new ArrayList<>();
        String sql = "SELECT ev.id_evaluacion, ev.instrucciones_evaluacion, ev.tipo, ev.id_tema "
                   + "FROM evaluacion ev "
                   + "INNER JOIN tema t ON ev.id_tema = t.id_tema "
                   + "INNER JOIN modulo m ON t.id_modulo = m.id_modulo "
                   + "WHERE m.id_curso_version = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCursoVersion);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Evaluacion e = mapear(rs);
                    if (e != null) lista.add(e);
                }
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "EvaluacionDAO.buscarPorCursoVersion", e);
        }
        return lista;
    }

    public boolean crearEvaluacion(Evaluacion e) {
        String sql = "INSERT INTO evaluacion (instrucciones_evaluacion, tipo, id_tema) VALUES (?, ?, ?)";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, e.instruccionesEvaluacion);
            ps.setString(2, e.tipo);
            ps.setInt(3, e.idTema);
            int filas = ps.executeUpdate();
            if (filas > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) e.setIdEvaluacion(keys.getInt(1));
                }
                if ("ESCRITA".equalsIgnoreCase(e.tipo) && e instanceof EvaluacionEscrita) {
                    EvaluacionEscrita esc = (EvaluacionEscrita) e;
                    esc.setIdEvaluacionEscrita(e.getIdEvaluacion());
                    new EvaluacionEscritaDAO().crearEvaluacionEscrita(esc);
                } else if ("ORAL".equalsIgnoreCase(e.tipo) && e instanceof EvaluacionOral) {
                    EvaluacionOral oral = (EvaluacionOral) e;
                    oral.setIdEvaluacionOral(e.getIdEvaluacion());
                    new EvaluacionOralDAO().crearEvaluacionOral(oral);
                }
                return true;
            }
        } catch (SQLException ex) {
            LogUtil.error(LOG, "EvaluacionDAO.crearEvaluacion", ex);
        }
        return false;
    }

    public boolean actualizarEvaluacion(Evaluacion e) {
        String sql = "UPDATE evaluacion SET instrucciones_evaluacion = ?, tipo = ?, id_tema = ? WHERE id_evaluacion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, e.instruccionesEvaluacion);
            ps.setString(2, e.tipo);
            ps.setInt(3, e.idTema);
            ps.setInt(4, e.getIdEvaluacion());
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            LogUtil.error(LOG, "EvaluacionDAO.actualizarEvaluacion", ex);
        }
        return false;
    }

    public boolean eliminarEvaluacion(int idEvaluacion) {
        String sql = "DELETE FROM evaluacion WHERE id_evaluacion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idEvaluacion);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            LogUtil.error(LOG, "EvaluacionDAO.eliminarEvaluacion", ex);
        }
        return false;
    }

    public boolean validarEvaluacion(int idEvaluacion) {
        Evaluacion e = buscarPorId(idEvaluacion);
        return e != null && e.instruccionesEvaluacion != null && !e.instruccionesEvaluacion.trim().isEmpty();
    }

    public boolean asignarEvaluacion(int idEvaluacion, int idTema) {
        String sql = "UPDATE evaluacion SET id_tema = ? WHERE id_evaluacion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idTema);
            ps.setInt(2, idEvaluacion);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            LogUtil.error(LOG, "EvaluacionDAO.asignarEvaluacion", ex);
        }
        return false;
    }

    public boolean desasignarEvaluacion(int idEvaluacion) {
        String sql = "UPDATE evaluacion SET id_tema = NULL WHERE id_evaluacion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idEvaluacion);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            LogUtil.error(LOG, "EvaluacionDAO.desasignarEvaluacion", ex);
        }
        return false;
    }

    private Evaluacion mapear(ResultSet rs) throws SQLException {
        String tipo = rs.getString("tipo");
        Evaluacion e;
        if ("ESCRITA".equalsIgnoreCase(tipo)) {
            e = new EvaluacionEscrita();
        } else if ("ORAL".equalsIgnoreCase(tipo)) {
            e = new EvaluacionOral();
        } else {
            return null;
        }
        e.setIdEvaluacion(rs.getInt("id_evaluacion"));
        e.instruccionesEvaluacion = rs.getString("instrucciones_evaluacion");
        e.tipo = tipo;
        e.idTema = rs.getInt("id_tema");
        return e;
    }
}
