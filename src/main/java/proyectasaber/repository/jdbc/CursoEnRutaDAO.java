package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import proyectasaber.domain.CursoEnRuta;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

public class CursoEnRutaDAO {

    private static final Logger LOG = Logger.getLogger(CursoEnRutaDAO.class.getName());

    public CursoEnRuta buscarPorId(int idCursoEnRuta) {
        String sql = "SELECT id_curso_en_ruta, orden_curso_en_ruta, id_ruta_aprendizaje, id_curso FROM curso_en_ruta WHERE id_curso_en_ruta = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCursoEnRuta);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "CursoEnRutaDAO.buscarPorId", e);
        }
        return null;
    }

    public List<CursoEnRuta> buscarPorRutaAprendizaje(int idRutaAprendizaje) {
        List<CursoEnRuta> lista = new ArrayList<>();
        String sql = "SELECT id_curso_en_ruta, orden_curso_en_ruta, id_ruta_aprendizaje, id_curso FROM curso_en_ruta "
                   + "WHERE id_ruta_aprendizaje = ? ORDER BY orden_curso_en_ruta";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idRutaAprendizaje);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "CursoEnRutaDAO.buscarPorRutaAprendizaje", e);
        }
        return lista;
    }

    public boolean crearCursoEnRuta(CursoEnRuta c) {
        if (c == null || c.idRutaAprendizaje <= 0 || c.idCurso <= 0) return false;
        String sql = "INSERT INTO curso_en_ruta (orden_curso_en_ruta, id_ruta_aprendizaje, id_curso) VALUES (?, ?, ?)";
        try (Connection conn = Conexion.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // SQL-002: un curso aparece una sola vez por ruta
                // (refuerza la clave unica uq_curso_ruta_curso).
                if (existeCursoEnRuta(conn, c.idRutaAprendizaje, c.idCurso)) {
                    conn.rollback();
                    return false;
                }
                int maximo = maxOrden(conn, c.idRutaAprendizaje);
                int orden = Math.max(1, Math.min(c.ordenCursoEnRuta, maximo + 1));
                desplazarOrdenes(conn, c.idRutaAprendizaje, orden, 1);
                try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, orden);
                    ps.setInt(2, c.idRutaAprendizaje);
                    ps.setInt(3, c.idCurso);
                    if (ps.executeUpdate() == 0) {
                        conn.rollback();
                        return false;
                    }
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (keys.next()) c.setIdCursoEnRuta(keys.getInt(1));
                    }
                }
                c.ordenCursoEnRuta = orden;
                conn.commit();
                return true;
            } catch (SQLException ex) {
                conn.rollback();
                LogUtil.error(LOG, "CursoEnRutaDAO.crearCursoEnRuta", ex);
                return false;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "CursoEnRutaDAO.crearCursoEnRuta", e);
            return false;
        }
    }

    public boolean asignarCursoEnRuta(int idRutaAprendizaje, int idCurso, int ordenCursoEnRuta) {
        CursoEnRuta c = new CursoEnRuta();
        c.idRutaAprendizaje = idRutaAprendizaje;
        c.idCurso = idCurso;
        c.ordenCursoEnRuta = ordenCursoEnRuta;
        return crearCursoEnRuta(c);
    }

    public boolean desasignarCursoEnRuta(int idRutaAprendizaje) {
        String sql = "DELETE FROM curso_en_ruta WHERE id_ruta_aprendizaje = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idRutaAprendizaje);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "CursoEnRutaDAO.desasignarCursoEnRuta", e);
        }
        return false;
    }

    public boolean cambiarOrdenCursoEnRuta(int idCursoEnRuta, int nuevoOrdenCursoEnRuta) {
        try (Connection conn = Conexion.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int rutaId;
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT id_ruta_aprendizaje FROM curso_en_ruta WHERE id_curso_en_ruta = ? FOR UPDATE")) {
                    ps.setInt(1, idCursoEnRuta);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return false;
                        }
                        rutaId = rs.getInt(1);
                    }
                }

                List<Integer> ids = new ArrayList<>();
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT id_curso_en_ruta FROM curso_en_ruta WHERE id_ruta_aprendizaje = ? "
                        + "ORDER BY orden_curso_en_ruta, id_curso_en_ruta FOR UPDATE")) {
                    ps.setInt(1, rutaId);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) ids.add(rs.getInt(1));
                    }
                }
                if (!ids.remove(Integer.valueOf(idCursoEnRuta))) {
                    conn.rollback();
                    return false;
                }

                int destino = Math.max(1, Math.min(nuevoOrdenCursoEnRuta, ids.size() + 1));
                ids.add(destino - 1, idCursoEnRuta);

                // Desplaza temporalmente todas las filas para que la actualizacion
                // final no choque con la clave unica (ruta, orden).
                int offset = maxOrden(conn, rutaId) + 1000;
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE curso_en_ruta SET orden_curso_en_ruta = orden_curso_en_ruta + ? "
                        + "WHERE id_ruta_aprendizaje = ? ORDER BY orden_curso_en_ruta DESC")) {
                    ps.setInt(1, offset);
                    ps.setInt(2, rutaId);
                    ps.executeUpdate();
                }

                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE curso_en_ruta SET orden_curso_en_ruta = ? WHERE id_curso_en_ruta = ?")) {
                    int orden = 1;
                    for (Integer id : ids) {
                        ps.setInt(1, orden++);
                        ps.setInt(2, id);
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }

                conn.commit();
                return true;
            } catch (SQLException ex) {
                conn.rollback();
                LogUtil.error(LOG, "CursoEnRutaDAO.cambiarOrdenCursoEnRuta", ex);
                return false;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "CursoEnRutaDAO.cambiarOrdenCursoEnRuta", e);
            return false;
        }
    }

    public boolean existeCursoEnRuta(int idRutaAprendizaje, int idCurso) {
        try (Connection conn = Conexion.getConnection()) {
            return existeCursoEnRuta(conn, idRutaAprendizaje, idCurso);
        } catch (SQLException e) {
            LogUtil.error(LOG, "CursoEnRutaDAO.existeCursoEnRuta", e);
            return false;
        }
    }

    private boolean existeCursoEnRuta(Connection conn, int idRutaAprendizaje, int idCurso)
            throws SQLException {
        String sql = "SELECT 1 FROM curso_en_ruta WHERE id_ruta_aprendizaje = ? AND id_curso = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idRutaAprendizaje);
            ps.setInt(2, idCurso);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private int maxOrden(Connection conn, int idRutaAprendizaje) throws SQLException {
        String sql = "SELECT COALESCE(MAX(orden_curso_en_ruta),0) FROM curso_en_ruta "
                + "WHERE id_ruta_aprendizaje = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idRutaAprendizaje);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private void desplazarOrdenes(Connection conn, int idRutaAprendizaje, int desde, int incremento)
            throws SQLException {
        String sql = "UPDATE curso_en_ruta SET orden_curso_en_ruta = orden_curso_en_ruta + ? "
                + "WHERE id_ruta_aprendizaje = ? AND orden_curso_en_ruta >= ? "
                + "ORDER BY orden_curso_en_ruta DESC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, incremento);
            ps.setInt(2, idRutaAprendizaje);
            ps.setInt(3, desde);
            ps.executeUpdate();
        }
    }

    public boolean eliminarCursoEnRuta(int idCursoEnRuta) {
        String sql = "DELETE FROM curso_en_ruta WHERE id_curso_en_ruta = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCursoEnRuta);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "CursoEnRutaDAO.eliminarCursoEnRuta", e);
        }
        return false;
    }

    public boolean reemplazarCursosDeRuta(int idRutaAprendizaje, List<Integer> idsCursos) {
        String deleteSql = "DELETE FROM curso_en_ruta WHERE id_ruta_aprendizaje = ?";
        String insertSql = "INSERT INTO curso_en_ruta (orden_curso_en_ruta, id_ruta_aprendizaje, id_curso) VALUES (?, ?, ?)";
        try (Connection conn = Conexion.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement del = conn.prepareStatement(deleteSql)) {
                    del.setInt(1, idRutaAprendizaje);
                    del.executeUpdate();
                }
                try (PreparedStatement ins = conn.prepareStatement(insertSql)) {
                    int orden = 1;
                    // SQL-002: se descartan repeticiones conservando el
                    // orden de la primera aparicion de cada curso.
                    java.util.Set<Integer> unicos = new java.util.LinkedHashSet<>();
                    if (idsCursos != null) {
                        for (Integer idCurso : idsCursos) {
                            if (idCurso != null && idCurso > 0) unicos.add(idCurso);
                        }
                    }
                    for (Integer idCurso : unicos) {
                        ins.setInt(1, orden++);
                        ins.setInt(2, idRutaAprendizaje);
                        ins.setInt(3, idCurso);
                        ins.addBatch();
                    }
                    ins.executeBatch();
                }
                conn.commit();
                return true;
            } catch (SQLException ex) {
                conn.rollback();
                LogUtil.error(LOG, "CursoEnRutaDAO.reemplazarCursosDeRuta", ex);
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "CursoEnRutaDAO.reemplazarCursosDeRuta", e);
        }
        return false;
    }

    private CursoEnRuta mapear(ResultSet rs) throws SQLException {
        CursoEnRuta c = new CursoEnRuta();
        c.setIdCursoEnRuta(rs.getInt("id_curso_en_ruta"));
        c.ordenCursoEnRuta = rs.getInt("orden_curso_en_ruta");
        c.idRutaAprendizaje = rs.getInt("id_ruta_aprendizaje");
        c.idCurso = rs.getInt("id_curso");
        return c;
    }
}
