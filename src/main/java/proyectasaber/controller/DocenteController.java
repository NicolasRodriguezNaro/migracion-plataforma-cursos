package proyectasaber.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import proyectasaber.config.ConfiguracionBD;
import proyectasaber.security.AuthFilter;
import proyectasaber.security.Autorizacion;
import proyectasaber.service.DocenteService;
import proyectasaber.service.DocenteService.DatosPerfil;
import proyectasaber.service.DocenteService.Resultado;
import proyectasaber.util.ErrorUtil;

/**
 * Panel docente: perfil, reportes, revision de evaluaciones orales y
 * estadisticas. Equivalente REST de DocenteServlet (/api/docente).
 */
@RestController
@RequestMapping(value = "/api/docente", produces = "application/json;charset=UTF-8")
public class DocenteController {

    private static final MediaType JSON_UTF8 = MediaType.valueOf("application/json;charset=UTF-8");
    private static final String ERROR_GENERICO = "No se pudo procesar la solicitud";

    private final DocenteService docenteService;

    public DocenteController(DocenteService docenteService) {
        this.docenteService = docenteService;
    }

    // ---------- GET ----------

    @GetMapping
    public ResponseEntity<String> obtener(HttpServletRequest request) {
        String accion = request.getParameter("accion");
        try {
            if ("perfil".equals(accion)) {
                int id = Integer.parseInt(request.getParameter("id"));
                return ok(docenteService.perfilJson(id, Autorizacion.usuarioId(request), Autorizacion.admin(request)));

            } else if ("reportes".equals(accion)) {
                int docenteId = Integer.parseInt(request.getParameter("docenteId"));
                Integer sesionId = Autorizacion.usuarioId(request);
                if (!Autorizacion.admin(request) && !(sesionId != null && sesionId == docenteId)) {
                    return estado(403, "{\"error\":\"No autorizado\"}");
                }
                return ok(docenteService.reportesJson(docenteId));

            } else if ("resumenReporte".equals(accion)) {
                int id = Integer.parseInt(request.getParameter("id"));
                Integer dueno = docenteService.docenteDeReporte(id);
                Integer sesionId = Autorizacion.usuarioId(request);
                if (dueno == null || (!Autorizacion.admin(request)
                        && !(sesionId != null && sesionId.equals(dueno)))) {
                    return estado(403, "{\"error\":\"No autorizado\"}");
                }
                return ok(docenteService.resumenReporteJson(id));

            } else if ("oralesPendientes".equals(accion)) {
                Integer sesionId = (Integer) request.getAttribute(AuthFilter.ATTR_USUARIO_ID);
                String rol = (String) request.getAttribute(AuthFilter.ATTR_USUARIO_ROL);
                if (sesionId == null || (!"DOCENTE".equals(rol) && !"ADMINISTRADOR".equals(rol))) {
                    return estado(403, "{\"error\":\"No autorizado\"}");
                }
                int docenteId = "ADMINISTRADOR".equals(rol) ? 0 : sesionId;
                return ok(docenteService.oralesPendientesJson(docenteId));

            } else if ("estadisticas".equals(accion)) {
                int docenteId = Integer.parseInt(request.getParameter("docenteId"));
                Integer sesionId = Autorizacion.usuarioId(request);
                if (!Autorizacion.admin(request) && !(sesionId != null && sesionId == docenteId)) {
                    return estado(403, "{\"error\":\"No autorizado\"}");
                }
                return ok(docenteService.estadisticasJson(docenteId));

            } else {
                return ok("");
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

            if ("actualizarPerfil".equals(accion)) {
                int id = Integer.parseInt(request.getParameter("id"));
                Integer sesionId = (Integer) request.getAttribute(AuthFilter.ATTR_USUARIO_ID);
                String rolSesion = (String) request.getAttribute(AuthFilter.ATTR_USUARIO_ROL);
                if (sesionId == null || (sesionId != id && !"ADMINISTRADOR".equals(rolSesion))) {
                    return estado(403, "{\"error\":\"No autorizado para modificar este perfil\"}");
                }
                DatosPerfil datos = new DatosPerfil(
                        request.getParameter("nombre"),
                        request.getParameter("email"),
                        request.getParameter("contrasena"),
                        request.getParameter("materia"),
                        request.getParameter("institucion"),
                        request.getParameter("biografia"));
                Resultado r = docenteService.actualizarPerfil(id, sesionId == id,
                        (Integer) request.getAttribute(AuthFilter.ATTR_SESION_ID),
                        datos, ConfiguracionBD.resolverUrlBaseSegura(request));
                return estado(r.status(), r.json());

            } else if ("revisarOral".equals(accion)) {
                Integer sesionId = (Integer) request.getAttribute(AuthFilter.ATTR_USUARIO_ID);
                String rol = (String) request.getAttribute(AuthFilter.ATTR_USUARIO_ROL);
                if (sesionId == null || (!"DOCENTE".equals(rol) && !"ADMINISTRADOR".equals(rol))) {
                    return estado(403, "{\"error\":\"No autorizado\"}");
                }
                int resultadoId = Integer.parseInt(request.getParameter("resultadoId"));
                float nota = Float.parseFloat(request.getParameter("nota"));
                if (nota < 0 || nota > 100) {
                    return ok("{\"error\":\"La nota debe estar entre 0 y 100\"}");
                }
                if (!"ADMINISTRADOR".equals(rol)
                        && !docenteService.perteneceADocente(resultadoId, sesionId)) {
                    return estado(403, "{\"error\":\"No autorizado\"}");
                }
                boolean exito = docenteService.resolverRevisionOral(resultadoId, nota);
                return ok(exito
                        ? "{\"mensaje\":\"Revision confirmada\"}"
                        : "{\"error\":\"No se pudo confirmar la revision\"}");

            } else {
                return ok("");
            }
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
