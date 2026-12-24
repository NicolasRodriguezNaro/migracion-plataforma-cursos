package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import proyectasaber.domain.CursoEnRuta;
import proyectasaber.domain.RutaAprendizaje;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

public class RutaAprendizajeDAO {

    private static final Logger LOG = Logger.getLogger(RutaAprendizajeDAO.class.getName());

    public RutaAprendizaje buscarPorId(int idRutaAprendizaje) {
        String sql = "SELECT id_ruta_aprendizaje, nombre_ruta_aprendizaje, nivel_ruta_aprendizaje, "
                   + "descripcion_ruta_aprendizaje, id_autodidacta FROM ruta_aprendizaje WHERE id_ruta_aprendizaje = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idRutaAprendizaje);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "RutaAprendizajeDAO.buscarPorId", e);
        }
        return null;
    }

    public List<RutaAprendizaje> buscarPorAutodidacta(int idAutodidacta) {
        List<RutaAprendizaje> lista = new ArrayList<>();
        String sql = "SELECT id_ruta_aprendizaje, nombre_ruta_aprendizaje, nivel_ruta_aprendizaje, "
                   + "descripcion_ruta_aprendizaje, id_autodidacta FROM ruta_aprendizaje WHERE id_autodidacta = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idAutodidacta);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "RutaAprendizajeDAO.buscarPorAutodidacta", e);
        }
        return lista;
    }

    public boolean crearRutaAprendizaje(RutaAprendizaje r) {
        String sql = "INSERT INTO ruta_aprendizaje (nombre_ruta_aprendizaje, nivel_ruta_aprendizaje, "
                   + "descripcion_ruta_aprendizaje, id_autodidacta) VALUES (?, ?, ?, ?)";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, r.nombreRutaAprendizaje);
            ps.setInt(2, r.nivelRutaAprendizaje);
            ps.setString(3, r.descripcionRutaAprendizaje);
            ps.setInt(4, r.idAutodidacta);
            int filas = ps.executeUpdate();
            if (filas > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) r.setIdRutaAprendizaje(keys.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "RutaAprendizajeDAO.crearRutaAprendizaje", e);
        }
        return false;
    }

    public boolean actualizarRutaAprendizaje(RutaAprendizaje r) {
        String sql = "UPDATE ruta_aprendizaje SET nombre_ruta_aprendizaje = ?, nivel_ruta_aprendizaje = ?, "
                   + "descripcion_ruta_aprendizaje = ?, id_autodidacta = ? WHERE id_ruta_aprendizaje = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, r.nombreRutaAprendizaje);
            ps.setInt(2, r.nivelRutaAprendizaje);
            ps.setString(3, r.descripcionRutaAprendizaje);
            ps.setInt(4, r.idAutodidacta);
            ps.setInt(5, r.getIdRutaAprendizaje());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "RutaAprendizajeDAO.actualizarRutaAprendizaje", e);
        }
        return false;
    }

    public boolean eliminarRutaAprendizaje(int idRutaAprendizaje) {
        String sql = "DELETE FROM ruta_aprendizaje WHERE id_ruta_aprendizaje = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idRutaAprendizaje);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "RutaAprendizajeDAO.eliminarRutaAprendizaje", e);
        }
        return false;
    }

    public float calcularAvanceRutaAprendizaje(int idRutaAprendizaje, int idAutodidacta) {
        List<CursoEnRuta> cursos = new CursoEnRutaDAO().buscarPorRutaAprendizaje(idRutaAprendizaje);
        if (cursos.isEmpty()) return 0f;
        int completados = 0;
        CursoVersionDAO cvDAO = new CursoVersionDAO();
        InscripcionDAO insDAO = new InscripcionDAO();
        for (CursoEnRuta ce : cursos) {
            proyectasaber.domain.CursoVersion cv = new CursoDAO().obtenerVersionAprobadaCurso(ce.idCurso);
            if (cv == null) {
                List<proyectasaber.domain.CursoVersion> versiones = cvDAO.buscarPorCurso(ce.idCurso);
                if (!versiones.isEmpty()) cv = versiones.get(0);
            }
            if (cv != null) {
                proyectasaber.domain.Inscripcion ins = insDAO.buscarPorAprendizYCursoVersion(idAutodidacta, cv.getIdCursoVersion());
                if (ins != null && ins.estadoInscripcion == proyectasaber.domain.enums.EstadoInscripcion.COMPLETADO) {
                    completados++;
                }
            }
        }
        return Math.round((completados * 100f) / cursos.size());
    }

    public List<CursoEnRuta> obtenerSecuenciaRutaAprendizaje(int idRutaAprendizaje) {
        return new CursoEnRutaDAO().buscarPorRutaAprendizaje(idRutaAprendizaje);
    }

    private RutaAprendizaje mapear(ResultSet rs) throws SQLException {
        RutaAprendizaje r = new RutaAprendizaje();
        r.setIdRutaAprendizaje(rs.getInt("id_ruta_aprendizaje"));
        r.nombreRutaAprendizaje = rs.getString("nombre_ruta_aprendizaje");
        r.nivelRutaAprendizaje = rs.getInt("nivel_ruta_aprendizaje");
        r.descripcionRutaAprendizaje = rs.getString("descripcion_ruta_aprendizaje");
        r.idAutodidacta = rs.getInt("id_autodidacta");
        return r;
    }
}
