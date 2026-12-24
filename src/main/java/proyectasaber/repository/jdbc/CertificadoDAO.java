package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import proyectasaber.domain.Certificado;
import proyectasaber.domain.CursoVersion;
import proyectasaber.domain.Inscripcion;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

public class CertificadoDAO {

    private static final Logger LOG = Logger.getLogger(CertificadoDAO.class.getName());

    public Certificado buscarPorId(int idCertificado) {
        String sql = "SELECT id_certificado, codigo_verificacion_certificado, fecha_emision_certificado, "
                   + "firma_digital_certificado, titulo_curso_snapshot_certificado, descripcion_curso_snapshot_certificado, "
                   + "numero_version_curso_certificado, id_inscripcion, id_curso_version FROM certificado WHERE id_certificado = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCertificado);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "CertificadoDAO.buscarPorId", e);
        }
        return null;
    }

    public Certificado buscarPorCodigo(String codigoVerificacionCertificado) {
        String sql = "SELECT id_certificado, codigo_verificacion_certificado, fecha_emision_certificado, "
                   + "firma_digital_certificado, titulo_curso_snapshot_certificado, descripcion_curso_snapshot_certificado, "
                   + "numero_version_curso_certificado, id_inscripcion, id_curso_version FROM certificado WHERE codigo_verificacion_certificado = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, codigoVerificacionCertificado);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "CertificadoDAO.buscarPorCodigo", e);
        }
        return null;
    }

    public Certificado buscarPorInscripcion(int idInscripcion) {
        String sql = "SELECT id_certificado, codigo_verificacion_certificado, fecha_emision_certificado, "
                   + "firma_digital_certificado, titulo_curso_snapshot_certificado, descripcion_curso_snapshot_certificado, "
                   + "numero_version_curso_certificado, id_inscripcion, id_curso_version FROM certificado WHERE id_inscripcion = ? LIMIT 1";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idInscripcion);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "CertificadoDAO.buscarPorInscripcion", e);
        }
        return null;
    }

    public List<Certificado> buscarPorAprendiz(int idAprendiz) {
        List<Certificado> lista = new ArrayList<>();
        String sql = "SELECT c.id_certificado, c.codigo_verificacion_certificado, c.fecha_emision_certificado, "
                   + "c.firma_digital_certificado, c.titulo_curso_snapshot_certificado, c.descripcion_curso_snapshot_certificado, "
                   + "c.numero_version_curso_certificado, c.id_inscripcion, c.id_curso_version "
                   + "FROM certificado c INNER JOIN inscripcion i ON c.id_inscripcion = i.id_inscripcion "
                   + "WHERE i.id_aprendiz = ? ORDER BY c.fecha_emision_certificado DESC";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idAprendiz);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "CertificadoDAO.buscarPorAprendiz", e);
        }
        return lista;
    }

    public boolean crearCertificado(Certificado c) {
        String sql = "INSERT INTO certificado (codigo_verificacion_certificado, fecha_emision_certificado, "
                   + "firma_digital_certificado, titulo_curso_snapshot_certificado, descripcion_curso_snapshot_certificado, "
                   + "numero_version_curso_certificado, id_inscripcion, id_curso_version) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, c.codigoVerificacionCertificado);
            ps.setTimestamp(2, c.fechaEmisionCertificado != null ? new Timestamp(c.fechaEmisionCertificado.getTime()) : new Timestamp(System.currentTimeMillis()));
            ps.setString(3, c.firmaDigitalCertificado);
            ps.setString(4, c.tituloCursoSnapshotCertificado);
            ps.setString(5, c.descripcionCursoSnapshotCertificado);
            ps.setInt(6, c.numeroVersionCursoCertificado);
            ps.setInt(7, c.idInscripcion);
            ps.setInt(8, c.idCursoVersion);
            int filas = ps.executeUpdate();
            if (filas > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) c.setIdCertificado(keys.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "CertificadoDAO.crearCertificado", e);
        }
        return false;
    }

    public boolean actualizarCertificado(Certificado c) {
        String sql = "UPDATE certificado SET codigo_verificacion_certificado = ?, fecha_emision_certificado = ?, "
                   + "firma_digital_certificado = ?, titulo_curso_snapshot_certificado = ?, "
                   + "descripcion_curso_snapshot_certificado = ?, numero_version_curso_certificado = ? WHERE id_certificado = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, c.codigoVerificacionCertificado);
            ps.setTimestamp(2, c.fechaEmisionCertificado != null ? new Timestamp(c.fechaEmisionCertificado.getTime()) : null);
            ps.setString(3, c.firmaDigitalCertificado);
            ps.setString(4, c.tituloCursoSnapshotCertificado);
            ps.setString(5, c.descripcionCursoSnapshotCertificado);
            ps.setInt(6, c.numeroVersionCursoCertificado);
            ps.setInt(7, c.getIdCertificado());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "CertificadoDAO.actualizarCertificado", e);
        }
        return false;
    }

    public boolean eliminarCertificado(int idCertificado) {
        String sql = "DELETE FROM certificado WHERE id_certificado = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCertificado);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "CertificadoDAO.eliminarCertificado", e);
        }
        return false;
    }

    public boolean emitirCertificado(int idInscripcion) {
        Inscripcion ins = new InscripcionDAO().buscarPorId(idInscripcion);
        if (ins == null) return false;
        if (buscarPorInscripcion(idInscripcion) != null) return true;

        CursoVersion cv = new CursoVersionDAO().buscarPorId(ins.idCursoVersion);
        if (cv == null) return false;

        Certificado c = new Certificado();
        c.codigoVerificacionCertificado = "CERT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        c.fechaEmisionCertificado = new java.util.Date();
        c.firmaDigitalCertificado = "FIRMA-" + System.currentTimeMillis();
        c.tituloCursoSnapshotCertificado = cv.tituloCursoVersion;
        c.descripcionCursoSnapshotCertificado = cv.descripcionCursoVersion;
        c.numeroVersionCursoCertificado = cv.numeroVersionCursoVersion;
        c.idInscripcion = idInscripcion;
        c.idCursoVersion = cv.getIdCursoVersion();
        return crearCertificado(c);
    }

    public boolean verificarAutenticidadCertificado(String codigoVerificacionCertificado) {
        return buscarPorCodigo(codigoVerificacionCertificado) != null;
    }

    private Certificado mapear(ResultSet rs) throws SQLException {
        Certificado c = new Certificado();
        c.setIdCertificado(rs.getInt("id_certificado"));
        c.codigoVerificacionCertificado = rs.getString("codigo_verificacion_certificado");
        c.fechaEmisionCertificado = rs.getTimestamp("fecha_emision_certificado");
        c.firmaDigitalCertificado = rs.getString("firma_digital_certificado");
        c.tituloCursoSnapshotCertificado = rs.getString("titulo_curso_snapshot_certificado");
        c.descripcionCursoSnapshotCertificado = rs.getString("descripcion_curso_snapshot_certificado");
        c.numeroVersionCursoCertificado = rs.getInt("numero_version_curso_certificado");
        c.idInscripcion = rs.getInt("id_inscripcion");
        c.idCursoVersion = rs.getInt("id_curso_version");
        return c;
    }
}
