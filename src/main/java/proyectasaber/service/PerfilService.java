package proyectasaber.service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Date;
import proyectasaber.domain.Administrador;
import proyectasaber.domain.Docente;
import proyectasaber.domain.Estudiante;
import proyectasaber.domain.TokenUtil;
import proyectasaber.domain.Usuario;
import proyectasaber.repository.jdbc.AdministradorDAO;
import proyectasaber.repository.jdbc.DocenteDAO;
import proyectasaber.repository.jdbc.EstudianteDAO;
import proyectasaber.repository.jdbc.UsuarioDAO;

/**
 * JAVA-01 / JAVA-02 / JAVA-04: reglas comunes de actualizacion de perfil.
 *
 * - Valida el correo y evita duplicados dentro de la misma transaccion.
 * - Si el correo cambia, reinicia la verificacion y genera un token nuevo.
 * - Actualiza el usuario y su perfil especializado en una sola transaccion.
 * - Si cambia la contrasena, revoca las demas sesiones del usuario.
 */
public final class PerfilService {

    private static final long VERIFICACION_MS = 24L * 60L * 60L * 1000L;

    private PerfilService() {
    }

    public static class Resultado {
        public String error;
        public boolean emailCambio;
        public String emailNuevo;
        public String enlaceVerificacion;

        public boolean ok() {
            return error == null;
        }
    }

    /**
     * Actualiza el usuario dentro de una transaccion ya abierta por el
     * llamador. El llamador debe hacer commit o rollback.
     *
     * @param actualizarPerfilEspecifico true para docente/estudiante/admin.
     * @param idSesionActual sesion que se conserva al cambiar la clave; 0
     *        para revocar todas (cambio hecho por un administrador).
     */
    public static Resultado actualizar(Connection conn, Usuario u,
            String emailOriginal, boolean contrasenaCambiada,
            int idSesionActual, String baseUrl,
            boolean actualizarPerfilEspecifico) throws SQLException {
        Resultado res = new Resultado();
        UsuarioDAO usuarioDAO = new UsuarioDAO();

        String emailNuevo = u.emailUsuario != null ? u.emailUsuario.trim() : "";
        if (emailNuevo.isEmpty()) {
            res.error = "El correo es obligatorio";
            return res;
        }
        if (!emailValido(emailNuevo)) {
            res.error = "El correo no es valido";
            return res;
        }
        u.emailUsuario = emailNuevo;

        boolean cambioEmail = emailOriginal == null
                || !emailOriginal.trim().equalsIgnoreCase(emailNuevo);

        if (cambioEmail) {
            if (usuarioDAO.existeEmailExcepto(conn, emailNuevo, u.getIdUsuario())) {
                res.error = "El email ya esta registrado";
                return res;
            }
            if (baseUrl == null || baseUrl.trim().isEmpty()) {
                res.error = "No se pudo resolver la URL base para la verificacion";
                return res;
            }
            String tokenPlano = TokenUtil.generarToken();
            u.correoVerificadoUsuario = false;
            u.tokenVerificacionUsuario = TokenUtil.hashToken(tokenPlano);
            u.fechaExpiracionVerificacionUsuario =
                    new Date(System.currentTimeMillis() + VERIFICACION_MS);

            if (!usuarioDAO.actualizarDatosPerfilConEmail(conn, u)) {
                res.error = "No se pudo actualizar el correo";
                return res;
            }
            res.emailCambio = true;
            res.emailNuevo = emailNuevo;
            res.enlaceVerificacion = quitarBarraFinal(baseUrl)
                    + "/verificar-correo.html?token=" + tokenPlano;
        } else {
            if (!usuarioDAO.actualizarDatosPerfil(conn, u)) {
                res.error = "No se pudo actualizar el perfil";
                return res;
            }
        }

        if (actualizarPerfilEspecifico) {
            boolean okPerfil;
            if (u instanceof Estudiante) {
                okPerfil = new EstudianteDAO().actualizarEstudiante(conn, (Estudiante) u);
            } else if (u instanceof Docente) {
                okPerfil = new DocenteDAO().actualizarDocente(conn, (Docente) u);
            } else if (u instanceof Administrador) {
                okPerfil = new AdministradorDAO().actualizarAdministrador(conn,
                        (Administrador) u);
            } else {
                okPerfil = true;
            }
            if (!okPerfil) {
                res.error = "No se pudo actualizar el perfil especializado";
                return res;
            }
        }

        if (contrasenaCambiada) {
            // JAVA-04: misma conexion/transaccion que el cambio de clave.
            eliminarSesionesExcepto(conn, u.getIdUsuario(), idSesionActual);
        }
        return res;
    }

    private static void eliminarSesionesExcepto(Connection conn, int idUsuario,
            int idSesionActual) throws SQLException {
        String sql = idSesionActual > 0
                ? "DELETE FROM sesion WHERE id_usuario = ? AND id_sesion <> ?"
                : "DELETE FROM sesion WHERE id_usuario = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUsuario);
            if (idSesionActual > 0) ps.setInt(2, idSesionActual);
            ps.executeUpdate();
        }
    }

    public static boolean emailValido(String email) {
        if (email == null) return false;
        String e = email.trim();
        return e.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
                && e.length() <= 150;
    }

    private static String quitarBarraFinal(String url) {
        String u = url.trim();
        while (u.endsWith("/")) u = u.substring(0, u.length() - 1);
        return u;
    }
}
