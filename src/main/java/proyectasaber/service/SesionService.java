package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.domain.Sesion;
import proyectasaber.domain.TokenUtil;
import proyectasaber.repository.jpa.SesionRepository;
import proyectasaber.util.LogUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Date;
import java.util.logging.Logger;

/**
 * Sesiones de usuario sobre Spring Data JPA. Conserva los nombres y la
 * semantica de SesionDAO: el token se guarda hasheado con SHA-256 y las
 * operaciones que participan en transacciones JDBC siguen usando la conexion
 * recibida.
 */
@Service
public class SesionService {

    private static final Logger LOG = Logger.getLogger(SesionService.class.getName());

    private final SesionRepository repository;

    public SesionService(SesionRepository repository) {
        this.repository = repository;
    }

    public Sesion buscarPorId(int idSesion) {
        try {
            return repository.findById(idSesion).orElse(null);
        } catch (Exception e) {
            LogUtil.error(LOG, "SesionService.buscarPorId", e);
            return null;
        }
    }

    public Sesion buscarPorToken(String tokenSesion) {
        try {
            return repository.findByTokenSesion(TokenUtil.hashToken(tokenSesion)).orElse(null);
        } catch (Exception e) {
            LogUtil.error(LOG, "SesionService.buscarPorToken", e);
            return null;
        }
    }

    public boolean crearSesion(Sesion s) {
        if (s == null) return false;
        try {
            // Se persiste una entidad separada para no reemplazar el token plano
            // que el llamador conserva en memoria para emitir la cookie.
            Sesion entidad = new Sesion();
            entidad.tokenSesion = TokenUtil.hashToken(s.tokenSesion);
            entidad.fechaInicioSesion = s.fechaInicioSesion != null
                    ? s.fechaInicioSesion : new Date();
            entidad.fechaExpiracionSesion = s.fechaExpiracionSesion;
            entidad.idUsuario = s.idUsuario;
            Sesion guardada = repository.saveAndFlush(entidad);
            if (guardada != null) {
                s.setIdSesion(guardada.getIdSesion());
                return true;
            }
        } catch (Exception e) {
            LogUtil.error(LOG, "SesionService.crearSesion", e);
        }
        return false;
    }

    public boolean actualizarSesion(Sesion s) {
        if (s == null) return false;
        try {
            if (!repository.existsById(s.getIdSesion())) return false;
            int filas = repository.actualizarCampos(
                    s.getIdSesion(),
                    TokenUtil.hashToken(s.tokenSesion),
                    s.fechaInicioSesion,
                    s.fechaExpiracionSesion,
                    s.idUsuario);
            return filas > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "SesionService.actualizarSesion", e);
            return false;
        }
    }

    public boolean cerrarSesion(int idSesion) {
        return eliminarSesion(idSesion);
    }

    public boolean validarSesion(String tokenSesion) {
        try {
            return repository.contarVigentesPorToken(TokenUtil.hashToken(tokenSesion)) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "SesionService.validarSesion", e);
            return false;
        }
    }

    public int eliminarExpiradas() {
        try {
            return repository.eliminarExpiradas();
        } catch (Exception e) {
            return 0;
        }
    }

    public boolean eliminarSesion(int idSesion) {
        try {
            if (!repository.existsById(idSesion)) return false;
            repository.deleteById(idSesion);
            return true;
        } catch (Exception e) {
            LogUtil.error(LOG, "SesionService.eliminarSesion", e);
            return false;
        }
    }

    /**
     * Revoca las sesiones del usuario. Si idSesionActual es mayor que cero se
     * conserva esa sesion (cambio de clave propio); si es cero se eliminan todas.
     */
    public int eliminarPorUsuarioExcepto(int idUsuario, int idSesionActual) {
        try {
            return idSesionActual > 0
                    ? repository.eliminarPorUsuarioExcepto(idUsuario, idSesionActual)
                    : repository.eliminarPorUsuario(idUsuario);
        } catch (Exception e) {
            LogUtil.error(LOG, "SesionService.eliminarPorUsuarioExcepto", e);
            return 0;
        }
    }

    /**
     * Variante para participar en la misma transaccion JDBC del cambio de
     * contrasena. No abre ni cierra la conexion recibida.
     */
    public int eliminarPorUsuarioExcepto(Connection conn, int idUsuario,
            int idSesionActual) throws SQLException {
        String sql = idSesionActual > 0
                ? "DELETE FROM sesion WHERE id_usuario = ? AND id_sesion <> ?"
                : "DELETE FROM sesion WHERE id_usuario = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUsuario);
            if (idSesionActual > 0) ps.setInt(2, idSesionActual);
            return ps.executeUpdate();
        }
    }
}
