package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.domain.Administrador;
import proyectasaber.domain.Autodidacta;
import proyectasaber.domain.Docente;
import proyectasaber.domain.Estudiante;
import proyectasaber.domain.PasswordUtil;
import proyectasaber.domain.Usuario;
import proyectasaber.domain.UsuarioRegistro;
import proyectasaber.domain.UsuarioStaff;
import proyectasaber.domain.enums.Rol;
import proyectasaber.repository.jpa.UsuarioRegistroRepository;
import proyectasaber.util.LogUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.logging.Logger;

/**
 * Persistencia de usuarios sobre Spring Data JPA. Conserva las variantes con
 * Connection que participan en las transacciones JDBC de registro y perfil.
 */
@Service
public class UsuarioJpaService {

    private static final Logger LOG = Logger.getLogger(UsuarioJpaService.class.getName());

    private final UsuarioRegistroRepository repository;

    public UsuarioJpaService(UsuarioRegistroRepository repository) {
        this.repository = repository;
    }

    public Usuario buscarPorId(int idUsuario) {
        try {
            return convertir(repository.findById(idUsuario).orElse(null));
        } catch (Exception e) {
            LogUtil.error(LOG, "UsuarioJpaService.buscarPorId", e);
            return null;
        }
    }

    public Usuario buscarPorEmail(String emailUsuario) {
        try {
            return convertir(repository.findByEmailUsuario(emailUsuario).orElse(null));
        } catch (Exception e) {
            LogUtil.error(LOG, "UsuarioJpaService.buscarPorEmail", e);
            return null;
        }
    }

    /** JAVA-01: consulta dentro de una transaccion de perfil. */
    public Usuario buscarPorEmail(Connection conn, String emailUsuario) throws SQLException {
        String sql = "SELECT id_usuario, nombre_usuario, email_usuario, contrasena_hash_usuario, activo_usuario, rol_usuario, "
                + "correo_verificado_usuario, token_verificacion_usuario, fecha_expiracion_verificacion_usuario FROM usuario WHERE email_usuario = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, emailUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapearUsuario(rs);
            }
        }
        return null;
    }

    /** JAVA-01: evita duplicar el correo sin depender de otra config. */
    public boolean existeEmailExcepto(Connection conn, String emailUsuario, int idUsuario)
            throws SQLException {
        String sql = "SELECT COUNT(*) FROM usuario WHERE email_usuario = ? AND id_usuario <> ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, emailUsuario);
            ps.setInt(2, idUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    public List<Usuario> listarTodos() {
        List<Usuario> lista = new ArrayList<>();
        try {
            for (UsuarioRegistro r : repository.findAll()) {
                Usuario u = convertir(r);
                if (u != null) lista.add(u);
            }
        } catch (Exception e) {
            LogUtil.error(LOG, "UsuarioJpaService.listarTodos", e);
        }
        return lista;
    }

    public boolean crearUsuario(Usuario u) {
        if (u == null) return false;
        try {
            UsuarioRegistro r = new UsuarioRegistro();
            r.nombreUsuario = u.nombreUsuario;
            r.emailUsuario = u.emailUsuario;
            r.contrasenaHashUsuario = u.contrasenaHashUsuario;
            r.activoUsuario = u.activoUsuario;
            r.rolUsuario = u.rolUsuario;
            r.correoVerificadoUsuario = u.correoVerificadoUsuario;
            r.tokenVerificacionUsuario = u.tokenVerificacionUsuario;
            r.fechaExpiracionVerificacionUsuario = u.fechaExpiracionVerificacionUsuario;
            UsuarioRegistro guardado = repository.saveAndFlush(r);
            if (guardado != null) {
                u.setIdUsuario(guardado.getIdUsuario());
                return true;
            }
        } catch (Exception e) {
            LogUtil.error(LOG, "UsuarioJpaService.crearUsuario", e);
        }
        return false;
    }

    public boolean crearUsuario(Connection conn, Usuario u) throws SQLException {
        String sql = "INSERT INTO usuario (nombre_usuario, email_usuario, contrasena_hash_usuario, activo_usuario, rol_usuario, "
                + "correo_verificado_usuario, token_verificacion_usuario, fecha_expiracion_verificacion_usuario) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, u.nombreUsuario);
            ps.setString(2, u.emailUsuario);
            ps.setString(3, u.contrasenaHashUsuario);
            ps.setBoolean(4, u.activoUsuario);
            ps.setString(5, u.rolUsuario != null ? u.rolUsuario.name() : null);
            ps.setBoolean(6, u.correoVerificadoUsuario);
            ps.setString(7, u.tokenVerificacionUsuario);
            if (u.fechaExpiracionVerificacionUsuario != null) {
                ps.setTimestamp(8, new Timestamp(u.fechaExpiracionVerificacionUsuario.getTime()));
            } else {
                ps.setTimestamp(8, null);
            }
            if (ps.executeUpdate() == 0) return false;
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) u.setIdUsuario(keys.getInt(1));
            }
            return true;
        }
    }

    public boolean actualizarUsuario(Usuario u) {
        if (u == null) return false;
        try {
            return repository.actualizarCampos(u.getIdUsuario(), u.nombreUsuario,
                    u.emailUsuario, u.contrasenaHashUsuario, u.activoUsuario) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "UsuarioJpaService.actualizarUsuario", e);
            return false;
        }
    }

    public boolean actualizarDatosPerfil(Connection conn, Usuario u) throws SQLException {
        String sql = "UPDATE usuario SET nombre_usuario = ?, email_usuario = ?, "
                + "contrasena_hash_usuario = ? WHERE id_usuario = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, u.nombreUsuario);
            ps.setString(2, u.emailUsuario);
            ps.setString(3, u.contrasenaHashUsuario);
            ps.setInt(4, u.getIdUsuario());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean actualizarDatosPerfilConEmail(Connection conn, Usuario u)
            throws SQLException {
        String sql = "UPDATE usuario SET nombre_usuario = ?, email_usuario = ?, "
                + "contrasena_hash_usuario = ?, correo_verificado_usuario = ?, "
                + "token_verificacion_usuario = ?, fecha_expiracion_verificacion_usuario = ? "
                + "WHERE id_usuario = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, u.nombreUsuario);
            ps.setString(2, u.emailUsuario);
            ps.setString(3, u.contrasenaHashUsuario);
            ps.setBoolean(4, false);
            ps.setString(5, u.tokenVerificacionUsuario);
            if (u.fechaExpiracionVerificacionUsuario != null) {
                ps.setTimestamp(6, new Timestamp(u.fechaExpiracionVerificacionUsuario.getTime()));
            } else {
                ps.setTimestamp(6, null);
            }
            ps.setInt(7, u.getIdUsuario());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean eliminarUsuario(int idUsuario) {
        try {
            if (!repository.existsById(idUsuario)) return false;
            repository.deleteById(idUsuario);
            return true;
        } catch (Exception e) {
            LogUtil.error(LOG, "UsuarioJpaService.eliminarUsuario", e);
            return false;
        }
    }

    public boolean verificarContrasenaUsuario(String emailUsuario, String contrasena) {
        Usuario u = buscarPorEmail(emailUsuario);
        if (u == null) return false;
        boolean correcta = PasswordUtil.verificar(contrasena, u.contrasenaHashUsuario);
        if (correcta && PasswordUtil.necesitaRehash(u.contrasenaHashUsuario)) {
            actualizarContrasenaHashUsuario(emailUsuario, PasswordUtil.hashear(contrasena));
        }
        return correcta;
    }

    public boolean actualizarContrasenaHashUsuario(String emailUsuario, String hash) {
        try {
            return repository.actualizarHashPorEmail(emailUsuario, hash) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "UsuarioJpaService.actualizarContrasenaHashUsuario", e);
            return false;
        }
    }

    public boolean activarUsuario(int idUsuario) {
        return cambiarActivo(idUsuario, true);
    }

    public boolean desactivarUsuario(int idUsuario) {
        return cambiarActivo(idUsuario, false);
    }

    private boolean cambiarActivo(int idUsuario, boolean activo) {
        try {
            return repository.cambiarActivo(idUsuario, activo) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "UsuarioJpaService.cambiarActivo", e);
            return false;
        }
    }

    public boolean marcarCorreoVerificado(int idUsuario) {
        try {
            return repository.marcarCorreoVerificado(idUsuario) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "UsuarioJpaService.marcarCorreoVerificado", e);
            return false;
        }
    }

    public boolean guardarTokenVerificacion(int idUsuario, String tokenHash, Date expiracion) {
        try {
            return repository.guardarTokenVerificacion(idUsuario, tokenHash, expiracion) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "UsuarioJpaService.guardarTokenVerificacion", e);
            return false;
        }
    }

    public Usuario buscarPorTokenVerificacion(String tokenHash) {
        try {
            return convertir(repository.findFirstByTokenVerificacionUsuario(tokenHash).orElse(null));
        } catch (Exception e) {
            LogUtil.error(LOG, "UsuarioJpaService.buscarPorTokenVerificacion", e);
            return null;
        }
    }

    private Usuario convertir(UsuarioRegistro r) {
        if (r == null || r.rolUsuario == null) return null;
        Usuario u;
        switch (r.rolUsuario) {
            case ESTUDIANTE: u = new Estudiante(); break;
            case AUTODIDACTA: u = new Autodidacta(); break;
            case DOCENTE: u = new Docente(); break;
            case ADMINISTRADOR: u = new Administrador(); break;
            case COLABORADOR_ACADEMICO:
            case EDITOR:
            case OPERADOR_FINANCIERO:
            case APROBADOR_FINANCIERO:
            case SOPORTE:
                u = new UsuarioStaff(); break;
            default: return null;
        }
        u.setIdUsuario(r.getIdUsuario());
        u.nombreUsuario = r.nombreUsuario;
        u.emailUsuario = r.emailUsuario;
        u.contrasenaHashUsuario = r.contrasenaHashUsuario;
        u.activoUsuario = r.activoUsuario;
        u.rolUsuario = r.rolUsuario;
        u.correoVerificadoUsuario = r.correoVerificadoUsuario;
        u.tokenVerificacionUsuario = r.tokenVerificacionUsuario;
        u.fechaExpiracionVerificacionUsuario = r.fechaExpiracionVerificacionUsuario;
        return u;
    }

    private Usuario mapearUsuario(ResultSet rs) throws SQLException {
        String rol = rs.getString("rol_usuario");
        if (rol == null) return null;
        Usuario u;
        switch (rol) {
            case "ESTUDIANTE": u = new Estudiante(); break;
            case "AUTODIDACTA": u = new Autodidacta(); break;
            case "DOCENTE": u = new Docente(); break;
            case "ADMINISTRADOR": u = new Administrador(); break;
            case "COLABORADOR_ACADEMICO":
            case "EDITOR":
            case "OPERADOR_FINANCIERO":
            case "APROBADOR_FINANCIERO":
            case "SOPORTE":
                u = new UsuarioStaff(); break;
            default: return null;
        }
        u.setIdUsuario(rs.getInt("id_usuario"));
        u.nombreUsuario = rs.getString("nombre_usuario");
        u.emailUsuario = rs.getString("email_usuario");
        u.contrasenaHashUsuario = rs.getString("contrasena_hash_usuario");
        u.activoUsuario = rs.getBoolean("activo_usuario");
        try { u.rolUsuario = Rol.valueOf(rol); } catch (Exception ex) { u.rolUsuario = null; }
        try {
            u.correoVerificadoUsuario = rs.getBoolean("correo_verificado_usuario");
        } catch (SQLException e) {
            u.correoVerificadoUsuario = true;
        }
        try {
            u.tokenVerificacionUsuario = rs.getString("token_verificacion_usuario");
        } catch (SQLException e) {
            u.tokenVerificacionUsuario = null;
        }
        try {
            u.fechaExpiracionVerificacionUsuario = rs.getTimestamp("fecha_expiracion_verificacion_usuario");
        } catch (SQLException e) {
            u.fechaExpiracionVerificacionUsuario = null;
        }
        return u;
    }
}
