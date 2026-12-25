package proyectasaber.security;

import proyectasaber.config.ConfiguracionBD;
import proyectasaber.domain.Sesion;
import proyectasaber.domain.Usuario;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import proyectasaber.service.RolJpaService;
import proyectasaber.service.SesionService;
import proyectasaber.service.UsuarioJpaService;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Set;

/**
 * Filtro de autenticacion y autorizacion para /api/* (equivalente Spring del
 * filtro AuthFilter de la version con Tomcat).
 *
 * - Exige token de sesion (X-Token-Sesion o cookie HttpOnly) salvo endpoints publicos.
 * - Inyecta el usuario autenticado como atributos del request.
 * - Aplica una restriccion gruesa por rol; cada controlador valida ademas la
 *   propiedad del recurso (curso, evaluacion, inscripcion, etc.).
 * - Sin .env, todas las rutas de la API responden 503.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class AuthFilter extends OncePerRequestFilter {

    public static final String ATTR_USUARIO_ID = "usuarioId";
    public static final String ATTR_USUARIO_ROL = "usuarioRol";
    public static final String ATTR_ROLES = "usuarioRoles";
    public static final String ATTR_PERMISOS = "usuarioPermisos";
    public static final String ATTR_SESION_ID = "sesionId";

    private final SesionService sesionService;
    private final UsuarioJpaService usuarioJpaService;
    private final RolJpaService rolJpaService;

    public AuthFilter(SesionService sesionService, RolJpaService rolJpaService,
                      UsuarioJpaService usuarioJpaService) {
        this.sesionService = sesionService;
        this.rolJpaService = rolJpaService;
        this.usuarioJpaService = usuarioJpaService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {

        String path = req.getRequestURI().substring(req.getContextPath().length());
        if (!path.startsWith("/api/")) {
            chain.doFilter(req, res);
            return;
        }

        res.setHeader("Cache-Control", "no-store");
        res.setHeader("Content-Security-Policy", HttpsFilter.CSP_API);
        res.setHeader("X-Content-Type-Options", "nosniff");
        res.setHeader("X-Frame-Options", "DENY");
        res.setHeader("Referrer-Policy", "no-referrer");

        // La funcionalidad de logs fue retirada.
        if (path.equals("/api/logs")) {
            rechazar(res, 404, "Recurso no encontrado");
            return;
        }

        if (!ConfiguracionBD.estaConfigurada()) {
            rechazar(res, 503, "La aplicacion no esta configurada. Falta el archivo .env.");
            return;
        }

        // El handshake del WebSocket oral se autentica con un ticket de un solo
        // uso validado por OralLiveHandler; el navegador no puede enviar el
        // header X-Token-Sesion en un WebSocket.
        if (path.equals("/api/sesion-oral/live")) {
            chain.doFilter(req, res);
            return;
        }

        String metodo = req.getMethod();
        String accion = leerAccion(req);

        if (esPublico(path, metodo, accion, req)) {
            chain.doFilter(req, res);
            return;
        }

        String tokenHeader = req.getHeader("X-Token-Sesion");
        String tokenCookie = SesionCookie.leer(req);
        String token = (tokenHeader != null && !tokenHeader.trim().isEmpty())
                ? tokenHeader.trim() : tokenCookie;
        boolean autenticadoPorCookie = (tokenHeader == null || tokenHeader.trim().isEmpty())
                && tokenCookie != null && !tokenCookie.isEmpty();

        Sesion sesion = (token == null || token.trim().isEmpty())
                ? null : sesionService.buscarPorToken(token.trim());
        if (sesion == null || sesion.fechaExpiracionSesion == null
                || sesion.fechaExpiracionSesion.before(new Date())) {
            SesionCookie.limpiar(req, res);
            rechazar(res, 401, "Sesion no valida o expirada");
            return;
        }
        Usuario usuario = usuarioJpaService.buscarPorId(sesion.idUsuario);
        if (usuario == null || !usuario.activoUsuario) {
            SesionCookie.limpiar(req, res);
            rechazar(res, 401, "Sesion no valida o expirada");
            return;
        }

        String rol = usuario.rolUsuario != null ? usuario.rolUsuario.name() : "";
        Set<String> roles = rolJpaService.rolesDeUsuario(usuario.getIdUsuario());
        Set<String> permisos = rolJpaService.permisosDeUsuario(usuario.getIdUsuario());
        req.setAttribute(ATTR_USUARIO_ID, usuario.getIdUsuario());
        req.setAttribute(ATTR_USUARIO_ROL, rol);
        req.setAttribute(ATTR_ROLES, roles);
        req.setAttribute(ATTR_PERMISOS, permisos);
        req.setAttribute(ATTR_SESION_ID, sesion.getIdSesion());

        // Proteccion CSRF para la autenticacion por cookie. SameSite=Strict
        // ya bloquea el envio cruzado; esta comprobacion es defensa adicional.
        if (autenticadoPorCookie && requiereCsrf(metodo) && !SesionCookie.origenValido(req)) {
            rechazar(res, 403, "Origen de la solicitud no valido");
            return;
        }

        if (!rolPermitido(path, metodo, accion, roles)) {
            rechazar(res, 403, "No autorizado para esta accion");
            return;
        }

        chain.doFilter(req, res);
    }

    private String leerAccion(HttpServletRequest req) {
        String ct = req.getContentType();
        if (ct != null && ct.toLowerCase().startsWith("multipart/form-data")) {
            return extraerDeQuery(req.getQueryString(), "accion");
        }
        return req.getParameter("accion");
    }

    private String extraerDeQuery(String query, String nombre) {
        if (query == null) return null;
        for (String par : query.split("&")) {
            int i = par.indexOf('=');
            String clave = i >= 0 ? par.substring(0, i) : par;
            if (clave.equals(nombre)) {
                try {
                    return URLDecoder.decode(i >= 0 ? par.substring(i + 1) : "", StandardCharsets.UTF_8);
                } catch (Exception e) {
                    return null;
                }
            }
        }
        return null;
    }

    private boolean esPublico(String path, String metodo, String accion, HttpServletRequest req) {
        // Recuperacion de contrasena: solo POST y sin sesion.
        if (path.equals("/api/recuperacion") && "POST".equals(metodo)) return true;
        // Webhook de Wompi: se autentica con el checksum firmado del evento.
        if (path.equals("/api/webhooks/wompi") && "POST".equals(metodo)) return true;
        if (path.equals("/api/contenido") && "GET".equals(metodo)) return true;
        if (path.equals("/api/usuarios") && "POST".equals(metodo)) {
            if ("login".equals(accion) || "logout".equals(accion)) return true;
            if ("reenviarVerificacion".equals(accion)) return true;
            if (accion == null || accion.trim().isEmpty() || "registrar".equals(accion)) return true;
        }
        if (path.equals("/api/usuarios") && "GET".equals(metodo)) {
            if ("verificarCorreo".equals(accion)) return true;
        }
        if (path.equals("/api/certificados") && "GET".equals(metodo)
                && ("verificar".equals(accion) || req.getParameter("verificar") != null)) {
            return true;
        }
        return false;
    }

    private boolean rolPermitido(String path, String metodo, String accion, Set<String> roles) {
        boolean esAdmin = roles.contains("ADMINISTRADOR");
        boolean esDocente = roles.contains("DOCENTE");
        boolean esColaborador = roles.contains("COLABORADOR_ACADEMICO");
        boolean esEditor = roles.contains("EDITOR");
        boolean esFinanzas = roles.contains("OPERADOR_FINANCIERO")
                || roles.contains("APROBADOR_FINANCIERO");
        boolean esSoporte = roles.contains("SOPORTE");

        if (path.startsWith("/api/admin")) {
            if ("planesPorRol".equals(accion)) return true;
            if (esEditor && ("cursosPendientes".equals(accion)
                    || "aprobarCurso".equals(accion) || "rechazarCurso".equals(accion))) {
                return true;
            }
            return esAdmin;
        }
        if (path.startsWith("/api/roles")) {
            return esAdmin;
        }
        if (path.startsWith("/api/finanzas")) {
            return esAdmin || esDocente || esFinanzas;
        }
        if (path.startsWith("/api/ordenes")) {
            return esAdmin || esDocente || roles.contains("ESTUDIANTE") || roles.contains("AUTODIDACTA");
        }
        if (path.startsWith("/api/docente") || path.startsWith("/api/reportes")) {
            return esAdmin || esDocente;
        }
        if (path.startsWith("/api/autodidacta")) {
            return esAdmin || roles.contains("AUTODIDACTA");
        }
        if (path.startsWith("/api/sesion-oral")) {
            return esAdmin || roles.contains("ESTUDIANTE");
        }
        if (path.startsWith("/api/cursos")) {
            // El backfill es una operacion global de mantenimiento.
            if ("backfillTamanos".equals(accion)) return esAdmin;
            if ("POST".equals(metodo) || "DELETE".equals(metodo)) {
                return esAdmin || esDocente || esColaborador;
            }
            return true;
        }
        if (path.startsWith("/api/evaluaciones")) {
            if ("DELETE".equals(metodo)) return esAdmin || esDocente || esColaborador;
            if ("POST".equals(metodo)) {
                if ("registrarResultado".equals(accion) || "calificar".equals(accion)) return true;
                return esAdmin || esDocente || esColaborador;
            }
            return true;
        }
        if (path.startsWith("/api/inscripciones")) {
            if ("DELETE".equals(metodo)) return esAdmin || esDocente;
            return true;
        }
        if (path.startsWith("/api/usuarios")) {
            if ("GET".equals(metodo)) return esAdmin || esSoporte;
            if ("DELETE".equals(metodo)) return esAdmin;
            if ("activarUsuario".equals(accion) || "desactivarUsuario".equals(accion)
                    || "aprobarDocente".equals(accion)) return esAdmin;
            return true;
        }
        if (path.startsWith("/api/suscripciones")) {
            return true;
        }
        boolean tieneRolAcademico = esAdmin || esDocente || esColaborador
                || roles.contains("ESTUDIANTE") || roles.contains("AUTODIDACTA");
        if (!tieneRolAcademico) {
            // Roles internos puros: solo acceden a sus modulos ya autorizados
            // arriba (editor -> revision de cursos; finanzas -> /api/finanzas;
            // soporte -> GET /api/usuarios).
            return false;
        }
        // Resto: cualquier usuario academico autenticado; el controlador valida propiedad.
        return true;
    }

    private boolean requiereCsrf(String metodo) {
        return "POST".equals(metodo) || "PUT".equals(metodo)
                || "DELETE".equals(metodo) || "PATCH".equals(metodo);
    }

    private void rechazar(HttpServletResponse res, int estado, String mensaje) throws IOException {
        res.setStatus(estado);
        res.setContentType("application/json;charset=UTF-8");
        res.getWriter().print("{\"error\":\"" + escapeJson(mensaje) + "\"}");
    }

    private String escapeJson(String s) {
        return proyectasaber.domain.JsonUtil.escape(s);
    }
}
