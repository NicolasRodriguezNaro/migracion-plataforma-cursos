package proyectasaber.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartHttpServletRequest;
import proyectasaber.domain.Curso;
import proyectasaber.domain.CursoVersion;
import proyectasaber.domain.enums.EstadoCursoVersion;
import proyectasaber.security.AuthFilter;
import proyectasaber.security.Autorizacion;
import proyectasaber.service.CursoService;
import proyectasaber.service.CursoService.Resultado;
import proyectasaber.util.ErrorUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * Cursos, versiones, modulos, temas y recursos. Equivalente REST de CursoServlet:
 * mismas rutas /api/cursos, mismos parametros (accion) y respuestas JSON.
 */
@RestController
@RequestMapping(value = "/api/cursos", produces = "application/json;charset=UTF-8")
public class CursoController {

    private static final MediaType JSON_UTF8 = MediaType.valueOf("application/json;charset=UTF-8");
    private static final String ERROR_GENERICO = "No se pudo procesar la solicitud";

    private final CursoService cursoService;

    public CursoController(CursoService cursoService) {
        this.cursoService = cursoService;
    }

    // ---------- GET ----------

    @GetMapping
    public ResponseEntity<String> obtener(HttpServletRequest request) {
        String accion = request.getParameter("accion");
        String idParam = request.getParameter("id");
        String docenteId = request.getParameter("docenteId");

        try {
            if ("usoAlmacenamiento".equals(accion)) {
                Integer uid = (Integer) request.getAttribute(AuthFilter.ATTR_USUARIO_ID);
                if (uid == null) return sinPermiso();
                boolean esAdminUso = Autorizacion.admin(request);
                int idDocenteUso;
                String pDoc = request.getParameter("docenteId");
                if (pDoc != null && !pDoc.trim().isEmpty() && esAdminUso) {
                    idDocenteUso = Integer.parseInt(pDoc.trim());
                } else if (esAdminUso && (pDoc == null || pDoc.trim().isEmpty())) {
                    return ok("{\"error\":\"Indica docenteId\"}");
                } else {
                    // Docente: solo su propio uso.
                    if (!Autorizacion.docente(request)) return sinPermiso();
                    idDocenteUso = uid;
                }
                return ok(cursoService.usoAlmacenamientoJson(idDocenteUso));

            } else if ("backfillTamanos".equals(accion)) {
                Integer uid = (Integer) request.getAttribute(AuthFilter.ATTR_USUARIO_ID);
                // El mantenimiento es global; solo el administrador puede ejecutarlo.
                if (uid == null || !Autorizacion.admin(request)) return sinPermiso();
                int actualizados = cursoService.backfillTamanos();
                return ok("{\"mensaje\":\"Backfill completado\",\"actualizados\":" + actualizados + "}");

            } else if ("asignados".equals(accion)) {
                Integer uidAsig = Autorizacion.usuarioId(request);
                if (uidAsig == null) return sinPermiso();
                return ok(cursoService.cursosAsignadosJson(uidAsig));

            } else if ("versionEditable".equals(accion)) {
                int cursoId = Integer.parseInt(request.getParameter("cursoId"));
                if (!Autorizacion.puedeGestionarCurso(cursoId, request)) return sinPermiso();
                CursoVersion cv = cursoService.resolverVersionEditable(cursoId);
                return ok(cv != null ? cursoService.toJsonVersion(cv) : "{\"error\":\"Sin versiones\"}");

            } else if ("versiones".equals(accion)) {
                int cursoId = Integer.parseInt(request.getParameter("cursoId"));
                if (!Autorizacion.puedeGestionarCurso(cursoId, request)) return sinPermiso();
                return ok(cursoService.versionesJson(cursoId));

            } else if ("buscarVersion".equals(accion)) {
                int versionId = Integer.parseInt(request.getParameter("id"));
                if (!Autorizacion.puedeVerVersion(versionId, request)) return sinPermiso();
                CursoVersion cv = cursoService.buscarVersion(versionId);
                return ok(cv != null ? cursoService.toJsonVersion(cv) : "{\"error\":\"Version no encontrada\"}");

            } else if ("modulos".equals(accion)) {
                String versionIdParam = request.getParameter("versionId");
                if (versionIdParam == null || versionIdParam.trim().isEmpty()) {
                    int cursoId = Integer.parseInt(request.getParameter("cursoId"));
                    CursoVersion cv = cursoService.resolverVersionEditable(cursoId);
                    if (cv == null) return ok("[]");
                    versionIdParam = String.valueOf(cv.getIdCursoVersion());
                }
                int idVersion = Integer.parseInt(versionIdParam);
                if (!Autorizacion.puedeVerContenidoVersion(idVersion, request)) return sinPermiso();
                return ok(cursoService.modulosJson(idVersion));

            } else if ("temas".equals(accion)) {
                int moduloId = Integer.parseInt(request.getParameter("moduloId"));
                if (!Autorizacion.puedeVerModulo(moduloId, request)) return sinPermiso();
                return ok(cursoService.temasJson(moduloId));

            } else if ("recursos".equals(accion)) {
                int temaId = Integer.parseInt(request.getParameter("temaId"));
                if (!Autorizacion.puedeVerTema(temaId, request)) return sinPermiso();
                Integer uidRec = (Integer) request.getAttribute(AuthFilter.ATTR_USUARIO_ID);
                int usuarioRec = uidRec != null ? uidRec : 0;
                return ok(cursoService.recursosJson(temaId, usuarioRec));

            } else if (idParam != null) {
                int cursoId = Integer.parseInt(idParam);
                if (!Autorizacion.puedeVerCurso(cursoId, request)) return sinPermiso();
                Curso c = cursoService.buscarCurso(cursoId);
                if (c == null) return ok("{\"error\":\"Curso no encontrado\"}");
                String vParam = request.getParameter("versionId");
                CursoVersion cv;
                if (vParam != null && !vParam.isEmpty()) {
                    int versionId = Integer.parseInt(vParam);
                    if (!Autorizacion.versionPerteneceACurso(versionId, cursoId)
                            || !Autorizacion.puedeVerVersion(versionId, request)) {
                        return sinPermiso();
                    }
                    cv = cursoService.buscarVersion(versionId);
                } else {
                    cv = cursoService.obtenerVersionAprobadaCurso(cursoId);
                    if (cv == null) {
                        if (!Autorizacion.duenoCurso(cursoId, request)) return sinPermiso();
                        cv = cursoService.versionesDeCurso(cursoId).stream().findFirst().orElse(null);
                    }
                }
                return ok(cursoService.toJsonCurso(c, cv));

            } else if (docenteId != null) {
                int idDocente = Integer.parseInt(docenteId);
                Integer uidActual = Autorizacion.usuarioId(request);
                boolean propio = idDocente == (uidActual != null ? uidActual : -1);
                boolean verTodo = propio || Autorizacion.admin(request);
                List<Curso> lista = cursoService.listarCursosPorDocente(idDocente);
                StringBuilder sb = new StringBuilder("[");
                boolean primero = true;
                for (Curso c : lista) {
                    if (!verTodo && !Autorizacion.puedeVerCurso(c.getIdCurso(), request)) continue;
                    CursoVersion cv = cursoService.versionesDeCurso(c.getIdCurso()).stream()
                        .filter(v -> v.estadoCursoVersion == EstadoCursoVersion.APROBADO)
                        .findFirst()
                        .orElse(verTodo ? cursoService.versionesDeCurso(c.getIdCurso()).stream().findFirst().orElse(null) : null);
                    if (cv == null) continue;
                    if (!primero) sb.append(",");
                    sb.append(cursoService.toJsonCurso(c, cv));
                    primero = false;
                }
                sb.append("]");
                return ok(sb.toString());
            } else {
                List<Curso> lista = cursoService.listarCursos();
                StringBuilder sb = new StringBuilder("[");
                boolean primero = true;
                for (Curso c : lista) {
                    CursoVersion cv = cursoService.obtenerVersionAprobadaCurso(c.getIdCurso());
                    if (cv == null) continue;
                    if (!c.activoCurso) continue;
                    if (!primero) sb.append(",");
                    sb.append(cursoService.toJsonCurso(c, cv));
                    primero = false;
                }
                sb.append("]");
                return ok(sb.toString());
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

            if ("crearModulo".equals(accion)) {
                String versionParam = request.getParameter("versionId");
                if (versionParam == null || versionParam.trim().isEmpty()) {
                    versionParam = request.getParameter("cursoId");
                }
                int versionId = Integer.parseInt(versionParam);
                if (!Autorizacion.duenoVersion(versionId, request) || !Autorizacion.esVersionBorrador(versionId)) {
                    return sinPermiso();
                }
                Resultado r = cursoService.crearModulo(versionId,
                        request.getParameter("titulo"), Integer.parseInt(request.getParameter("orden")));
                return estado(r.status(), r.json());

            } else if ("actualizarModulo".equals(accion)) {
                int idModulo = Integer.parseInt(request.getParameter("id"));
                Integer versionId = cursoService.versionDeModulo(idModulo);
                if (versionId == null || !Autorizacion.duenoVersion(versionId, request)
                        || !Autorizacion.esVersionBorrador(versionId)) {
                    return sinPermiso();
                }
                Resultado r = cursoService.actualizarModulo(idModulo,
                        request.getParameter("titulo"), Integer.parseInt(request.getParameter("orden")));
                return estado(r.status(), r.json());

            } else if ("crearTema".equals(accion)) {
                int idModulo = Integer.parseInt(request.getParameter("moduloId"));
                Integer versionId = cursoService.versionDeModulo(idModulo);
                if (versionId == null || !Autorizacion.duenoVersion(versionId, request)
                        || !Autorizacion.esVersionBorrador(versionId)) {
                    return sinPermiso();
                }
                Resultado r = cursoService.crearTema(idModulo,
                        request.getParameter("titulo"), request.getParameter("contenido"),
                        Integer.parseInt(request.getParameter("orden")));
                return estado(r.status(), r.json());

            } else if ("actualizarTema".equals(accion)) {
                int idTema = Integer.parseInt(request.getParameter("id"));
                Integer versionId = cursoService.versionDeTema(idTema);
                if (versionId == null || !Autorizacion.duenoVersion(versionId, request)
                        || !Autorizacion.esVersionBorrador(versionId)) {
                    return sinPermiso();
                }
                Resultado r = cursoService.actualizarTema(idTema,
                        request.getParameter("titulo"), request.getParameter("contenido"),
                        Integer.parseInt(request.getParameter("orden")));
                return estado(r.status(), r.json());

            } else if ("subirRecurso".equals(accion)) {
                int temaId = Integer.parseInt(request.getParameter("temaId"));
                Integer versionTema = cursoService.versionDeTema(temaId);
                if (versionTema == null || !Autorizacion.duenoVersion(versionTema, request)
                        || !Autorizacion.esVersionBorrador(versionTema)) {
                    return sinPermiso();
                }
                int duracion = cursoService.parseIntSafe(request.getParameter("duracion"));
                MultipartFile archivo = extraerArchivo(request, "archivo");
                Integer uidSub = (Integer) request.getAttribute(AuthFilter.ATTR_USUARIO_ID);
                int usuarioSub = uidSub != null ? uidSub : 0;
                Resultado r = cursoService.subirRecurso(temaId,
                        request.getParameter("tipo"), request.getParameter("formato"),
                        duracion, request.getParameter("url"), archivo, usuarioSub);
                return estado(r.status(), r.json());

            } else if ("guardarTemaCompleto".equals(accion)) {
                int idTema = Integer.parseInt(request.getParameter("id"));
                Integer versionTema = cursoService.versionDeTema(idTema);
                if (versionTema == null || !Autorizacion.duenoVersion(versionTema, request)
                        || !Autorizacion.esVersionBorrador(versionTema)) {
                    return sinPermiso();
                }
                int numArchivos = cursoService.parseIntSafe(request.getParameter("numArchivos"));
                List<MultipartFile> archivos = new ArrayList<>();
                if (request instanceof MultipartHttpServletRequest multi) {
                    for (int i = 0; i < numArchivos; i++) {
                        archivos.add(multi.getFile("archivo_" + i));
                    }
                }
                Resultado r = cursoService.guardarTemaCompleto(
                        idTema, request.getParameter("titulo"), request.getParameter("contenido"),
                        cursoService.parseIntSafe(request.getParameter("orden")),
                        numArchivos, request.getParameter("eliminarIds"), archivos);
                return estado(r.status(), r.json());

            } else if ("crearNuevaVersion".equals(accion)) {
                int cursoId = Integer.parseInt(request.getParameter("cursoId"));
                if (!Autorizacion.puedeGestionarCurso(cursoId, request)) return sinPermiso();
                Resultado r = cursoService.crearNuevaVersion(cursoId);
                return estado(r.status(), r.json());

            } else if ("enviarRevision".equals(accion)) {
                int cursoVersionId = Integer.parseInt(request.getParameter("cursoVersionId"));
                if (!Autorizacion.duenoVersion(cursoVersionId, request)
                        || !Autorizacion.esVersionBorrador(cursoVersionId)) {
                    return sinPermiso();
                }
                Resultado r = cursoService.enviarRevision(cursoVersionId);
                return estado(r.status(), r.json());

            } else if ("desactivarCurso".equals(accion)) {
                int id = Integer.parseInt(request.getParameter("id"));
                if (!Autorizacion.duenoCurso(id, request)) return sinPermiso();
                Resultado r = cursoService.desactivarCurso(id);
                return estado(r.status(), r.json());

            } else if ("activarCurso".equals(accion)) {
                int id = Integer.parseInt(request.getParameter("id"));
                if (!Autorizacion.duenoCurso(id, request)) return sinPermiso();
                Resultado r = cursoService.activarCurso(id);
                return estado(r.status(), r.json());

            } else if ("actualizarCurso".equals(accion)) {
                // Edicion de los datos del curso (titulo, descripcion y nivel de la version editable).
                int id = Integer.parseInt(request.getParameter("id"));
                if (!Autorizacion.duenoCurso(id, request)) return sinPermiso();
                Resultado r = cursoService.actualizarCurso(id,
                        request.getParameter("titulo"), request.getParameter("descripcion"),
                        request.getParameter("nivelDificultad"), request.getParameter("precio"));
                return estado(r.status(), r.json());

            } else {
                // Creacion de curso (docente para si mismo o admin indicando idDocente).
                Integer sesionId = Autorizacion.usuarioId(request);
                if (!Autorizacion.admin(request) && !Autorizacion.docente(request)) {
                    return sinPermiso();
                }
                int idDocente;
                if (Autorizacion.admin(request)) {
                    String docenteParam = request.getParameter("idDocente");
                    if (docenteParam == null || docenteParam.trim().isEmpty()) {
                        return ok("{\"error\":\"El administrador debe indicar el docente\"}");
                    }
                    idDocente = Integer.parseInt(docenteParam);
                    if (!cursoService.existeUsuarioDocente(idDocente)) {
                        return ok("{\"error\":\"El usuario indicado no es docente\"}");
                    }
                } else {
                    if (sesionId == null) return sinPermiso();
                    idDocente = sesionId;
                }
                Resultado r = cursoService.crearCurso(idDocente,
                        request.getParameter("titulo"), request.getParameter("descripcion"),
                        request.getParameter("nivelDificultad"), request.getParameter("precio"));
                return estado(r.status(), r.json());
            }
        } catch (Exception e) {
            return error(e);
        }
    }

    // ---------- DELETE ----------

    @DeleteMapping
    public ResponseEntity<String> eliminar(HttpServletRequest request) {
        try {
            String tipo = request.getParameter("tipo");
            int id = Integer.parseInt(request.getParameter("id"));

            if ("modulo".equals(tipo)) {
                Integer versionId = cursoService.versionDeModulo(id);
                if (versionId == null || !Autorizacion.duenoVersion(versionId, request)
                        || !Autorizacion.esVersionBorrador(versionId)) {
                    return sinPermiso();
                }
                boolean exito = cursoService.eliminarModulo(id);
                return ok(exito ? "{\"mensaje\":\"Eliminado\"}" : "{\"error\":\"No se pudo eliminar\"}");

            } else if ("tema".equals(tipo)) {
                Integer versionId = cursoService.versionDeTema(id);
                if (versionId == null || !Autorizacion.duenoVersion(versionId, request)
                        || !Autorizacion.esVersionBorrador(versionId)) {
                    return sinPermiso();
                }
                boolean exito = cursoService.eliminarTema(id);
                return ok(exito ? "{\"mensaje\":\"Eliminado\"}" : "{\"error\":\"No se pudo eliminar\"}");

            } else if ("recurso".equals(tipo)) {
                Integer versionId = cursoService.versionDeRecurso(id);
                if (versionId == null || !Autorizacion.duenoVersion(versionId, request)
                        || !Autorizacion.esVersionBorrador(versionId)) {
                    return sinPermiso();
                }
                Resultado r = cursoService.eliminarRecurso(id);
                return estado(r.status(), r.json());

            } else {
                if (!Autorizacion.duenoCurso(id, request)) return sinPermiso();
                Resultado r = cursoService.eliminarCurso(id);
                return estado(r.status(), r.json());
            }
        } catch (Exception e) {
            return error(e);
        }
    }

    // ---------- Apoyo HTTP ----------

    private MultipartFile extraerArchivo(HttpServletRequest request, String nombre) {
        if (request instanceof MultipartHttpServletRequest multi) {
            return multi.getFile(nombre);
        }
        return null;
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
