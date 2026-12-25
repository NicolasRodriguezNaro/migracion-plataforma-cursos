package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.domain.UsuarioRegistro;
import proyectasaber.repository.jpa.UsuarioRegistroRepository;
import proyectasaber.util.LogUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Date;
import java.util.logging.Logger;

/**
 * Recuperacion de contrasena sobre Spring Data JPA. Conserva las variantes con
 * Connection para la transaccion de cambio de contrasena y revocacion de
 * sesiones.
 */
@Service
public class RecuperacionContrasenaJpaService {

    private static final Logger LOG =
            Logger.getLogger(RecuperacionContrasenaJpaService.class.getName());

    public static class Datos {
        public int idUsuario;
        public String nombre;
        public String email;
        public String hashCodigo;
        public Date expiracionCodigo;
        public Date expiracionTicket;
    }

    private final UsuarioRegistroRepository repository;

    public RecuperacionContrasenaJpaService(UsuarioRegistroRepository repository) {
        this.repository = repository;
    }

    public Datos buscarPorEmail(String email) {
        try {
            UsuarioRegistro u = repository.findByEmailUsuario(email).orElse(null);
            if (u == null) return null;
            Datos d = new Datos();
            d.idUsuario = u.getIdUsuario();
            d.nombre = u.nombreUsuario;
            d.email = u.emailUsuario;
            d.hashCodigo = u.tokenRecuperacionUsuario;
            d.expiracionCodigo = u.fechaExpiracionRecuperacionUsuario;
            return d;
        } catch (Exception e) {
            LogUtil.error(LOG, "RecuperacionContrasenaJpaService.buscarPorEmail", e);
            return null;
        }
    }

    public boolean guardarCodigo(int idUsuario, String hashCodigo, Date expiracion) {
        if (expiracion == null) return false;
        try {
            return repository.guardarCodigoRecuperacion(idUsuario, hashCodigo, expiracion) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "RecuperacionContrasenaJpaService.guardarCodigo", e);
            return false;
        }
    }

    public boolean guardarTicket(int idUsuario, String hashTicket, Date expiracion) {
        if (expiracion == null) return false;
        try {
            return repository.guardarTicketRecuperacion(idUsuario, hashTicket, expiracion) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "RecuperacionContrasenaJpaService.guardarTicket", e);
            return false;
        }
    }

    /** Busca el ticket dentro de la transaccion de cambio de contrasena. */
    public Datos buscarPorTicket(Connection conn, String hashTicket) throws SQLException {
        String sql = "SELECT id_usuario, nombre_usuario, email_usuario, "
                + "fecha_expiracion_ticket_usuario FROM usuario "
                + "WHERE ticket_recuperacion_usuario = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, hashTicket);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Datos d = new Datos();
                    d.idUsuario = rs.getInt("id_usuario");
                    d.nombre = rs.getString("nombre_usuario");
                    d.email = rs.getString("email_usuario");
                    d.expiracionTicket = rs.getTimestamp("fecha_expiracion_ticket_usuario");
                    return d;
                }
            }
        }
        return null;
    }

    public boolean actualizarContrasena(Connection conn, int idUsuario, String hash)
            throws SQLException {
        String sql = "UPDATE usuario SET contrasena_hash_usuario = ?, "
                + "correo_verificado_usuario = 1, "
                + "token_verificacion_usuario = NULL, "
                + "fecha_expiracion_verificacion_usuario = NULL, "
                + "token_recuperacion_usuario = NULL, "
                + "fecha_expiracion_recuperacion_usuario = NULL, "
                + "ticket_recuperacion_usuario = NULL, "
                + "fecha_expiracion_ticket_usuario = NULL "
                + "WHERE id_usuario = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, hash);
            ps.setInt(2, idUsuario);
            return ps.executeUpdate() > 0;
        }
    }
}
