package proyectasaber.security;

import proyectasaber.config.ConfiguracionBD;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Fuerza HTTPS, valida la cabecera Host y agrega las cabeceras de seguridad.
 * Equivalente Spring del filtro HttpsFilter de la version con Tomcat.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class HttpsFilter extends OncePerRequestFilter {

    /** CSP estricta para respuestas JSON de la API. */
    public static final String CSP_API =
            "default-src 'none'; "
            + "frame-ancestors 'none'; "
            + "base-uri 'none'; "
            + "form-action 'none'; "
            + "object-src 'none'";

    private static String cspPagina(HttpServletRequest req) {
        String host = ConfiguracionBD.getAutoridadCanonica(req);
        return "default-src 'self'; "
                + "script-src 'self' " + CspHashes.SCRIPT_HASHES
                + " https://*.wompi.co; "
                + "script-src-attr 'unsafe-inline'; "
                + "style-src 'self' " + CspHashes.STYLE_HASHES
                + " https://fonts.googleapis.com https://*.wompi.co; "
                + "style-src-attr 'unsafe-inline'; "
                + "font-src 'self' https://fonts.gstatic.com data:; "
                + "img-src 'self' data: blob: https://*.wompi.co; "
                + "media-src 'self' blob: data:; "
                + "connect-src 'self' https://*.wompi.co wss://" + host + "; "
                + "frame-src 'self' https://*.wompi.co; "
                + "frame-ancestors 'none'; "
                + "base-uri 'self'; "
                + "form-action 'self' https://*.wompi.co; "
                + "object-src 'none'";
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {

        boolean configurada = ConfiguracionBD.estaConfigurada();

        // No se procesa una solicitud con Host no autorizado.
        if (configurada && !ConfiguracionBD.esHostSolicitudPermitido(req)) {
            res.setStatus(400);
            res.setContentType("text/plain;charset=UTF-8");
            res.getWriter().print("Solicitud no valida");
            return;
        }

        String path = req.getRequestURI().substring(req.getContextPath().length());

        res.setHeader("Content-Security-Policy",
                path.startsWith("/api/") ? CSP_API : cspPagina(req));
        res.setHeader("X-Content-Type-Options", "nosniff");
        res.setHeader("X-Frame-Options", "DENY");
        res.setHeader("Referrer-Policy", "no-referrer");

        if (!configurada) {
            // Sin .env no hay instalador web: se responde un error claro.
            res.setStatus(503);
            res.setContentType("text/plain;charset=UTF-8");
            res.setHeader("Cache-Control", "no-store");
            res.getWriter().print("ProyectaSaber no esta configurado. Crea el archivo .env "
                    + "o define las variables de entorno DB_HOST, DB_NAME y DB_USER. "
                    + "Consulta .env.example en el proyecto.");
            return;
        }

        boolean esSeguro = ConfiguracionBD.esSolicitudSegura(req);

        if (esSeguro) {
            res.setHeader("Strict-Transport-Security",
                    "max-age=31536000; includeSubDomains");
        } else if (ConfiguracionBD.isForzarHttps()) {
            String url;
            try {
                url = ConfiguracionBD.construirRedireccionHttpsSegura(req);
            } catch (IllegalStateException e) {
                res.setStatus(400);
                res.setContentType("text/plain;charset=UTF-8");
                res.getWriter().print("Solicitud no valida");
                return;
            }
            res.setStatus(308);
            res.setHeader("Location", url);
            return;
        }

        chain.doFilter(req, res);
    }
}
