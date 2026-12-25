package proyectasaber.service;

import proyectasaber.config.Conexion;
import proyectasaber.domain.JsonUtil;
import proyectasaber.domain.LoginConcurrencyGuard;
import proyectasaber.domain.PasswordUtil;
import proyectasaber.domain.TokenUtil;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Date;
import java.util.Locale;

/**
 * Recuperacion de contrasena en tres pasos:
 *   1. solicitar: envia un codigo de 6 digitos al correo (15 minutos).
 *   2. verificarCodigo: valida el codigo y entrega un ticket de un solo uso.
 *   3. restablecer: cambia la contrasena con el ticket y revoca las sesiones.
 *
 * Portada de RecuperacionContrasenaServlet. No conoce HTTP: el controlador
 * se encarga de Origin, HTTPS, estados HTTP y del parseo de parametros.
 *
 * No revela si el correo existe. El codigo se guarda como hash PBKDF2 y el
 * ticket como SHA-256. Ambos se invalidan al usarse.
 */
@Service
public class RecuperacionService {

    private static final long MINUTO_MS = 60L * 1000L;
    private static final long VIGENCIA_CODIGO_MS = 15L * MINUTO_MS;
    private static final long VIGENCIA_TICKET_MS = 10L * MINUTO_MS;
    private static final SecureRandom RANDOM = new SecureRandom();

    private static final String MENSAJE_SOLICITUD =
            "Si el correo esta registrado, recibiras un codigo de verificacion.";
    private static final String MENSAJE_CODIGO_INVALIDO =
            "El codigo es invalido o expiro. Solicita uno nuevo.";

    private final RecuperacionContrasenaJpaService recuperacionJpaService;
    private final SesionService sesionService;
    private final LimiteAccionService limiteAccionService;

    public RecuperacionService(SesionService sesionService,
                               LimiteAccionService limiteAccionService,
                               RecuperacionContrasenaJpaService recuperacionJpaService) {
        this.sesionService = sesionService;
        this.limiteAccionService = limiteAccionService;
        this.recuperacionJpaService = recuperacionJpaService;
    }

    /** Resultado generico de una operacion: estado HTTP + cuerpo JSON. */
    public record Resultado(int status, String json) {
    }

    // ---------- Paso 1: solicitar codigo ----------

    public Resultado solicitar(String email, String ip) {
        if (!PerfilService.emailValido(email)) {
            // Misma respuesta que un correo valido pero no registrado.
            return okMensaje(MENSAJE_SOLICITUD);
        }
        String emailNorm = email.trim().toLowerCase(Locale.ROOT);
        String claveEmail = TokenUtil.hashToken("recuperacion:email:" + emailNorm);
        String claveIp = TokenUtil.hashToken("recuperacion:ip:" + ip);

        try {
            boolean permitido = limiteAccionService.permitirYRegistrar(
                    claveEmail, 3, VIGENCIA_CODIGO_MS, MINUTO_MS,
                    claveIp, 10, VIGENCIA_CODIGO_MS);
            if (!permitido) {
                return okMensaje(MENSAJE_SOLICITUD);
            }
        } catch (SQLException e) {
            // Fail closed: si no se puede limitar, no se envia nada.
            System.err.println("[Recuperacion] No se pudo verificar el limite de solicitudes");
            return okMensaje(MENSAJE_SOLICITUD);
        }

        RecuperacionContrasenaJpaService.Datos datos = recuperacionJpaService.buscarPorEmail(emailNorm);
        if (datos == null) {
            // Mismo costo criptografico que un correo existente para no
            // revelar por tiempo si la cuenta esta registrada.
            LoginConcurrencyGuard.Token permiso = LoginConcurrencyGuard.adquirir(ip);
            if (permiso != null) {
                try {
                    PasswordUtil.verificarFicticio("000000");
                } finally {
                    LoginConcurrencyGuard.liberar(permiso);
                }
            }
            return okMensaje(MENSAJE_SOLICITUD);
        }
        LoginConcurrencyGuard.Token permiso = LoginConcurrencyGuard.adquirir(ip);
        if (permiso == null) {
            return new Resultado(429,
                    "{\"error\":\"Servicio temporalmente ocupado. Intenta de nuevo en unos segundos.\"}");
        }
        try {
            String codigo = generarCodigo();
            String hash = PasswordUtil.hashear(codigo);
            Date expiracion = new Date(System.currentTimeMillis() + VIGENCIA_CODIGO_MS);
            if (recuperacionJpaService.guardarCodigo(datos.idUsuario, hash, expiracion)) {
                CorreoService.ResultadoEnvio envio =
                        CorreoService.enviarCodigoRecuperacion(
                                datos.email, datos.nombre, codigo,
                                (int) (VIGENCIA_CODIGO_MS / MINUTO_MS));
                if (!envio.ok) {
                    System.err.println("[Recuperacion] No se pudo enviar el codigo");
                }
            }
        } finally {
            LoginConcurrencyGuard.liberar(permiso);
        }
        return okMensaje(MENSAJE_SOLICITUD);
    }

    // ---------- Paso 2: verificar codigo ----------

    public Resultado verificarCodigo(String email, String codigo, String ip) {
        if (!PerfilService.emailValido(email) || codigo == null
                || !codigo.trim().matches("\\d{6}")) {
            return error(400, MENSAJE_CODIGO_INVALIDO);
        }
        String emailNorm = email.trim().toLowerCase(Locale.ROOT);
        String claveEmail = TokenUtil.hashToken("recuperacion:codigo:" + emailNorm);
        String claveIp = TokenUtil.hashToken("recuperacion:codigo:ip:" + ip);

        try {
            boolean permitido = limiteAccionService.permitirYRegistrar(
                    claveEmail, 5, VIGENCIA_CODIGO_MS, 0L,
                    claveIp, 20, VIGENCIA_CODIGO_MS);
            if (!permitido) {
                return error(429, "Demasiados intentos. Solicita un codigo nuevo.");
            }
        } catch (SQLException e) {
            return error(503, "Servicio temporalmente no disponible");
        }

        RecuperacionContrasenaJpaService.Datos datos = recuperacionJpaService.buscarPorEmail(emailNorm);
        if (datos == null || datos.hashCodigo == null || datos.hashCodigo.trim().isEmpty()
                || datos.expiracionCodigo == null
                || datos.expiracionCodigo.before(new Date())) {
            LoginConcurrencyGuard.Token permiso = LoginConcurrencyGuard.adquirir(ip);
            if (permiso != null) {
                try {
                    PasswordUtil.verificarFicticio(codigo.trim());
                } finally {
                    LoginConcurrencyGuard.liberar(permiso);
                }
            }
            return error(200, MENSAJE_CODIGO_INVALIDO);
        }

        boolean codigoOk;
        LoginConcurrencyGuard.Token permiso = LoginConcurrencyGuard.adquirir(ip);
        if (permiso == null) {
            return new Resultado(429,
                    "{\"error\":\"Servicio temporalmente ocupado. Intenta de nuevo en unos segundos.\"}");
        }
        try {
            codigoOk = PasswordUtil.verificar(codigo.trim(), datos.hashCodigo);
        } finally {
            LoginConcurrencyGuard.liberar(permiso);
        }
        if (!codigoOk) {
            return error(200, MENSAJE_CODIGO_INVALIDO);
        }

        String ticket = TokenUtil.generarToken();
        String hashTicket = TokenUtil.hashToken(ticket);
        Date expiracion = new Date(System.currentTimeMillis() + VIGENCIA_TICKET_MS);
        if (!recuperacionJpaService.guardarTicket(datos.idUsuario, hashTicket, expiracion)) {
            return error(500, "No se pudo completar la verificacion");
        }
        return new Resultado(200, "{\"ok\":true,\"ticket\":\"" + escapeJson(ticket)
                + "\",\"mensaje\":\"Codigo verificado\"}");
    }

    // ---------- Paso 3: restablecer contrasena ----------

    public Resultado restablecer(String ticket, String nueva, String confirmacion, String ip) {
        if (ticket == null || ticket.trim().isEmpty()) {
            return error(400, "La solicitud de recuperacion no es valida");
        }
        String errorPass = PasswordUtil.validar(nueva);
        if (errorPass != null) {
            return error(400, errorPass);
        }
        if (confirmacion == null || !nueva.equals(confirmacion)) {
            return error(400, "Las contrasenas no coinciden");
        }

        String hash;
        LoginConcurrencyGuard.Token permiso = LoginConcurrencyGuard.adquirir(ip);
        if (permiso == null) {
            return new Resultado(429,
                    "{\"error\":\"Servicio temporalmente ocupado. Intenta de nuevo en unos segundos.\"}");
        }
        try {
            hash = PasswordUtil.hashear(nueva);
        } finally {
            LoginConcurrencyGuard.liberar(permiso);
        }

        String hashTicket = TokenUtil.hashToken(ticket.trim());
        try (Connection conn = Conexion.getConnection()) {
            conn.setAutoCommit(false);
            try {
                RecuperacionContrasenaJpaService.Datos datos =
                        recuperacionJpaService.buscarPorTicket(conn, hashTicket);
                if (datos == null || datos.expiracionTicket == null
                        || datos.expiracionTicket.before(new Date())) {
                    conn.rollback();
                    return error(200,
                            "El enlace de recuperacion expiro. Solicita un nuevo codigo.");
                }
                if (!recuperacionJpaService.actualizarContrasena(conn, datos.idUsuario, hash)) {
                    throw new SQLException("No se pudo actualizar la contrasena");
                }
                // Cerrar todas las sesiones del usuario, incluida cualquiera
                // abierta antes de la recuperacion.
                sesionService.eliminarPorUsuarioExcepto(conn, datos.idUsuario, 0);
                conn.commit();
                return okMensaje("Contrasena actualizada. Ya puedes iniciar sesion.");
            } catch (Exception e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (Exception e) {
            System.err.println("[Recuperacion] No se pudo restablecer la contrasena: "
                    + e.getClass().getSimpleName());
            return error(500, "No se pudo restablecer la contrasena. Intenta de nuevo.");
        }
    }

    // ---------- Apoyo ----------

    private String generarCodigo() {
        return String.format(Locale.ROOT, "%06d", RANDOM.nextInt(1_000_000));
    }

    private Resultado okMensaje(String mensaje) {
        return new Resultado(200, "{\"mensaje\":\"" + escapeJson(mensaje) + "\"}");
    }

    private Resultado error(int status, String mensaje) {
        return new Resultado(status, "{\"error\":\"" + escapeJson(mensaje) + "\"}");
    }

    private String escapeJson(String s) {
        return JsonUtil.escape(s);
    }
}
