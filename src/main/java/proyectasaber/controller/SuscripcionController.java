package proyectasaber.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import proyectasaber.domain.Suscripcion;
import proyectasaber.security.AuthFilter;
import proyectasaber.security.Autorizacion;
import proyectasaber.service.SuscripcionService;
import proyectasaber.service.SuscripcionService.Resultado;
import proyectasaber.util.ErrorUtil;

/**
 * Suscripciones de usuarios. Equivalente REST de SuscripcionServlet
 * (/api/suscripciones): consulta propia, pagos, alta pendiente de pago,
 * plan gratuito, cancelacion y renovacion (admin).
 */
@RestController
@RequestMapping(value = "/api/suscripciones", produces = "application/json;charset=UTF-8")
public class SuscripcionController {

    private static final MediaType JSON_UTF8 = MediaType.valueOf("application/json;charset=UTF-8");
    private static final String ERROR_GENERICO = "No se pudo procesar la solicitud";

    private final SuscripcionService suscripcionService;

    public SuscripcionController(SuscripcionService suscripcionService) {
        this.suscripcionService = suscripcionService;
    }

    private Integer idSesion(HttpServletRequest request) {
        return (Integer) request.getAttribute(AuthFilter.ATTR_USUARIO_ID);
    }

    private boolean esSuscripcionPropia(int idSuscripcion, HttpServletRequest request) {
        Integer sesionId = idSesion(request);
        if (sesionId == null) return false;
        Suscripcion s = suscripcionService.buscarPorId(idSuscripcion);
        return s != null && (s.idUsuarioConSuscripcion == sesionId || Autorizacion.admin(request));
    }

    // ---------- GET ----------

    @GetMapping
    public ResponseEntity<String> obtener(HttpServletRequest request) {
        String idParam = request.getParameter("id");
        String usuarioId = request.getParameter("usuarioId");
        String suscripcionId = request.getParameter("suscripcionId");

        try {
            if (idParam != null) {
                int id = Integer.parseInt(idParam);
                if (!esSuscripcionPropia(id, request)) {
                    return estado(403, "{\"error\":\"No autorizado\"}");
                }
                Suscripcion s = suscripcionService.buscarPorId(id);
                return ok(s != null ? suscripcionService.toJson(s) : "{\"error\":\"Suscripcion no encontrada\"}");

            } else if (suscripcionId != null) {
                int id = Integer.parseInt(suscripcionId);
                if (!esSuscripcionPropia(id, request)) {
                    return estado(403, "{\"error\":\"No autorizado\"}");
                }
                return ok(suscripcionService.pagosJson(id));

            } else if (usuarioId != null) {
                // Solo las suscripciones propias (o de cualquier usuario si es administrador).
                int uidParam = Integer.parseInt(usuarioId);
                Integer sesion = idSesion(request);
                if (sesion == null || (sesion.intValue() != uidParam && !Autorizacion.admin(request))) {
                    return estado(403, "{\"error\":\"No autorizado\"}");
                }
                return ok(suscripcionService.suscripcionesUsuarioJson(uidParam));

            } else {
                return ok("{\"error\":\"Parametro requerido\"}");
            }
        } catch (Exception e) {
            return error(e);
        }
    }

    // ---------- POST ----------

    @PostMapping
    public ResponseEntity<String> crear(HttpServletRequest request) {
        try {
            String accion = request.getParameter("accion");

            if ("suscribir".equals(accion) || "pagar".equals(accion)) {
                Integer sesionId = idSesion(request);
                int planId = Integer.parseInt(request.getParameter("planId"));
                Resultado r = suscripcionService.suscribirOPagar(sesionId, planId);
                return estado(r.status(), r.json());

            } else if ("crearFree".equals(accion)) {
                Integer sesionId = idSesion(request);
                int planId = Integer.parseInt(request.getParameter("planId"));
                Resultado r = suscripcionService.crearFree(sesionId, planId);
                return estado(r.status(), r.json());

            } else if ("cancelar".equals(accion)) {
                int id = Integer.parseInt(request.getParameter("id"));
                if (!esSuscripcionPropia(id, request)) {
                    return estado(403, "{\"error\":\"No autorizado\"}");
                }
                Resultado r = suscripcionService.cancelar(id);
                return estado(r.status(), r.json());

            } else if ("renovar".equals(accion)) {
                if (!Autorizacion.admin(request)) {
                    return estado(403, "{\"error\":\"Solo el administrador puede renovar suscripciones\"}");
                }
                int id = Integer.parseInt(request.getParameter("id"));
                Resultado r = suscripcionService.renovar(id);
                return estado(r.status(), r.json());
            }
            return ok("");
        } catch (Exception e) {
            return error(e);
        }
    }

    // ---------- Apoyo HTTP ----------

    private ResponseEntity<String> ok(String json) {
        return ResponseEntity.ok().contentType(JSON_UTF8).body(json);
    }

    private ResponseEntity<String> estado(int status, String json) {
        return ResponseEntity.status(status).contentType(JSON_UTF8).body(json);
    }

    private ResponseEntity<String> error(Exception e) {
        ErrorUtil.registrar(e, ERROR_GENERICO);
        return ResponseEntity.status(ErrorUtil.estadoPara(e)).contentType(JSON_UTF8)
                .body("{\"error\":\"" + ErrorUtil.escapar(ERROR_GENERICO) + "\"}");
    }
}
