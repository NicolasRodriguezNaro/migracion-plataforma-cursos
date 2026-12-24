package proyectasaber.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import proyectasaber.config.ConfiguracionBD;
import proyectasaber.security.SesionCookie;
import proyectasaber.service.RecuperacionService;
import proyectasaber.service.RecuperacionService.Resultado;
import proyectasaber.util.ErrorUtil;

/**
 * Recuperacion de contrasena. Equivalente REST de
 * RecuperacionContrasenaServlet (/api/recuperacion):
 *   POST ?accion=solicitar        envia un codigo de 6 digitos (15 minutos)
 *   POST ?accion=verificarCodigo  valida el codigo y entrega un ticket
 *   POST ?accion=restablecer      cambia la contrasena y revoca sesiones
 * GET responde 405 JSON, igual que el servlet original.
 */
@RestController
@RequestMapping(value = "/api/recuperacion", produces = "application/json;charset=UTF-8")
public class RecuperacionController {

    private static final MediaType JSON_UTF8 = MediaType.valueOf("application/json;charset=UTF-8");
    private static final String ERROR_GENERICO = "No se pudo procesar la solicitud";

    private final RecuperacionService recuperacionService;

    public RecuperacionController(RecuperacionService recuperacionService) {
        this.recuperacionService = recuperacionService;
    }

    @PostMapping
    public ResponseEntity<String> solicitar(HttpServletRequest request) {
        try {
            if (!SesionCookie.origenValido(request)) {
                return estado(403, "{\"error\":\"Origen de la solicitud no valido\"}");
            }
            // El codigo viaja por correo, pero el cambio de clave no debe viajar
            // por HTTP en claro (salvo la excepcion de desarrollo local).
            if (!SesionCookie.transporteSeguroParaSesion(request)) {
                return estado(403,
                        "{\"error\":\"Usa HTTPS para restablecer la contrasena\"}");
            }

            String accion = request.getParameter("accion");
            Resultado r;
            if ("solicitar".equals(accion)) {
                r = recuperacionService.solicitar(request.getParameter("email"), ipCliente(request));
            } else if ("verificarCodigo".equals(accion)) {
                r = recuperacionService.verificarCodigo(request.getParameter("email"),
                        request.getParameter("codigo"), ipCliente(request));
            } else if ("restablecer".equals(accion)) {
                r = recuperacionService.restablecer(request.getParameter("ticket"),
                        request.getParameter("nuevaContrasena"),
                        request.getParameter("confirmarContrasena"), ipCliente(request));
            } else {
                r = new Resultado(400, "{\"error\":\"Accion no valida\"}");
            }
            return estado(r.status(), r.json());
        } catch (Exception e) {
            ErrorUtil.registrar(e, ERROR_GENERICO);
            return ResponseEntity.status(ErrorUtil.estadoPara(e)).contentType(JSON_UTF8)
                    .header("Cache-Control", "no-store")
                    .body("{\"error\":\"" + ErrorUtil.escapar(ERROR_GENERICO) + "\"}");
        }
    }

    @GetMapping
    public ResponseEntity<String> metodoNoPermitido() {
        return estado(405, "{\"error\":\"Metodo no permitido\"}");
    }

    // ---------- Apoyo HTTP ----------

    private String ipCliente(HttpServletRequest request) {
        String peer = request.getRemoteAddr();
        if (!ConfiguracionBD.isProxyConfiable()
                || !ConfiguracionBD.esProxyDeConfianza(peer)) {
            return peer;
        }
        String xff = request.getHeader("X-Forwarded-For");
        if (xff == null || xff.trim().isEmpty()) return peer;
        String[] partes = xff.split(",");
        for (int i = partes.length - 1; i >= 0; i--) {
            String ip = partes[i].trim();
            if (ip.isEmpty()) continue;
            if (!ConfiguracionBD.esProxyDeConfianza(ip)) return ip;
        }
        return peer;
    }

    private ResponseEntity<String> estado(int status, String json) {
        return ResponseEntity.status(status).contentType(JSON_UTF8)
                .header("Cache-Control", "no-store").body(json);
    }
}
