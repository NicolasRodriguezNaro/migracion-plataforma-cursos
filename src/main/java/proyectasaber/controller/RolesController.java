package proyectasaber.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import proyectasaber.security.Autorizacion;
import proyectasaber.service.RolesService;
import proyectasaber.service.RolesService.Resultado;

/**
 * Administracion de roles internos. Equivalente REST de RolesServlet (/api/roles).
 */
@RestController
@RequestMapping(value = "/api/roles", produces = "application/json;charset=UTF-8")
public class RolesController {

    private static final MediaType JSON_UTF8 = MediaType.valueOf("application/json;charset=UTF-8");
    private static final String ERROR_GENERICO = "No se pudo procesar la solicitud";

    private final RolesService rolesService;

    public RolesController(RolesService rolesService) {
        this.rolesService = rolesService;
    }

    @GetMapping
    public ResponseEntity<String> obtener(HttpServletRequest request) {
        if (!Autorizacion.admin(request)) {
            return estado(403, "{\"error\":\"No autorizado\"}");
        }
        String accion = request.getParameter("accion");
        try {
            if ("roles".equals(accion) || accion == null) {
                return ok(rolesService.rolesJson());
            } else if ("usuarios".equals(accion)) {
                return ok(rolesService.usuariosJson());
            } else if ("cursos".equals(accion)) {
                return ok(rolesService.cursosJson());
            } else {
                return estado(400, "{\"error\":\"Accion no valida\"}");
            }
        } catch (Exception e) {
            return estado(500, "{\"error\":\"" + ERROR_GENERICO + "\"}");
        }
    }

    @PostMapping
    public ResponseEntity<String> crear(HttpServletRequest request) {
        if (!Autorizacion.admin(request)) {
            return estado(403, "{\"error\":\"No autorizado\"}");
        }
        String accion = request.getParameter("accion");
        try {
            if ("asignar".equals(accion)) {
                int idUsuario = Integer.parseInt(request.getParameter("idUsuario"));
                Resultado r = rolesService.asignar(idUsuario,
                        request.getParameter("codigoRol"),
                        request.getParameter("idCurso"),
                        Autorizacion.usuarioId(request));
                return estado(r.status(), r.json());

            } else if ("revocar".equals(accion)) {
                int idUsuarioRol = Integer.parseInt(request.getParameter("idUsuarioRol"));
                Resultado r = rolesService.revocar(idUsuarioRol);
                return estado(r.status(), r.json());

            } else if ("crearUsuario".equals(accion)) {
                Resultado r = rolesService.crearUsuario(
                        request.getParameter("nombre"),
                        request.getParameter("email"),
                        request.getParameter("contrasena"),
                        request.getParameter("rol"),
                        request.getParameter("idCurso"));
                return estado(r.status(), r.json());

            } else {
                return estado(400, "{\"error\":\"Accion no valida\"}");
            }
        } catch (Exception e) {
            return estado(500, "{\"error\":\"" + ERROR_GENERICO + "\"}");
        }
    }

    private ResponseEntity<String> ok(String json) {
        return ResponseEntity.ok().contentType(JSON_UTF8).body(json);
    }

    private ResponseEntity<String> estado(int status, String json) {
        return ResponseEntity.status(status).contentType(JSON_UTF8).body(json);
    }
}
