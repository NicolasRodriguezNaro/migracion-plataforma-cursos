package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.config.Conexion;
import proyectasaber.domain.SesionEvaluacionOral;
import proyectasaber.domain.enums.EstadoSesionOral;
import proyectasaber.repository.jpa.SesionEvaluacionOralRepository;
import proyectasaber.util.LogUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * Persistencia de sesiones de evaluacion oral sobre Spring Data JPA. Conserva
 * las variantes con Connection para las transacciones y bloqueos FOR UPDATE
 * del flujo oral.
 */
@Service
public class SesionEvaluacionOralJpaService {

    private static final Logger LOG = Logger.getLogger(SesionEvaluacionOralJpaService.class.getName());

    private static final String COLUMNAS = "id_sesion_evaluacion_oral, fecha_inicio_sesion_evaluacion_oral, "
            + "fecha_fin_sesion_evaluacion_oral, estado_sesion_evaluacion_oral, "
            + "proveedor_ia_sesion_evaluacion_oral, modelo_ia_sesion_evaluacion_oral, "
            + "nota_ia_sesion_evaluacion_oral, justificacion_nota_sesion_evaluacion_oral, "
            + "porcentaje_aprobacion_aplicado_sesion_evaluacion_oral, id_evaluacion_oral, "
            + "id_inscripcion, id_servicio_evaluacion_ia ";

    private final SesionEvaluacionOralRepository repository;

    public SesionEvaluacionOralJpaService(SesionEvaluacionOralRepository repository) {
        this.repository = repository;
    }

    public SesionEvaluacionOral buscarPorId(int idSesionEvaluacionOral) {
        try {
            return normalizar(repository.findById(idSesionEvaluacionOral).orElse(null));
        } catch (Exception e) {
            LogUtil.error(LOG, "SesionEvaluacionOralJpaService.buscarPorId", e);
            return null;
        }
    }

    /** Bloquea la fila para finalizar la sesion de forma atomica. */
    public SesionEvaluacionOral buscarPorIdParaActualizar(Connection conn, int idSesionEvaluacionOral)
            throws SQLException {
        String sql = "SELECT " + COLUMNAS
                + "FROM sesion_evaluacion_oral WHERE id_sesion_evaluacion_oral = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idSesionEvaluacionOral);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        }
        return null;
    }

    public SesionEvaluacionOral buscarActivaParaActualizar(Connection conn,
            int idInscripcion, int idEvaluacionOral) throws SQLException {
        String sql = "SELECT " + COLUMNAS
                + "FROM sesion_evaluacion_oral "
                + "WHERE id_inscripcion = ? AND id_evaluacion_oral = ? "
                + "AND estado_sesion_evaluacion_oral IN ('INICIADA','EN_CURSO') "
                + "ORDER BY fecha_inicio_sesion_evaluacion_oral DESC, id_sesion_evaluacion_oral DESC "
                + "LIMIT 1 FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idInscripcion);
            ps.setInt(2, idEvaluacionOral);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        }
        return null;
    }

    public SesionEvaluacionOral buscarActiva(int idInscripcion, int idEvaluacionOral) {
        try {
            List<SesionEvaluacionOral> lista = repository.buscarActivas(idInscripcion, idEvaluacionOral);
            return lista.isEmpty() ? null : normalizar(lista.get(0));
        } catch (Exception e) {
            LogUtil.error(LOG, "SesionEvaluacionOralJpaService.buscarActiva", e);
            return null;
        }
    }

    public List<SesionEvaluacionOral> buscarPorInscripcion(int idInscripcion) {
        try {
            List<SesionEvaluacionOral> lista = repository.findByIdInscripcion(idInscripcion);
            for (SesionEvaluacionOral s : lista) normalizar(s);
            return lista;
        } catch (Exception e) {
            LogUtil.error(LOG, "SesionEvaluacionOralJpaService.buscarPorInscripcion", e);
            return new ArrayList<>();
        }
    }

    public boolean crearSesionEvaluacionOral(SesionEvaluacionOral s) {
        if (s == null) return false;
        try {
            if (s.idServicioEvaluacionIA != null && s.idServicioEvaluacionIA <= 0) {
                s.idServicioEvaluacionIA = null;
            }
            SesionEvaluacionOral guardada = repository.saveAndFlush(s);
            if (guardada != null) {
                s.setIdSesionEvaluacionOral(guardada.getIdSesionEvaluacionOral());
                return true;
            }
        } catch (Exception e) {
            LogUtil.error(LOG, "SesionEvaluacionOralJpaService.crearSesionEvaluacionOral", e);
        }
        return false;
    }

    /** JAVA-04: crea la sesion dentro de la transaccion del llamador. */
    public boolean crearSesionEvaluacionOral(Connection conn, SesionEvaluacionOral s)
            throws SQLException {
        String sql = "INSERT INTO sesion_evaluacion_oral (fecha_inicio_sesion_evaluacion_oral, fecha_fin_sesion_evaluacion_oral, "
                + "estado_sesion_evaluacion_oral, proveedor_ia_sesion_evaluacion_oral, modelo_ia_sesion_evaluacion_oral, "
                + "nota_ia_sesion_evaluacion_oral, justificacion_nota_sesion_evaluacion_oral, "
                + "porcentaje_aprobacion_aplicado_sesion_evaluacion_oral, id_evaluacion_oral, id_inscripcion, id_servicio_evaluacion_ia) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setTimestamp(1, s.fechaInicioSesionEvaluacionOral != null
                    ? new Timestamp(s.fechaInicioSesionEvaluacionOral.getTime())
                    : new Timestamp(System.currentTimeMillis()));
            ps.setTimestamp(2, s.fechaFinSesionEvaluacionOral != null
                    ? new Timestamp(s.fechaFinSesionEvaluacionOral.getTime()) : null);
            ps.setString(3, s.estadoSesionEvaluacionOral != null
                    ? s.estadoSesionEvaluacionOral.name() : "INICIADA");
            ps.setString(4, s.proveedorIASesionEvaluacionOral);
            ps.setString(5, s.modeloIASesionEvaluacionOral);
            ps.setFloat(6, s.notaIASesionEvaluacionOral);
            ps.setString(7, s.justificacionNotaSesionEvaluacionOral);
            ps.setFloat(8, s.porcentajeAprobacionAplicadoSesionEvaluacionOral);
            ps.setInt(9, s.idEvaluacionOral);
            ps.setInt(10, s.idInscripcion);
            if (s.idServicioEvaluacionIA != null && s.idServicioEvaluacionIA > 0) {
                ps.setInt(11, s.idServicioEvaluacionIA);
            } else {
                ps.setNull(11, Types.INTEGER);
            }
            int filas = ps.executeUpdate();
            if (filas <= 0) return false;
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    s.setIdSesionEvaluacionOral(keys.getInt(1));
                } else {
                    throw new SQLException("No se obtuvo el id de la sesion oral");
                }
            }
            return true;
        }
    }

    public boolean actualizarSesionEvaluacionOral(SesionEvaluacionOral s) {
        if (s == null) return false;
        try {
            return repository.actualizarCampos(
                    s.getIdSesionEvaluacionOral(), s.fechaInicioSesionEvaluacionOral,
                    s.fechaFinSesionEvaluacionOral, s.estadoSesionEvaluacionOral,
                    s.proveedorIASesionEvaluacionOral, s.modeloIASesionEvaluacionOral,
                    s.notaIASesionEvaluacionOral, s.justificacionNotaSesionEvaluacionOral,
                    s.porcentajeAprobacionAplicadoSesionEvaluacionOral) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "SesionEvaluacionOralJpaService.actualizarSesionEvaluacionOral", e);
            return false;
        }
    }

    public boolean eliminarSesionEvaluacionOral(int idSesionEvaluacionOral) {
        try {
            if (!repository.existsById(idSesionEvaluacionOral)) return false;
            repository.deleteById(idSesionEvaluacionOral);
            return true;
        } catch (Exception e) {
            LogUtil.error(LOG, "SesionEvaluacionOralJpaService.eliminarSesionEvaluacionOral", e);
            return false;
        }
    }

    public boolean finalizarSesionEvaluacionOral(int idSesionEvaluacionOral,
            float notaIASesionEvaluacionOral, String justificacionSesionEvaluacionOral) {
        try {
            return repository.finalizar(idSesionEvaluacionOral,
                    notaIASesionEvaluacionOral, justificacionSesionEvaluacionOral) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "SesionEvaluacionOralJpaService.finalizarSesionEvaluacionOral", e);
            return false;
        }
    }

    public boolean finalizarSesionEvaluacionOral(Connection conn, int idSesionEvaluacionOral,
            float notaIASesionEvaluacionOral, String justificacionSesionEvaluacionOral) throws SQLException {
        String sql = "UPDATE sesion_evaluacion_oral SET estado_sesion_evaluacion_oral = 'FINALIZADA', "
                + "fecha_fin_sesion_evaluacion_oral = NOW(), nota_ia_sesion_evaluacion_oral = ?, "
                + "justificacion_nota_sesion_evaluacion_oral = ? WHERE id_sesion_evaluacion_oral = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setFloat(1, notaIASesionEvaluacionOral);
            ps.setString(2, justificacionSesionEvaluacionOral);
            ps.setInt(3, idSesionEvaluacionOral);
            return ps.executeUpdate() == 1;
        }
    }

    public boolean marcarErrorSesionEvaluacionOral(int idSesionEvaluacionOral,
            String motivoErrorSesionEvaluacionOral) {
        try {
            return repository.marcarError(idSesionEvaluacionOral, motivoErrorSesionEvaluacionOral) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "SesionEvaluacionOralJpaService.marcarErrorSesionEvaluacionOral", e);
            return false;
        }
    }

    /** JAVA-04: marca error dentro de la transaccion del llamador. */
    public boolean marcarErrorSesionEvaluacionOral(Connection conn, int idSesionEvaluacionOral,
            String motivoErrorSesionEvaluacionOral) throws SQLException {
        String sql = "UPDATE sesion_evaluacion_oral SET estado_sesion_evaluacion_oral = 'ERROR', "
                + "justificacion_nota_sesion_evaluacion_oral = ? WHERE id_sesion_evaluacion_oral = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, motivoErrorSesionEvaluacionOral);
            ps.setInt(2, idSesionEvaluacionOral);
            return ps.executeUpdate() > 0;
        }
    }

    private SesionEvaluacionOral normalizar(SesionEvaluacionOral s) {
        if (s != null && s.idServicioEvaluacionIA == null) s.idServicioEvaluacionIA = 0;
        return s;
    }

    private SesionEvaluacionOral mapear(ResultSet rs) throws SQLException {
        SesionEvaluacionOral s = new SesionEvaluacionOral();
        s.setIdSesionEvaluacionOral(rs.getInt("id_sesion_evaluacion_oral"));
        s.fechaInicioSesionEvaluacionOral = rs.getTimestamp("fecha_inicio_sesion_evaluacion_oral");
        s.fechaFinSesionEvaluacionOral = rs.getTimestamp("fecha_fin_sesion_evaluacion_oral");
        try {
            s.estadoSesionEvaluacionOral = EstadoSesionOral.valueOf(
                    rs.getString("estado_sesion_evaluacion_oral"));
        } catch (Exception e) { }
        s.proveedorIASesionEvaluacionOral = rs.getString("proveedor_ia_sesion_evaluacion_oral");
        s.modeloIASesionEvaluacionOral = rs.getString("modelo_ia_sesion_evaluacion_oral");
        s.notaIASesionEvaluacionOral = rs.getFloat("nota_ia_sesion_evaluacion_oral");
        s.justificacionNotaSesionEvaluacionOral = rs.getString("justificacion_nota_sesion_evaluacion_oral");
        s.porcentajeAprobacionAplicadoSesionEvaluacionOral =
                rs.getFloat("porcentaje_aprobacion_aplicado_sesion_evaluacion_oral");
        s.idEvaluacionOral = rs.getInt("id_evaluacion_oral");
        s.idInscripcion = rs.getInt("id_inscripcion");
        s.idServicioEvaluacionIA = rs.getInt("id_servicio_evaluacion_ia");
        return s;
    }
}
