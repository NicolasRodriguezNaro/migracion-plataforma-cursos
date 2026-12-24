package proyectasaber.security;

import proyectasaber.config.ConfiguracionBD;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * JAVA-001: cookie de sesion HttpOnly para la web.
 *
 * El token ya no se guarda en localStorage ni se devuelve en el JSON de login.
 * La cookie cubre /MiCurosSof, por lo que tambien autentica /uploads.
 */
public final class SesionCookie {

    public static final String NOMBRE = "MiCurosSofSession";
    private static final int MAX_AGE_SEGUNDOS = 86400;

    private SesionCookie() {
    }

    public static void emitir(HttpServletRequest req, HttpServletResponse res, String token) {
        if (token == null || token.trim().isEmpty()) return;
        res.addHeader("Set-Cookie", construir(req, token.trim(), MAX_AGE_SEGUNDOS));
    }

    public static void limpiar(HttpServletRequest req, HttpServletResponse res) {
        res.addHeader("Set-Cookie", construir(req, "", 0));
    }

    public static String leer(HttpServletRequest req) {
        Cookie[] cookies = req.getCookies();
        if (cookies == null) return null;
        for (Cookie c : cookies) {
            if (NOMBRE.equals(c.getName())) {
                String valor = c.getValue();
                return valor == null ? null : valor.trim();
            }
        }
        return null;
    }

    /**
     * Comprueba que Origin/Referer coincidan (esquema, host y puerto) con un
     * origen autorizado.
     *
     * JAVA-002: si la peticion lleva la cookie de sesion, Origin (o Referer)
     * es OBLIGATORIO; los navegadores lo envian en todo fetch POST/DELETE al
     * mismo origen, asi que su ausencia con cookie se rechaza en lugar de
     * depender solo de SameSite=Strict. Sin cookie (clientes que usan
     * X-Token-Sesion) no hay credencial ambiental que falsificar y se acepta.
     */
    public static boolean origenValido(HttpServletRequest req) {
        String origen = req.getHeader("Origin");
        if (origen == null || origen.trim().isEmpty()) origen = req.getHeader("Referer");
        if (origen == null || origen.trim().isEmpty()) {
            String cookie = leer(req);
            return cookie == null || cookie.isEmpty();
        }
        return ConfiguracionBD.esOrigenPermitido(origen, req);
    }

    private static String construir(HttpServletRequest req, String valor, int maxAge) {
        StringBuilder sb = new StringBuilder();
        sb.append(NOMBRE).append('=').append(valor)
          .append("; Path=").append(ruta(req))
          .append("; Max-Age=").append(maxAge)
          .append("; HttpOnly")
          .append("; SameSite=Strict");
        if (esSeguro(req)) sb.append("; Secure");
        return sb.toString();
    }

    private static String ruta(HttpServletRequest req) {
        String ctx = req.getContextPath();
        return (ctx == null || ctx.isEmpty()) ? "/" : ctx;
    }

    /**
     * JAVA-003: la cookie lleva Secure SIEMPRE, sin excepciones. Los
     * navegadores aceptan cookies Secure tambien en http://localhost.
     */
    private static boolean esSeguro(HttpServletRequest req) {
        return true;
    }

    /**
     * JAVA-004 (auditoria 6): excepcion de desarrollo para iniciar sesion por
     * HTTP en el propio equipo. Desactivada por defecto; solo se habilita a
     * proposito con -Dmicursos.dev.httpLocal=true. Con
     * seguridad.forzarHttps=true (valor por defecto) el HTTP se redirige a
     * HTTPS antes del login, por lo que la excepcion queda inactiva. Se
     * mantiene para no romper las pruebas locales; no se usa en produccion.
     */
    public static final String PROP_DEV_HTTP_LOCAL = "micursos.dev.httpLocal";

    public static boolean devHttpLocalHabilitado() {
        return Boolean.parseBoolean(System.getProperty(PROP_DEV_HTTP_LOCAL, "false"));
    }

    /**
     * JAVA-003: indica si es aceptable crear una sesion por esta conexion:
     * HTTPS (directo o via proxy de confianza). El HTTP en loopback solo se
     * admite si PROP_DEV_HTTP_LOCAL esta activada explicitamente.
     */
    public static boolean transporteSeguroParaSesion(HttpServletRequest req) {
        return ConfiguracionBD.esSolicitudSegura(req)
                || (devHttpLocalHabilitado() && esDesarrolloLocal(req));
    }

    /** HTTP sin TLS cuyo cliente y Host son loopback (localhost). */
    static boolean esDesarrolloLocal(HttpServletRequest req) {
        if (req == null || ConfiguracionBD.esSolicitudSegura(req)) return false;
        try {
            String ip = req.getRemoteAddr();
            if (ip == null || !java.net.InetAddress.getByName(ip.trim()).isLoopbackAddress()) {
                return false;
            }
        } catch (Exception e) {
            return false;
        }
        String host = req.getHeader("Host");
        if (host == null || host.trim().isEmpty()) host = req.getServerName();
        if (host == null) return false;
        String h = host.trim().toLowerCase(java.util.Locale.ROOT);
        if (h.startsWith("[")) {
            int fin = h.indexOf(']');
            if (fin > 0) h = h.substring(0, fin + 1);
        } else {
            int dosPuntos = h.indexOf(':');
            if (dosPuntos >= 0) h = h.substring(0, dosPuntos);
        }
        return "localhost".equals(h) || "127.0.0.1".equals(h) || "[::1]".equals(h);
    }
}
