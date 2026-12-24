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
import proyectasaber.service.EstudianteService;
import proyectasaber.service.EstudianteService.DatosPerfil;
import proyectasaber.service.EstudianteService.Resultado;
import proyectasaber.util.ErrorUtil;

/**
 * Vista estudiante: perfil, retroalimentacion del curso y actualizacion de
 * perfil. Equivalente REST de EstudianteServlet (/api/estudiante).
 */
@RestController
@RequestMapping(value = "/api/estudiante", produces = "application/json;charset=UTF-8")
public class EstudianteController {

    private static final MediaType JSON_UTF8 = MediaType.valueOf("application/json;charset=UTF-8");
    private static final String ERROR_GENERICO = "No se pudo procesar la solicitud";

    private final EstudianteService estudianteService;

    public EstudianteController(EstudianteService estudianteService) {
        this.estudianteService = estudianteService;
    }

    // ---------- GET ----------

    @GetMapping
    public ResponseEntity<String> obtener(HttpServletRequest request) {
        String accion = request.getParameter("accion");
        try {
            if ("perfil".equals(accion)) {
                int id = Integer.parseInt(request.getParameter("id"));
                if (!Autorizacion.puedeVerEstudiante(id, request)) {
                    return estado(403, "{\"error\":\"No autorizado\"}");
                }
                return ok(estudianteService.perfilJson(id,
                        Autorizacion.usuarioId(request), Autorizacion.admin(request)));

            } else if ("retroalimentacion".equals(accion)) {
                int inscripcionId = Integer.parseInt(request.getParameter("inscripcionId"));
                if (!Autorizacion.puedeVerInscripcion(inscripcionId, request)) {
                    return estado(403, "{\"error\":\"No autorizado\"}");
                }
                return ok(estudianteService.retroalimentacionJson(inscripcionId));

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
                        request.getParameter("grado"),
                        request.getParameter("institucion"));
                Resultado r = estudianteService.actualizarPerfil(id, sesionId == id,
                        (Integer) request.getAttribute(AuthFilter.ATTR_SESION_ID),
                        datos, ConfiguracionBD.resolverUrlBaseSegura(request));
                return estado(r.status(), r.json());

            } else if ("generarRetroalimentacion".equals(accion)) {
                int inscripcionId = Integer.parseInt(request.getParameter("inscripcionId"));
                if (!Autorizacion.puedeVerInscripcion(inscripcionId, request)) {
                    return estado(403, "{\"error\":\"No autorizado\"}");
                }
                return ok(estudianteService.generarRetroalimentacion(inscripcionId));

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
