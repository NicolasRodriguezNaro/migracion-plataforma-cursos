package proyectasaber.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import proyectasaber.domain.SesionEvaluacionOral;
import proyectasaber.domain.enums.EstadoSesionOral;
import proyectasaber.security.AuthFilter;
import proyectasaber.service.SesionOralService;
import proyectasaber.service.SesionOralService.Resultado;
import proyectasaber.util.ErrorUtil;

/**
 * Evaluacion oral con IA. Equivalente REST de SesionOralServlet (/api/sesion-oral):
 * consulta de sesion, inicio con ticket para el WebSocket, respuestas de texto
 * (respaldo), finalizacion y marcado de error.
 */
@RestController
@RequestMapping(value = "/api/sesion-oral", produces = "application/json;charset=UTF-8")
public class SesionOralController {

    private static final MediaType JSON_UTF8 = MediaType.valueOf("application/json;charset=UTF-8");
    private static final String ERROR_GENERICO = "No se pudo procesar la solicitud";

    private final SesionOralService sesionOralService;

    public SesionOralController(SesionOralService sesionOralService) {
        this.sesionOralService = sesionOralService;
    }

    // ---------- GET ----------

    @GetMapping
    public ResponseEntity<String> obtener(HttpServletRequest request) {
        String accion = request.getParameter("accion");
        try {
            if ("sesion".equals(accion)) {
                int id = Integer.parseInt(request.getParameter("id"));
                SesionEvaluacionOral s = sesionOralService.buscarSesion(id);
                if (s == null) {
                    return ok("{\"error\":\"Sesion no encontrada\"}");
                }
                if (!esSesionPropia(s, request)) {
                    return estado(403, "{\"error\":\"No autorizado\"}");
                }
                return ok(sesionOralService.sesionJson(s));

            } else if ("porInscripcion".equals(accion)) {
                int evaluacionOralId = Integer.parseInt(request.getParameter("evaluacionOralId"));
                int inscripcionId = Integer.parseInt(request.getParameter("inscripcionId"));
                if (!esInscripcionPropiaOral(inscripcionId, request)) {
                    return estado(403, "{\"error\":\"No autorizado\"}");
                }
                Integer versionEval = sesionOralService.versionDeEvaluacion(evaluacionOralId);
                Integer versionIns = sesionOralService.versionDeInscripcion(inscripcionId);
                if (versionEval == null || versionIns == null || !versionEval.equals(versionIns)) {
                    return estado(403, "{\"error\":\"La evaluacion no pertenece a tu curso\"}");
                }
                return ok(sesionOralService.porInscripcionJson(evaluacionOralId, inscripcionId));
            }
            return ok("");
        } catch (Exception e) {
            return error(e);
        }
    }

    // ---------- POST ----------

    @PostMapping
    public ResponseEntity<String> crear(HttpServletRequest request) {
        try {
            String accion = request.getParameter("accion");

            if ("iniciar".equals(accion)) {
                int evaluacionOralId = Integer.parseInt(request.getParameter("evaluacionOralId"));
                int inscripcionId = Integer.parseInt(request.getParameter("inscripcionId"));
                if (!esInscripcionPropiaOral(inscripcionId, request)) {
                    return estado(403, "{\"error\":\"No autorizado\"}");
                }
                Integer versionEval = sesionOralService.versionDeEvaluacion(evaluacionOralId);
                Integer versionIns = sesionOralService.versionDeInscripcion(inscripcionId);
                if (versionEval == null || versionIns == null || !versionEval.equals(versionIns)) {
                    return estado(403, "{\"error\":\"La evaluacion no pertenece a tu curso\"}");
                }
                Integer usuarioId = (Integer) request.getAttribute(AuthFilter.ATTR_USUARIO_ID);
                String rol = (String) request.getAttribute(AuthFilter.ATTR_USUARIO_ROL);
                Resultado r = sesionOralService.iniciar(evaluacionOralId, inscripcionId,
                        usuarioId, rol, request.getContextPath());
                return estado(r.status(), r.json());

            } else if ("responder".equals(accion)) {
                int sesionId = Integer.parseInt(request.getParameter("sesionId"));
                String texto = request.getParameter("texto");
                if (texto == null || texto.trim().isEmpty()) {
                    return ok("{\"error\":\"Debes escribir una respuesta\"}");
                }
                SesionEvaluacionOral s = sesionOralService.buscarSesion(sesionId);
                if (s == null) {
                    return ok("{\"error\":\"Sesion no encontrada\"}");
                }
                if (!esSesionPropia(s, request)) {
                    return estado(403, "{\"error\":\"No autorizado\"}");
                }
                if (s.estadoSesionEvaluacionOral == EstadoSesionOral.FINALIZADA
                        || s.estadoSesionEvaluacionOral == EstadoSesionOral.ERROR) {
                    return ok("{\"error\":\"La sesion ya no esta activa\"}");
                }
                Resultado r = sesionOralService.responder(s, texto);
                return estado(r.status(), r.json());

            } else if ("finalizar".equals(accion)) {
                int sesionId = Integer.parseInt(request.getParameter("sesionId"));
                SesionEvaluacionOral s = sesionOralService.buscarSesion(sesionId);
                if (s == null) {
                    return ok("{\"error\":\"Sesion no encontrada\"}");
                }
                if (!esSesionPropia(s, request)) {
                    return estado(403, "{\"error\":\"No autorizado\"}");
                }
                Resultado r = sesionOralService.finalizar(s);
                return estado(r.status(), r.json());

            } else if ("marcarError".equals(accion)) {
                int sesionId = Integer.parseInt(request.getParameter("sesionId"));
                String motivo = request.getParameter("motivo");
                SesionEvaluacionOral sErr = sesionOralService.buscarSesion(sesionId);
                if (sErr == null || !esSesionPropia(sErr, request)) {
                    return estado(403, "{\"error\":\"No autorizado\"}");
                }
                Resultado r = sesionOralService.marcarError(sesionId, motivo);
                return estado(r.status(), r.json());
            }
            return ok("");
        } catch (Exception e) {
            return error(e);
        }
    }

    // ---------- Permisos ----------

    private boolean esInscripcionPropiaOral(int inscripcionId, HttpServletRequest request) {
        Integer sesionUsuario = (Integer) request.getAttribute(AuthFilter.ATTR_USUARIO_ID);
        String rol = (String) request.getAttribute(AuthFilter.ATTR_USUARIO_ROL);
        if (sesionUsuario == null) return false;
        if ("ADMINISTRADOR".equals(rol)) return true;
        return sesionOralService.esInscripcionDeAprendiz(inscripcionId, sesionUsuario);
    }

    private boolean esSesionPropia(SesionEvaluacionOral s, HttpServletRequest request) {
        if (s == null) return false;
        if (!esInscripcionPropiaOral(s.idInscripcion, request)) return false;
        Integer versionEval = sesionOralService.versionDeEvaluacion(s.idEvaluacionOral);
        Integer versionIns = sesionOralService.versionDeInscripcion(s.idInscripcion);
        return versionEval != null && versionIns != null && versionEval.equals(versionIns);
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
