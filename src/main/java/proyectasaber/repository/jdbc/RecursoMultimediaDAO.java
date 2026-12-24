package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import proyectasaber.domain.RecursoMultimedia;
import proyectasaber.domain.Tema;
import proyectasaber.domain.enums.TipoRecurso;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

public class RecursoMultimediaDAO {

    private static final Logger LOG = Logger.getLogger(RecursoMultimediaDAO.class.getName());

    private static final String COLUMNAS = "id_recurso_multimedia, tipo_recurso_multimedia, url_recurso_multimedia, "
            + "formato_recurso_multimedia, duracion_segundos_recurso_multimedia, tamano_bytes_recurso_multimedia, id_tema ";

    public RecursoMultimedia buscarPorId(int idRecursoMultimedia) {
        String sql = "SELECT " + COLUMNAS
                   + "FROM recurso_multimedia WHERE id_recurso_multimedia = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idRecursoMultimedia);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "RecursoMultimediaDAO.buscarPorId", e);
        }
        return null;
    }

    public List<RecursoMultimedia> buscarPorTema(int idTema) {
        List<RecursoMultimedia> lista = new ArrayList<>();
        String sql = "SELECT " + COLUMNAS
                   + "FROM recurso_multimedia WHERE id_tema = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idTema);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "RecursoMultimediaDAO.buscarPorTema", e);
        }
        return lista;
    }

    public boolean crearRecursoMultimedia(RecursoMultimedia r) {
        try (Connection conn = Conexion.getConnection()) {
            return insertar(conn, r);
        } catch (SQLException e) {
            LogUtil.error(LOG, "RecursoMultimediaDAO.crearRecursoMultimedia", e);
        }
        return false;
    }

    private boolean insertar(Connection conn, RecursoMultimedia r) throws SQLException {
        String sql = "INSERT INTO recurso_multimedia (tipo_recurso_multimedia, url_recurso_multimedia, "
                   + "formato_recurso_multimedia, duracion_segundos_recurso_multimedia, tamano_bytes_recurso_multimedia, id_tema) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, r.tipoRecursoMultimedia != null ? r.tipoRecursoMultimedia.name() : "OTRO");
            ps.setString(2, r.urlRecursoMultimedia);
            ps.setString(3, r.formatoRecursoMultimedia);
            ps.setInt(4, r.duracionSegundosRecursoMultimedia);
            ps.setLong(5, Math.max(0L, r.tamanoBytesRecursoMultimedia));
            ps.setInt(6, r.idTema);
            int filas = ps.executeUpdate();
            if (filas > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) r.setIdRecursoMultimedia(keys.getInt(1));
                }
                return true;
            }
        }
        return false;
    }

    public boolean actualizarRecursoMultimedia(RecursoMultimedia r) {
        String sql = "UPDATE recurso_multimedia SET tipo_recurso_multimedia = ?, url_recurso_multimedia = ?, "
                   + "formato_recurso_multimedia = ?, duracion_segundos_recurso_multimedia = ?, tamano_bytes_recurso_multimedia = ? WHERE id_recurso_multimedia = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, r.tipoRecursoMultimedia != null ? r.tipoRecursoMultimedia.name() : null);
            ps.setString(2, r.urlRecursoMultimedia);
            ps.setString(3, r.formatoRecursoMultimedia);
            ps.setInt(4, r.duracionSegundosRecursoMultimedia);
            ps.setLong(5, Math.max(0L, r.tamanoBytesRecursoMultimedia));
            ps.setInt(6, r.getIdRecursoMultimedia());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "RecursoMultimediaDAO.actualizarRecursoMultimedia", e);
        }
        return false;
    }

    /** JAVA-001: borra solo si el recurso pertenece al tema autorizado. */
    public boolean eliminarRecursoMultimedia(int idRecursoMultimedia, int idTema) {
        String sql = "DELETE FROM recurso_multimedia WHERE id_recurso_multimedia = ? AND id_tema = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idRecursoMultimedia);
            ps.setInt(2, idTema);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "RecursoMultimediaDAO.eliminarRecursoMultimedia", e);
        }
        return false;
    }

    public boolean asignarRecursoMultimedia(int idRecursoMultimedia, int idTema) {
        String sql = "UPDATE recurso_multimedia SET id_tema = ? WHERE id_recurso_multimedia = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idTema);
            ps.setInt(2, idRecursoMultimedia);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "RecursoMultimediaDAO.asignarRecursoMultimedia", e);
        }
        return false;
    }

    public boolean desasignarRecursoMultimedia(int idRecursoMultimedia) {
        String sql = "UPDATE recurso_multimedia SET id_tema = NULL WHERE id_recurso_multimedia = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idRecursoMultimedia);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "RecursoMultimediaDAO.desasignarRecursoMultimedia", e);
        }
        return false;
    }

    public String obtenerUrlDescargaRecursoMultimedia(int idRecursoMultimedia, int idUsuario) {
        RecursoMultimedia r = buscarPorId(idRecursoMultimedia);
        return r != null ? r.urlRecursoMultimedia : null;
    }

    public boolean esReproducibleRecursoMultimedia(int idRecursoMultimedia) {
        RecursoMultimedia r = buscarPorId(idRecursoMultimedia);
        if (r == null || r.tipoRecursoMultimedia == null) return false;
        return r.tipoRecursoMultimedia == TipoRecurso.PDF
            || r.tipoRecursoMultimedia == TipoRecurso.VIDEO
            || r.tipoRecursoMultimedia == TipoRecurso.AUDIO;
    }

    /** Suma de bytes de los recursos del docente (para la cuota). */
    public long usoPorDocente(int idDocente) {
        try (Connection conn = Conexion.getConnection()) {
            return usoPorDocente(conn, idDocente);
        } catch (SQLException e) {
            LogUtil.error(LOG, "RecursoMultimediaDAO.usoPorDocente", e);
        }
        return 0L;
    }

    private long usoPorDocente(Connection conn, int idDocente) throws SQLException {
        String sql = "SELECT COALESCE(SUM(r.tamano_bytes_recurso_multimedia),0) "
                + "FROM recurso_multimedia r "
                + "JOIN tema t ON t.id_tema = r.id_tema "
                + "JOIN modulo m ON m.id_modulo = t.id_modulo "
                + "JOIN curso_version cv ON cv.id_curso_version = m.id_curso_version "
                + "JOIN curso c ON c.id_curso = cv.id_curso "
                + "WHERE c.id_docente = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idDocente);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getLong(1);
            }
        }
        return 0L;
    }

    /**
     * JAVA-002: guarda los cambios de recursos de un tema dentro de una sola
     * transaccion. Primero bloquea la fila del docente (SELECT ... FOR UPDATE)
     * y solo despues calcula el uso real, de modo que dos cargas simultaneas
     * del mismo docente se serializan y no pueden superar la cuota.
     *
     * Si tema != null, tambien actualiza titulo, contenido y orden del tema en
     * la misma transaccion. Las URLs eliminadas se devuelven para que el
     * servlet borre los archivos fisicos solo despues del commit.
     */
    public ResultadoGuardado guardarConCuota(int idDocente, long cuota, int idTema,
            Tema tema, List<RecursoMultimedia> nuevos, List<Integer> idsEliminar) {
        ResultadoGuardado res = new ResultadoGuardado();
        res.cuota = cuota;
        // JAVA-002: sin un docente resuelto no se puede validar la cuota.
        // Se falla cerrado en lugar de omitir el control.
        if (idDocente <= 0) {
            return res;
        }
        try (Connection conn = Conexion.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // La fila del docente se bloquea siempre: la cuota no es
                // opcional aunque la resolucion de propiedad haya cambiado.
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT id_docente FROM docente WHERE id_docente = ? FOR UPDATE")) {
                    ps.setInt(1, idDocente);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return res;
                        }
                    }
                }

                long uso = usoPorDocente(conn, idDocente);
                res.uso = uso;

                List<RecursoMultimedia> aEliminar = new ArrayList<>();
                long liberados = 0L;
                if (idsEliminar != null && !idsEliminar.isEmpty()) {
                    StringBuilder marcas = new StringBuilder();
                    for (int i = 0; i < idsEliminar.size(); i++) {
                        if (i > 0) marcas.append(',');
                        marcas.append('?');
                    }
                    String sql = "SELECT " + COLUMNAS
                            + "FROM recurso_multimedia WHERE id_tema = ? "
                            + "AND id_recurso_multimedia IN (" + marcas + ") FOR UPDATE";
                    try (PreparedStatement ps = conn.prepareStatement(sql)) {
                        ps.setInt(1, idTema);
                        int indice = 2;
                        for (Integer id : idsEliminar) ps.setInt(indice++, id);
                        try (ResultSet rs = ps.executeQuery()) {
                            while (rs.next()) {
                                RecursoMultimedia r = mapear(rs);
                                aEliminar.add(r);
                                liberados += Math.max(0L, r.tamanoBytesRecursoMultimedia);
                            }
                        }
                    }
                }

                long nuevosBytes = 0L;
                for (RecursoMultimedia r : nuevos) {
                    nuevosBytes += Math.max(0L, r.tamanoBytesRecursoMultimedia);
                }

                if (uso - liberados + nuevosBytes > cuota) {
                    res.cuotaExcedida = true;
                    conn.rollback();
                    return res;
                }

                if (tema != null) {
                    try (PreparedStatement ps = conn.prepareStatement(
                            "UPDATE tema SET titulo_tema = ?, contenido_tema = ?, orden_tema = ? WHERE id_tema = ?")) {
                        ps.setString(1, tema.tituloTema);
                        ps.setString(2, tema.contenidoTema);
                        ps.setInt(3, tema.ordenTema);
                        ps.setInt(4, tema.getIdTema());
                        if (ps.executeUpdate() <= 0) {
                            conn.rollback();
                            return res;
                        }
                    }
                }

                for (RecursoMultimedia r : aEliminar) {
                    try (PreparedStatement ps = conn.prepareStatement(
                            "DELETE FROM recurso_multimedia WHERE id_recurso_multimedia = ? AND id_tema = ?")) {
                        ps.setInt(1, r.getIdRecursoMultimedia());
                        ps.setInt(2, idTema);
                        ps.executeUpdate();
                    }
                    res.urlsEliminadas.add(r.urlRecursoMultimedia);
                }

                for (RecursoMultimedia r : nuevos) {
                    if (!insertar(conn, r)) {
                        conn.rollback();
                        res.urlsEliminadas.clear();
                        res.insertados.clear();
                        return res;
                    }
                    res.insertados.add(r);
                }

                conn.commit();
                res.ok = true;
            } catch (SQLException e) {
                try { conn.rollback(); } catch (SQLException ex) { }
                res.urlsEliminadas.clear();
                res.insertados.clear();
                LogUtil.error(LOG, "RecursoMultimediaDAO.guardarConCuota", e);
            } finally {
                try { conn.setAutoCommit(true); } catch (SQLException ex) { }
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "RecursoMultimediaDAO.guardarConCuota", e);
        }
        return res;
    }

    /** Resultado de una operacion de recursos con control de cuota. */
    public static final class ResultadoGuardado {
        public boolean ok;
        public boolean cuotaExcedida;
        public long uso;
        public long cuota;
        public final List<String> urlsEliminadas = new ArrayList<>();
        public final List<RecursoMultimedia> insertados = new ArrayList<>();
    }

    private RecursoMultimedia mapear(ResultSet rs) throws SQLException {
        RecursoMultimedia r = new RecursoMultimedia();
        r.setIdRecursoMultimedia(rs.getInt("id_recurso_multimedia"));
        try { r.tipoRecursoMultimedia = TipoRecurso.valueOf(rs.getString("tipo_recurso_multimedia")); } catch (Exception e) {}
        r.urlRecursoMultimedia = rs.getString("url_recurso_multimedia");
        r.formatoRecursoMultimedia = rs.getString("formato_recurso_multimedia");
        r.duracionSegundosRecursoMultimedia = rs.getInt("duracion_segundos_recurso_multimedia");
        try { r.tamanoBytesRecursoMultimedia = rs.getLong("tamano_bytes_recurso_multimedia"); } catch (SQLException e) { r.tamanoBytesRecursoMultimedia = 0L; }
        r.idTema = rs.getInt("id_tema");
        return r;
    }
}
