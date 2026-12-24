package proyectasaber.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import proyectasaber.domain.ConfiguracionEvaluacionIA;
import proyectasaber.domain.Evaluacion;
import proyectasaber.domain.Inscripcion;
import proyectasaber.domain.ResultadoEvaluacion;
import proyectasaber.security.AuthFilter;
import proyectasaber.security.Autorizacion;
import proyectasaber.service.EvaluacionService;
import proyectasaber.service.EvaluacionService.Resultado;
import proyectasaber.util.ErrorUtil;

import java.util.List;

/**
 * Evaluaciones escritas y orales, preguntas, resultados y configuracion IA.
 * Equivalente REST de EvaluacionServlet: mismas rutas /api/evaluaciones,
 * parametros y respuestas JSON.
 */
@RestController
@RequestMapping(value = "/api/evaluaciones", produces = "application/json;charset=UTF-8")
public class EvaluacionController {

    private static final MediaType JSON_UTF8 = MediaType.valueOf("application/json;charset=UTF-8");
    private static final String ERROR_GENERICO = "No se pudo procesar la solicitud";

    private final EvaluacionService evaluacionService;

    public EvaluacionController(EvaluacionService evaluacionService) {
        this.evaluacionService = evaluacionService;
    }

    // ---------- GET ----------

    @GetMapping
    public ResponseEntity<String> obtener(HttpServletRequest request) {
        String accion = request.getParameter("accion");
        String idParam = request.getParameter("id");
        String temaId = request.getParameter("temaId");
        String estudianteId = request.getParameter("estudianteId");
        String docenteId = request.getParameter("docenteId");
        String preguntasDe = request.getParameter("preguntasDe");
        String cursoVersionId = request.getParameter("cursoVersionId");

        try {
            if ("configuracionIA".equals(accion)) {
                int evalOralId = Integer.parseInt(request.getParameter("evaluacionOralId"));
                if (!Autorizacion.duenoEvaluacion(evalOralId, request)) return sinPermiso();
                return ok(evaluacionService.configuracionIAJson(evalOralId));

            } else if ("generarPromptIA".equals(accion)) {
                int id = Integer.parseInt(request.getParameter("id"));
                int evalId = evaluacionService.evaluacionOralDeConfigIA(id);
                if (evalId <= 0 || !Autorizacion.duenoEvaluacion(evalId, request)) return sinPermiso();
                return ok(evaluacionService.generarPromptIAJson(id));

            } else if ("porCurso".equals(accion) && cursoVersionId != null) {
                int versionId = Integer.parseInt(cursoVersionId);
                if (!Autorizacion.puedeVerContenidoVersion(versionId, request)) return sinPermiso();
                return ok(evaluacionService.evaluacionesPorVersionJson(versionId));

            } else if ("resultadosPorEstudiante".equals(accion) && estudianteId != null) {
                int idEst = Integer.parseInt(estudianteId);
                if (!Autorizacion.puedeVerEstudiante(idEst, request)) return sinPermiso();
                return ok(resultadosJson(idEst, request));

            } else if ("porDocente".equals(accion) && docenteId != null) {
                Integer sesionId = (Integer) request.getAttribute(AuthFilter.ATTR_USUARIO_ID);
                String rolSesion = (String) request.getAttribute(AuthFilter.ATTR_USUARIO_ROL);
                if (sesionId == null
                        || (sesionId.intValue() != Integer.parseInt(docenteId) && !"ADMINISTRADOR".equals(rolSesion))) {
                    return estado(403, "{\"error\":\"No autorizado\"}");
                }
                return ok(evaluacionService.evaluacionesPorDocenteJson(Integer.parseInt(docenteId)));

            } else if ("resultado".equals(accion) && idParam != null) {
                // Solo el dueno del resultado o el docente dueno del curso.
                int idResultado = Integer.parseInt(idParam);
                ResultadoEvaluacion res = evaluacionService.buscarResultado(idResultado);
                Inscripcion insRes = res != null ? evaluacionService.buscarInscripcion(res.idInscripcion) : null;
                Integer sesionId = Autorizacion.usuarioId(request);
                boolean propio = insRes != null && sesionId != null && insRes.idAprendiz == sesionId;
                boolean duenoCurso = res != null && Autorizacion.duenoEvaluacion(res.idEvaluacion, request);
                if (!propio && !duenoCurso) return sinPermiso();
                return ok(evaluacionService.resultadoDetalleJson(idResultado));

            } else if (preguntasDe != null) {
                int evaluacionId = Integer.parseInt(preguntasDe);
                if (!Autorizacion.puedeVerEvaluacion(evaluacionId, request)) return sinPermiso();
                boolean incluirRespuesta = "true".equalsIgnoreCase(request.getParameter("incluirRespuesta"));
                if (incluirRespuesta) {
                    // La clave de respuestas solo es visible para el docente dueno,
                    // el admin, o el estudiante que ya presento la evaluacion.
                    boolean docenteDueno = Autorizacion.duenoEvaluacion(evaluacionId, request);
                    if (!docenteDueno) {
                        Integer sesionId = Autorizacion.usuarioId(request);
                        boolean yaPresento = sesionId != null
                                && evaluacionService.existeResultadoDeEstudiante(evaluacionId, sesionId);
                        if (!yaPresento) return sinPermiso();
                    }
                }
                return ok(evaluacionService.preguntasJson(evaluacionId, incluirRespuesta));

            } else if (idParam != null) {
                int evaluacionId = Integer.parseInt(idParam);
                if (!Autorizacion.puedeVerEvaluacion(evaluacionId, request)) return sinPermiso();
                Evaluacion e = evaluacionService.buscarEvaluacion(evaluacionId);
                return ok(e != null ? evaluacionService.toJson(e) : "{\"error\":\"Evaluacion no encontrada\"}");

            } else if (temaId != null) {
                int idTema = Integer.parseInt(temaId);
                if (!Autorizacion.puedeVerTema(idTema, request)) return sinPermiso();
                return ok(evaluacionService.evaluacionesPorTemaJson(idTema));

            } else if (estudianteId != null) {
                int idEst = Integer.parseInt(estudianteId);
                if (!Autorizacion.puedeVerEstudiante(idEst, request)) return sinPermiso();
                return ok(resultadosJson(idEst, request));

            } else {
                return ok("[]");
            }
        } catch (Exception e) {
            return error(e);
        }
    }

    /** Resultados de un aprendiz visibles para quien consulta (propio, admin o docente dueno). */
    private String resultadosJson(int idAprendiz, HttpServletRequest request) {
        List<ResultadoEvaluacion> lista = evaluacionService.resultadosDeAprendiz(idAprendiz);
        Integer sesionId = Autorizacion.usuarioId(request);
        boolean self = sesionId != null && sesionId == idAprendiz;
        boolean admin = Autorizacion.admin(request);
        StringBuilder sb = new StringBuilder("[");
        boolean primero = true;
        for (ResultadoEvaluacion r : lista) {
            if (!self && !admin && !Autorizacion.duenoEvaluacion(r.idEvaluacion, request)) continue;
            if (!primero) sb.append(",");
            sb.append(evaluacionService.resultadoResumenJson(r));
            primero = false;
        }
        return sb.append("]").toString();
    }

    // ---------- POST ----------

    @PostMapping
    public ResponseEntity<String> crear(HttpServletRequest request) {
        try {
            String accion = request.getParameter("accion");

            if ("crearPregunta".equals(accion)) {
                int evaluacionId = Integer.parseInt(request.getParameter("evaluacionId"));
                if (!Autorizacion.duenoEvaluacion(evaluacionId, request)
                        || !Autorizacion.esVersionBorrador(evaluacionService.versionDeEvaluacion(evaluacionId))) {
                    return sinPermiso();
                }
                Resultado r = evaluacionService.crearPregunta(evaluacionId,
                        request.getParameter("enunciado"),
                        request.getParameter("respuestaCorrecta"),
                        request.getParameter("opciones"));
                return estado(r.status(), r.json());

            } else if ("actualizarPregunta".equals(accion)) {
                int idPregunta = Integer.parseInt(request.getParameter("id"));
                Integer versionId = evaluacionService.versionDePregunta(idPregunta);
                if (versionId == null || !Autorizacion.duenoVersion(versionId, request)
                        || !Autorizacion.esVersionBorrador(versionId)) {
                    return sinPermiso();
                }
                Resultado r = evaluacionService.actualizarPregunta(idPregunta,
                        request.getParameter("enunciado"),
                        request.getParameter("respuestaCorrecta"),
                        request.getParameter("opciones"));
                return estado(r.status(), r.json());

            } else if ("eliminarPregunta".equals(accion)) {
                int idPregunta = Integer.parseInt(request.getParameter("id"));
                Integer versionId = evaluacionService.versionDePregunta(idPregunta);
                if (versionId == null || !Autorizacion.duenoVersion(versionId, request)
                        || !Autorizacion.esVersionBorrador(versionId)) {
                    return sinPermiso();
                }
                Resultado r = evaluacionService.eliminarPregunta(idPregunta);
                return estado(r.status(), r.json());

            } else if ("registrarResultado".equals(accion)) {
                int evaluacionId = Integer.parseInt(request.getParameter("evaluacionId"));
                int inscripcionId = Integer.parseInt(request.getParameter("inscripcionId"));

                // La inscripcion debe pertenecer al estudiante de la sesion.
                Inscripcion ins = evaluacionService.buscarInscripcion(inscripcionId);
                Integer sesionId = Autorizacion.usuarioId(request);
                if (ins == null || sesionId == null
                        || (ins.idAprendiz != sesionId && !Autorizacion.admin(request))) {
                    return sinPermiso();
                }
                Integer versionEval = evaluacionService.versionDeEvaluacion(evaluacionId);
                if (versionEval == null || ins.idCursoVersion != versionEval) {
                    return ok("{\"error\":\"La evaluacion no pertenece a tu curso\"}");
                }
                Resultado r = evaluacionService.registrarResultado(evaluacionId, inscripcionId,
                        pid -> request.getParameter("resp_" + pid));
                return estado(r.status(), r.json());

            } else if ("calificar".equals(accion)) {
                int evaluacionId = Integer.parseInt(request.getParameter("evaluacionId"));
                if (!Autorizacion.duenoEvaluacion(evaluacionId, request)) return sinPermiso();
                return ok(evaluacionService.calificar(evaluacionId,
                        pid -> request.getParameter("resp_" + pid)));

            } else if ("guardarConfiguracionIA".equals(accion)) {
                int evalOralId = Integer.parseInt(request.getParameter("evaluacionOralId"));
                if (!Autorizacion.duenoEvaluacion(evalOralId, request)) return sinPermiso();
                Resultado r = evaluacionService.guardarConfiguracionIA(evalOralId,
                        request.getParameter("promptComportamiento"),
                        request.getParameter("instruccionesVoz"),
                        request.getParameter("criterioCalificacion"),
                        request.getParameter("porcentajeMinimoAprobacion"),
                        request.getParameter("duracionMaximaSegundos"));
                return estado(r.status(), r.json());

            } else if ("eliminarConfiguracionIA".equals(accion)) {
                int id = Integer.parseInt(request.getParameter("id"));
                ConfiguracionEvaluacionIA cfg = evaluacionService.buscarConfigIA(id);
                if (cfg == null || !Autorizacion.duenoEvaluacion(cfg.idEvaluacionOral, request)) {
                    return sinPermiso();
                }
                Resultado r = evaluacionService.eliminarConfigIA(id);
                return estado(r.status(), r.json());

            } else if ("actualizarEvaluacion".equals(accion)) {
                int id = Integer.parseInt(request.getParameter("id"));
                if (!Autorizacion.duenoEvaluacion(id, request)
                        || !Autorizacion.esVersionBorrador(evaluacionService.versionDeEvaluacion(id))) {
                    return sinPermiso();
                }
                Resultado r = evaluacionService.actualizarEvaluacion(id, request.getParameter("instrucciones"));
                return estado(r.status(), r.json());

            } else if ("eliminarEvaluacion".equals(accion)) {
                int id = Integer.parseInt(request.getParameter("id"));
                if (!Autorizacion.duenoEvaluacion(id, request)
                        || !Autorizacion.esVersionBorrador(evaluacionService.versionDeEvaluacion(id))) {
                    return sinPermiso();
                }
                Resultado r = evaluacionService.eliminarEvaluacion(id);
                return estado(r.status(), r.json());

            } else {
                // Creacion de evaluacion: tipo ORAL o (por defecto) ESCRITA.
                String tipo = request.getParameter("tipo");
                int idTema = Integer.parseInt(request.getParameter("temaId"));
                Integer versionId = evaluacionService.versionDeTema(idTema);
                if (versionId == null || !Autorizacion.duenoTema(idTema, request)
                        || !Autorizacion.esVersionBorrador(versionId)) {
                    return sinPermiso();
                }
                Resultado r = evaluacionService.crearEvaluacion(tipo, idTema,
                        request.getParameter("instrucciones"), request.getParameter("tiempoLimite"));
                return estado(r.status(), r.json());
            }
        } catch (Exception e) {
            return error(e);
        }
    }

    // ---------- Apoyo HTTP ----------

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
