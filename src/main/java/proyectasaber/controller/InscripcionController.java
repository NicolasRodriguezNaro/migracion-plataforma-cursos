package proyectasaber.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import proyectasaber.security.Autorizacion;
import proyectasaber.service.InscripcionService;
import proyectasaber.service.InscripcionService.Resultado;
import proyectasaber.util.ErrorUtil;

/**
 * Inscripciones de estudiantes a versiones de curso. Equivalente REST de
 * InscripcionServlet: mismas rutas /api/inscripciones, parametros y JSON.
 */
@RestController
@RequestMapping(value = "/api/inscripciones", produces = "application/json;charset=UTF-8")
public class InscripcionController {

    private static final MediaType JSON_UTF8 = MediaType.valueOf("application/json;charset=UTF-8");
    private static final String ERROR_GENERICO = "No se pudo procesar la solicitud";

    private final InscripcionService inscripcionService;

    public InscripcionController(InscripcionService inscripcionService) {
        this.inscripcionService = inscripcionService;
    }

    // ---------- GET ----------

    @GetMapping
    public ResponseEntity<String> obtener(HttpServletRequest request) {
        String accion = request.getParameter("accion");
        String estudianteId = request.getParameter("estudianteId");
        String idCursoVersionParam = request.getParameter("idCursoVersion");
        String idInscripcionParam = request.getParameter("idInscripcion");

        try {
            if ("stats".equals(accion) && estudianteId != null) {
                int id = Integer.parseInt(estudianteId);
                if (!esPropioOAdmin(id, request)) return sinPermiso();
                return ok(inscripcionService.statsJson(id));

            } else if ("temasCompletados".equals(accion) && idInscripcionParam != null) {
                int idIns = Integer.parseInt(idInscripcionParam);
                if (!esInscripcionPropia(idIns, request)) return sinPermiso();
                return ok(inscripcionService.temasCompletadosJson(idIns));

            } else if (idCursoVersionParam != null && estudianteId != null) {
                if (!esPropioOAdmin(Integer.parseInt(estudianteId), request)) return sinPermiso();
                return ok(inscripcionService.existeInscripcionJson(
                        Integer.parseInt(estudianteId), Integer.parseInt(idCursoVersionParam)));

            } else if (idCursoVersionParam != null) {
                // Listado de inscritos: solo el docente dueno del curso o el admin.
                int versionId = Integer.parseInt(idCursoVersionParam);
                if (!Autorizacion.duenoVersion(versionId, request)) return sinPermiso();
                return ok(inscripcionService.inscritosPorVersionJson(versionId));

            } else if (estudianteId != null) {
                int idEst = Integer.parseInt(estudianteId);
                if (!esPropioOAdmin(idEst, request)) return sinPermiso();
                return ok(inscripcionService.inscripcionesPorAprendizJson(idEst));

            } else {
                return ok("{\"error\":\"Parametro estudianteId o idCursoVersion requerido\"}");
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

            if ("inscribir".equals(accion)) {
                int estudianteId = Integer.parseInt(request.getParameter("estudianteId"));
                int cursoVersionId = Integer.parseInt(request.getParameter("idCursoVersion"));
                // Solo el propio estudiante (o un administrador) puede inscribirlo.
                if (!esPropioOAdmin(estudianteId, request)) {
                    return estado(403, "{\"error\":\"No autorizado para inscribir a este estudiante\"}");
                }
                Resultado r = inscripcionService.inscribir(estudianteId, cursoVersionId);
                return estado(r.status(), r.json());

            } else if ("actualizarProgreso".equals(accion)) {
                int id = Integer.parseInt(request.getParameter("id"));
                if (!esInscripcionPropia(id, request)) return sinPermiso();
                Resultado r = inscripcionService.actualizarProgreso(id);
                return estado(r.status(), r.json());

            } else if ("completarTema".equals(accion)) {
                int idIns = Integer.parseInt(request.getParameter("idInscripcion"));
                int idTema = Integer.parseInt(request.getParameter("idTema"));
                if (!esInscripcionPropia(idIns, request)) return sinPermiso();
                Resultado r = inscripcionService.completarTema(idIns, idTema);
                return estado(r.status(), r.json());

            } else if ("finalizar".equals(accion)) {
                int idIns = Integer.parseInt(request.getParameter("idInscripcion"));
                if (!esInscripcionPropia(idIns, request)) return sinPermiso();
                Resultado r = inscripcionService.finalizar(idIns);
                return estado(r.status(), r.json());
            }
            return ok("");
        } catch (Exception e) {
            return error(e);
        }
    }

    // ---------- DELETE ----------

    @DeleteMapping
    public ResponseEntity<String> eliminar(HttpServletRequest request) {
        try {
            int id = Integer.parseInt(request.getParameter("id"));
            if (!Autorizacion.duenoInscripcion(id, request)) return sinPermiso();
            Resultado r = inscripcionService.eliminar(id);
            return estado(r.status(), r.json());
        } catch (Exception e) {
            return error(e);
        }
    }

    // ---------- Apoyo HTTP ----------

    private boolean esPropioOAdmin(int estudianteId, HttpServletRequest request) {
        Integer sesionId = Autorizacion.usuarioId(request);
        return sesionId != null && (sesionId == estudianteId || Autorizacion.admin(request));
    }

    private boolean esInscripcionPropia(int idInscripcion, HttpServletRequest request) {
        return Autorizacion.puedeEditarInscripcion(idInscripcion, request);
    }

    private ResponseEntity<String> sinPermiso() {
        return estado(403, "{\"error\":\"No autorizado\"}");
    }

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
