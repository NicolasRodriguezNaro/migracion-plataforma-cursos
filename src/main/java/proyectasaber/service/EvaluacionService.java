package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.domain.ConfiguracionEvaluacionIA;
import proyectasaber.domain.Curso;
import proyectasaber.domain.CursoVersion;
import proyectasaber.domain.Evaluacion;
import proyectasaber.domain.EvaluacionEscrita;
import proyectasaber.domain.EvaluacionOral;
import proyectasaber.domain.Inscripcion;
import proyectasaber.domain.MensajeConversacion;
import proyectasaber.domain.Modulo;
import proyectasaber.domain.Pregunta;
import proyectasaber.domain.ResultadoEvaluacion;
import proyectasaber.domain.SesionEvaluacionOral;
import proyectasaber.domain.Tema;
import proyectasaber.domain.enums.EstadoCursoVersion;
import proyectasaber.domain.enums.EstadoResultado;
import proyectasaber.repository.jpa.EvaluacionRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

/**
 * Logica de negocio de evaluaciones (portada de EvaluacionServlet):
 * evaluaciones escritas/orales, preguntas, calificacion, resultados,
 * configuracion IA y consultas por docente/estudiante.
 */
@Service
public class EvaluacionService {

    private final EvaluacionRepository evaluacionRepository;
    private final PreguntaService preguntaService;
    private final ResultadoEvaluacionJpaService resultadoJpaService;
    private final InscripcionJpaService inscripcionJpaService;
    private final ConfiguracionEvaluacionIAService configuracionIAService;
    private final CursoJpaService cursoJpaService;
    private final CursoVersionService cursoVersionService;
    private final ModuloService moduloService;
    private final TemaService temaService;
    private final SesionEvaluacionOralJpaService sesionJpaService;
    private final MensajeConversacionJpaService mensajeJpaService;
    private final AutorizacionJpaService autorizacionJpaService;

    public EvaluacionService(ConfiguracionEvaluacionIAService configuracionIAService,
                             PreguntaService preguntaService,
                             EvaluacionRepository evaluacionRepository,
                             ModuloService moduloService,
                             TemaService temaService,
                             CursoJpaService cursoJpaService,
                             CursoVersionService cursoVersionService,
                             InscripcionJpaService inscripcionJpaService,
                             ResultadoEvaluacionJpaService resultadoJpaService,
                             SesionEvaluacionOralJpaService sesionJpaService,
                             MensajeConversacionJpaService mensajeJpaService,
                             AutorizacionJpaService autorizacionJpaService) {
        this.configuracionIAService = configuracionIAService;
        this.preguntaService = preguntaService;
        this.evaluacionRepository = evaluacionRepository;
        this.moduloService = moduloService;
        this.temaService = temaService;
        this.cursoJpaService = cursoJpaService;
        this.cursoVersionService = cursoVersionService;
        this.inscripcionJpaService = inscripcionJpaService;
        this.resultadoJpaService = resultadoJpaService;
        this.sesionJpaService = sesionJpaService;
        this.mensajeJpaService = mensajeJpaService;
        this.autorizacionJpaService = autorizacionJpaService;
    }

    /** Resultado de una operacion: estado HTTP + cuerpo JSON. */
    public record Resultado(int status, String json) {
    }

    // ---------- Consultas para el controlador ----------

    public Evaluacion buscarEvaluacion(int id) {
        return evaluacionRepository.findById(id).orElse(null);
    }

    public ResultadoEvaluacion buscarResultado(int id) {
        return resultadoJpaService.buscarPorId(id);
    }

    public Inscripcion buscarInscripcion(int id) {
        return inscripcionJpaService.buscarPorId(id);
    }

    public ConfiguracionEvaluacionIA buscarConfigIA(int id) {
        return configuracionIAService.buscarPorId(id);
    }

    public int evaluacionOralDeConfigIA(int idConfiguracion) {
        ConfiguracionEvaluacionIA existente = configuracionIAService.buscarPorId(idConfiguracion);
        return existente != null ? existente.idEvaluacionOral : 0;
    }

    public Integer versionDeEvaluacion(int evaluacionId) {
        return autorizacionJpaService.versionDeEvaluacion(evaluacionId);
    }

    public Integer versionDePregunta(int preguntaId) {
        return autorizacionJpaService.versionDePregunta(preguntaId);
    }

    public Integer versionDeTema(int temaId) {
        return autorizacionJpaService.versionDeTema(temaId);
    }

    public boolean existeResultadoDeEstudiante(int evaluacionId, int estudianteId) {
        return resultadoJpaService.existeResultadoParaEstudiante(evaluacionId, estudianteId);
    }

    public List<ResultadoEvaluacion> resultadosDeAprendiz(int idAprendiz) {
        return resultadoJpaService.buscarPorAprendiz(idAprendiz);
    }

    // ---------- Lecturas (GET) ----------

    public String configuracionIAJson(int evaluacionOralId) {
        ConfiguracionEvaluacionIA c = configuracionIAService.buscarPorEvaluacionOral(evaluacionOralId);
        return c != null ? toJsonConfigIA(c) : "{\"vacia\":true}";
    }

    public String generarPromptIAJson(int idConfiguracion) {
        return "{\"prompt\":\"" + escapeJson(configuracionIAService.generarPromptConfiguracionEvaluacionIA(idConfiguracion)) + "\"}";
    }

    public String evaluacionesPorVersionJson(int versionId) {
        return listaToJson(evaluacionesPorVersion(versionId));
    }

    public String evaluacionesPorTemaJson(int temaId) {
        return listaToJson(evaluacionRepository.buscarPorTema(temaId));
    }

    public String preguntasJson(int evaluacionId, boolean incluirRespuesta) {
        List<Pregunta> lista = preguntaService.buscarPorEvaluacion(evaluacionId);
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < lista.size(); i++) {
            Pregunta p = lista.get(i);
            sb.append("{\"id\":").append(p.getIdPregunta())
              .append(",\"enunciado\":\"").append(escapeJson(p.enunciadoPregunta)).append("\"")
              .append(",\"opciones\":").append(opcionesAJson(p));
            if (incluirRespuesta) {
                sb.append(",\"respuestaCorrecta\":\"").append(escapeJson(p.respuestaCorrectaPregunta)).append("\"");
            }
            sb.append("}");
            if (i < lista.size() - 1) sb.append(",");
        }
        return sb.append("]").toString();
    }

    public String toJson(Evaluacion e) {
        return "{\"id\":" + e.getIdEvaluacion() +
            ",\"tipo\":\"" + e.tipo +
            "\",\"instrucciones\":\"" + escapeJson(e.instruccionesEvaluacion) +
            "\",\"idTema\":" + e.idTema + "}";
    }

    public String listaToJson(List<Evaluacion> lista) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < lista.size(); i++) {
            sb.append(toJson(lista.get(i)));
            if (i < lista.size() - 1) sb.append(",");
        }
        return sb.append("]").toString();
    }

    public String resultadoResumenJson(ResultadoEvaluacion r) {
        Evaluacion e = evaluacionRepository.findById(r.idEvaluacion).orElse(null);
        String tipo = e != null && e.tipo != null ? e.tipo : "";
        String instrucciones = e != null ? e.instruccionesEvaluacion : "";
        int idTema = e != null ? e.idTema : 0;
        String[] ctx = contextoDeTema(idTema);
        return "{\"id\":" + r.getIdResultadoEvaluacion()
            + ",\"idResultado\":" + r.getIdResultadoEvaluacion()
            + ",\"nota\":" + r.notaResultadoEvaluacion
            + ",\"estado\":\"" + (r.estadoResultadoEvaluacion != null ? r.estadoResultadoEvaluacion.name() : "") + "\""
            + ",\"fecha\":\"" + (r.fechaRealizacionResultadoEvaluacion != null ? r.fechaRealizacionResultadoEvaluacion.toString() : "") + "\""
            + ",\"idEvaluacion\":" + r.idEvaluacion
            + ",\"idInscripcion\":" + r.idInscripcion
            + ",\"idTema\":" + idTema
            + ",\"tipo\":\"" + escapeJson(tipo) + "\""
            + ",\"instrucciones\":\"" + escapeJson(instrucciones) + "\""
            + ",\"tituloCurso\":\"" + escapeJson(ctx[0]) + "\""
            + ",\"idCurso\":" + ctx[1]
            + ",\"idCursoVersion\":" + ctx[2]
            + ",\"tituloTema\":\"" + escapeJson(ctx[3]) + "\"}";
    }

    public String resultadoDetalleJson(int idResultado) {
        ResultadoEvaluacion r = resultadoJpaService.buscarPorId(idResultado);
        if (r == null) return "{\"error\":\"Resultado no encontrado\"}";
        Evaluacion e = evaluacionRepository.findById(r.idEvaluacion).orElse(null);
        StringBuilder sb = new StringBuilder(resultadoResumenJson(r));
        sb.setLength(sb.length() - 1);
        sb.append(",\"respuestaTexto\":\"").append(escapeJson(r.respuestaTextoResultadoEvaluacion)).append("\"");
        sb.append(",\"preguntas\":[");
        if (e != null) {
            List<Pregunta> preguntas = preguntaService.buscarPorEvaluacion(r.idEvaluacion);
            for (int i = 0; i < preguntas.size(); i++) {
                Pregunta p = preguntas.get(i);
                sb.append("{\"id\":").append(p.getIdPregunta())
                  .append(",\"enunciado\":\"").append(escapeJson(p.enunciadoPregunta)).append("\"")
                  .append(",\"opciones\":").append(opcionesAJson(p))
                  .append(",\"respuestaCorrecta\":\"").append(escapeJson(p.respuestaCorrectaPregunta)).append("\"}");
                if (i < preguntas.size() - 1) sb.append(",");
            }
        }
        sb.append("],\"sesion\":").append(sesionDeResultado(r)).append("}");
        return sb.toString();
    }

    private String sesionDeResultado(ResultadoEvaluacion r) {
        SesionEvaluacionOral encontrada = null;
        for (SesionEvaluacionOral s : sesionJpaService.buscarPorInscripcion(r.idInscripcion)) {
            if (s.idEvaluacionOral == r.idEvaluacion) encontrada = s;
        }
        if (encontrada == null) return "null";
        List<MensajeConversacion> mensajes = mensajeJpaService.buscarPorSesionEvaluacionOral(encontrada.getIdSesionEvaluacionOral());
        StringBuilder sb = new StringBuilder();
        sb.append("{\"id\":").append(encontrada.getIdSesionEvaluacionOral())
          .append(",\"estado\":\"").append(encontrada.estadoSesionEvaluacionOral != null ? encontrada.estadoSesionEvaluacionOral.name() : "").append("\"")
          .append(",\"notaIA\":").append(encontrada.notaIASesionEvaluacionOral)
          .append(",\"justificacion\":\"").append(escapeJson(encontrada.justificacionNotaSesionEvaluacionOral)).append("\"")
          .append(",\"mensajes\":[");
        for (int i = 0; i < mensajes.size(); i++) {
            MensajeConversacion m = mensajes.get(i);
            sb.append("{\"orden\":").append(m.ordenMensajeConversacion)
              .append(",\"rol\":\"").append(m.rolMensajeConversacion != null ? m.rolMensajeConversacion.name() : "").append("\"")
              .append(",\"texto\":\"").append(escapeJson(m.textoMensajeConversacion)).append("\"}");
            if (i < mensajes.size() - 1) sb.append(",");
        }
        sb.append("]}");
        return sb.toString();
    }

    public String evaluacionesPorDocenteJson(int idDocente) {
        List<Curso> cursos = cursoJpaService.listarPorDocente(idDocente);
        StringBuilder sb = new StringBuilder("[");
        boolean primero = true;
        for (Curso c : cursos) {
            CursoVersion version = versionParaEvaluaciones(c.getIdCurso());
            if (version == null) continue;
            for (Modulo m : moduloService.buscarPorCursoVersion(version.getIdCursoVersion())) {
                for (Tema t : temaService.buscarPorModulo(m.getIdModulo())) {
                    for (Evaluacion e : evaluacionRepository.buscarPorTema(t.getIdTema())) {
                        if (!primero) sb.append(",");
                        primero = false;
                        sb.append("{\"id\":").append(e.getIdEvaluacion())
                          .append(",\"tipo\":\"").append(escapeJson(e.tipo)).append("\"")
                          .append(",\"instrucciones\":\"").append(escapeJson(e.instruccionesEvaluacion)).append("\"")
                          .append(",\"idTema\":").append(t.getIdTema())
                          .append(",\"tituloTema\":\"").append(escapeJson(t.tituloTema)).append("\"")
                          .append(",\"idModulo\":").append(m.getIdModulo())
                          .append(",\"tituloModulo\":\"").append(escapeJson(m.tituloModulo)).append("\"")
                          .append(",\"idCurso\":").append(c.getIdCurso())
                          .append(",\"idCursoVersion\":").append(version.getIdCursoVersion())
                          .append(",\"tituloCurso\":\"").append(escapeJson(version.tituloCursoVersion)).append("\"}");
                    }
                }
            }
        }
        sb.append("]");
        return sb.toString();
    }

    private CursoVersion versionParaEvaluaciones(int idCurso) {
        List<CursoVersion> versiones = cursoVersionService.buscarPorCurso(idCurso);
        CursoVersion ultima = null;
        CursoVersion mejorEditable = null;
        CursoVersion mejorAprobada = null;
        for (CursoVersion cv : versiones) {
            if (ultima == null || cv.getIdCursoVersion() > ultima.getIdCursoVersion()) ultima = cv;
            boolean tieneEvaluaciones = !evaluacionesPorVersion(cv.getIdCursoVersion()).isEmpty();
            if (!tieneEvaluaciones) continue;
            if (cv.estadoCursoVersion == EstadoCursoVersion.APROBADO) {
                if (mejorAprobada == null || cv.getIdCursoVersion() > mejorAprobada.getIdCursoVersion()) mejorAprobada = cv;
            } else {
                if (mejorEditable == null || cv.getIdCursoVersion() > mejorEditable.getIdCursoVersion()) mejorEditable = cv;
            }
        }
        if (mejorEditable != null) return mejorEditable;
        if (mejorAprobada != null) return mejorAprobada;
        return ultima;
    }

    private String[] contextoDeTema(int idTema) {
        if (idTema <= 0) return new String[]{"", "0", "0", ""};
        Tema t = temaService.buscarPorId(idTema);
        if (t == null) return new String[]{"", "0", "0", ""};
        Modulo m = moduloService.buscarPorId(t.idModulo);
        if (m == null) return new String[]{"", "0", "0", t.tituloTema};
        CursoVersion cv = cursoVersionService.buscarPorId(m.idCursoVersion);
        if (cv == null) return new String[]{"", "0", "0", t.tituloTema};
        return new String[]{cv.tituloCursoVersion, String.valueOf(cv.idCurso), String.valueOf(cv.getIdCursoVersion()), t.tituloTema};
    }

    // ---------- Preguntas ----------

    public Resultado crearPregunta(int evaluacionId, String enunciado, String respuestaCorrecta, String opciones) {
        Pregunta p = new Pregunta();
        p.enunciadoPregunta = enunciado;
        p.respuestaCorrectaPregunta = respuestaCorrecta;
        parseOpciones(p, opciones);
        p.idEvaluacion = evaluacionId;
        boolean ok = preguntaService.crearPregunta(p);
        return new Resultado(200, ok
                ? "{\"mensaje\":\"Pregunta creada\",\"id\":" + p.getIdPregunta() + "}"
                : "{\"error\":\"No se pudo crear\"}");
    }

    public Resultado actualizarPregunta(int idPregunta, String enunciado, String respuestaCorrecta, String opciones) {
        Pregunta p = new Pregunta();
        p.setIdPregunta(idPregunta);
        p.enunciadoPregunta = enunciado;
        p.respuestaCorrectaPregunta = respuestaCorrecta;
        parseOpciones(p, opciones);
        boolean ok = preguntaService.actualizarPregunta(p);
        return new Resultado(200, ok
                ? "{\"mensaje\":\"Pregunta actualizada\"}"
                : "{\"error\":\"No se pudo actualizar\"}");
    }

    public Resultado eliminarPregunta(int idPregunta) {
        boolean ok = preguntaService.eliminarPregunta(idPregunta);
        return new Resultado(200, ok
                ? "{\"mensaje\":\"Pregunta eliminada\"}"
                : "{\"error\":\"No se pudo eliminar\"}");
    }

    private void parseOpciones(Pregunta p, String opciones) {
        if (opciones != null && !opciones.trim().isEmpty()) {
            String limpio = opciones.trim().replaceAll("^\\[|\\]$", "");
            if (!limpio.trim().isEmpty()) {
                for (String o : limpio.split(",")) {
                    p.opcionesPregunta.add(o.trim().replaceAll("^\"|\"$", ""));
                }
            }
        }
    }

    private String opcionesAJson(Pregunta p) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < p.opcionesPregunta.size(); i++) {
            sb.append("\"").append(escapeJson(p.opcionesPregunta.get(i))).append("\"");
            if (i < p.opcionesPregunta.size() - 1) sb.append(",");
        }
        return sb.append("]").toString();
    }

    // ---------- Resultados y calificacion ----------

    /**
     * Registra el resultado de una evaluacion presentada por el estudiante.
     * La nota y el estado siempre se calculan en el servidor.
     */
    public Resultado registrarResultado(int evaluacionId, int inscripcionId,
            IntFunction<String> respuestaDePregunta) {
        Evaluacion ev = evaluacionRepository.findById(evaluacionId).orElse(null);
        if (ev == null) {
            return new Resultado(200, "{\"error\":\"Evaluacion no encontrada\"}");
        }
        List<Pregunta> preguntas = preguntaService.buscarPorEvaluacion(evaluacionId);
        int correctas = 0;
        int total = preguntas.size();
        StringBuilder detalle = new StringBuilder("[");
        for (int i = 0; i < total; i++) {
            Pregunta p = preguntas.get(i);
            String respuestaEstudiante = respuestaDePregunta.apply(p.getIdPregunta());
            if (respuestaEstudiante == null) respuestaEstudiante = "";
            String userAns = respuestaEstudiante.trim();
            String correctAns = p.respuestaCorrectaPregunta != null ? p.respuestaCorrectaPregunta.trim() : "";
            boolean acierto = !correctAns.isEmpty() && userAns.toLowerCase().equals(correctAns.toLowerCase());
            if (acierto) correctas++;
            detalle.append("{\"preguntaId\":").append(p.getIdPregunta())
                   .append(",\"enunciado\":\"").append(escapeJson(p.enunciadoPregunta)).append("\"")
                   .append(",\"respuesta\":\"").append(escapeJson(userAns)).append("\"")
                   .append(",\"acierto\":").append(acierto).append("}");
            if (i < total - 1) detalle.append(",");
        }
        detalle.append("]");
        int nota = total > 0 ? Math.round((correctas * 100f) / total) : 0;

        // El estado sale del umbral del curso, no del cliente.
        float umbral = 60f;
        Inscripcion ins = inscripcionJpaService.buscarPorId(inscripcionId);
        CursoVersion cv = ins != null ? cursoVersionService.buscarPorId(ins.idCursoVersion) : null;
        if (cv != null && cv.umbralAprobacionCursoVersion > 0) umbral = cv.umbralAprobacionCursoVersion;
        boolean aprobado = nota >= umbral;

        ResultadoEvaluacion r = new ResultadoEvaluacion();
        r.idEvaluacion = evaluacionId;
        r.idInscripcion = inscripcionId;
        r.notaResultadoEvaluacion = nota;
        r.respuestaTextoResultadoEvaluacion = detalle.toString();
        r.estadoResultadoEvaluacion = aprobado ? EstadoResultado.APROBADO : EstadoResultado.REPROBADO;
        boolean ok = resultadoJpaService.crearResultadoEvaluacion(r);

        // Si el tema quedo aprobado, se marca completado y se recalcula el progreso.
        if (ok && aprobado && ev.idTema > 0) {
            inscripcionJpaService.marcarTemaCompletado(inscripcionId, ev.idTema);
            inscripcionJpaService.recalcularProgresoInscripcion(inscripcionId);
        }

        return new Resultado(200, ok
                ? ("{\"mensaje\":\"Resultado registrado\",\"id\":" + r.getIdResultadoEvaluacion()
                   + ",\"nota\":" + nota + ",\"estado\":\"" + r.estadoResultadoEvaluacion.name() + "\""
                   + ",\"correctas\":" + correctas + ",\"total\":" + total
                   + ",\"detalle\":" + detalle + "}")
                : "{\"error\":\"No se pudo registrar\"}");
    }

    /** Califica las respuestas de una evaluacion escrita sin registrar nota. */
    public String calificar(int evaluacionId, IntFunction<String> respuestaDePregunta) {
        List<Pregunta> preguntas = preguntaService.buscarPorEvaluacion(evaluacionId);
        int correctas = 0;
        int total = preguntas.size();
        StringBuilder detalle = new StringBuilder("[");
        for (int i = 0; i < total; i++) {
            Pregunta p = preguntas.get(i);
            String respuestaEstudiante = respuestaDePregunta.apply(p.getIdPregunta());
            if (respuestaEstudiante == null) respuestaEstudiante = "";
            String userAns = respuestaEstudiante.trim();
            String correctAns = p.respuestaCorrectaPregunta != null ? p.respuestaCorrectaPregunta.trim() : "";
            boolean acierto = !correctAns.isEmpty() && userAns.toLowerCase().equals(correctAns.toLowerCase());
            if (acierto) correctas++;
            // No se devuelve la respuesta correcta: evita filtrar la clave de respuestas.
            detalle.append("{\"preguntaId\":").append(p.getIdPregunta())
                   .append(",\"enunciado\":\"").append(escapeJson(p.enunciadoPregunta)).append("\"")
                   .append(",\"respuesta\":\"").append(escapeJson(userAns)).append("\"")
                   .append(",\"acierto\":").append(acierto).append("}");
            if (i < total - 1) detalle.append(",");
        }
        detalle.append("]");
        int nota = total > 0 ? Math.round((correctas * 100f) / total) : 0;
        return "{\"nota\":" + nota + ",\"correctas\":" + correctas + ",\"total\":" + total
                + ",\"detalle\":" + detalle + "}";
    }

    // ---------- Configuracion IA ----------

    public Resultado guardarConfiguracionIA(int evalOralId, String prompt, String voz, String criterio,
            String porcentaje, String duracion) {
        ConfiguracionEvaluacionIA c = configuracionIAService.buscarPorEvaluacionOral(evalOralId);
        boolean nueva = (c == null);
        if (nueva) c = new ConfiguracionEvaluacionIA();
        if (prompt != null) c.promptComportamientoConfiguracionEvaluacionIA = prompt;
        if (voz != null) c.instruccionesVozConfiguracionEvaluacionIA = voz;
        if (criterio != null) c.criterioCalificacionConfiguracionEvaluacionIA = criterio;
        if (porcentaje != null && !porcentaje.isEmpty())
            c.porcentajeMinimoAprobacionConfiguracionEvaluacionIA = Float.parseFloat(porcentaje);
        if (duracion != null && !duracion.isEmpty())
            c.duracionMaximaSegundosConfiguracionEvaluacionIA = Integer.parseInt(duracion);
        c.idEvaluacionOral = evalOralId;
        boolean ok = nueva ? configuracionIAService.crearConfiguracionEvaluacionIA(c)
                           : configuracionIAService.actualizarConfiguracionEvaluacionIA(c);
        return new Resultado(200, ok
                ? "{\"mensaje\":\"Configuracion guardada\",\"id\":" + c.getIdConfiguracionEvaluacionIA() + "}"
                : "{\"error\":\"No se pudo guardar\"}");
    }

    public Resultado eliminarConfigIA(int id) {
        boolean ok = configuracionIAService.eliminarConfiguracionEvaluacionIA(id);
        return new Resultado(200, ok
                ? "{\"mensaje\":\"Configuracion eliminada\"}"
                : "{\"error\":\"No se pudo eliminar\"}");
    }

    private String toJsonConfigIA(ConfiguracionEvaluacionIA c) {
        return "{\"id\":" + c.getIdConfiguracionEvaluacionIA()
            + ",\"idEvaluacionOral\":" + c.idEvaluacionOral
            + ",\"promptComportamiento\":\"" + escapeJson(c.promptComportamientoConfiguracionEvaluacionIA) + "\""
            + ",\"instruccionesVoz\":\"" + escapeJson(c.instruccionesVozConfiguracionEvaluacionIA) + "\""
            + ",\"criterioCalificacion\":\"" + escapeJson(c.criterioCalificacionConfiguracionEvaluacionIA) + "\""
            + ",\"porcentajeMinimoAprobacion\":" + c.porcentajeMinimoAprobacionConfiguracionEvaluacionIA
            + ",\"duracionMaximaSegundos\":" + c.duracionMaximaSegundosConfiguracionEvaluacionIA + "}";
    }

    // ---------- Evaluaciones ----------

    public Resultado actualizarEvaluacion(int id, String instrucciones) {
        Evaluacion e = evaluacionRepository.findById(id).orElse(null);
        if (e == null) {
            return new Resultado(200, "{\"error\":\"Evaluacion no encontrada\"}");
        }
        if (instrucciones != null) e.instruccionesEvaluacion = instrucciones;
        boolean ok = actualizarEvaluacionBase(e);
        return new Resultado(200, ok
                ? "{\"mensaje\":\"Evaluacion actualizada\"}"
                : "{\"error\":\"No se pudo actualizar\"}");
    }

    public Resultado eliminarEvaluacion(int id) {
        boolean ok = eliminarEvaluacionBase(id);
        return new Resultado(200, ok
                ? "{\"mensaje\":\"Evaluacion eliminada\"}"
                : "{\"error\":\"No se pudo eliminar\"}");
    }

    public Resultado crearEvaluacion(String tipo, int idTema, String instrucciones, String tiempoLimite) {
        Evaluacion e;
        if ("ORAL".equalsIgnoreCase(tipo)) {
            e = new EvaluacionOral();
            e.tipo = "ORAL";
        } else {
            EvaluacionEscrita escrita = new EvaluacionEscrita();
            escrita.tiempoLimiteMinutosEvaluacionEscrita =
                    tiempoLimite != null && !tiempoLimite.isEmpty() ? Integer.parseInt(tiempoLimite) : 60;
            e = escrita;
            e.tipo = "ESCRITA";
        }
        e.instruccionesEvaluacion = instrucciones;
        e.idTema = idTema;
        boolean ok = crearEvaluacionBase(e);
        return new Resultado(200, ok
                ? "{\"mensaje\":\"Evaluacion creada\",\"id\":" + e.getIdEvaluacion() + "}"
                : "{\"error\":\"No se pudo crear\"}");
    }

    private List<Evaluacion> evaluacionesPorVersion(int idCursoVersion) {
        List<Integer> ids = evaluacionRepository.buscarIdsPorCursoVersion(idCursoVersion);
        List<Evaluacion> lista = new ArrayList<>();
        for (Integer id : ids) {
            if (id != null) evaluacionRepository.findById(id).ifPresent(lista::add);
        }
        return lista;
    }

    private boolean actualizarEvaluacionBase(Evaluacion e) {
        try {
            return evaluacionRepository.actualizarDatosBase(
                    e.getIdEvaluacion(), e.instruccionesEvaluacion, e.idTema) > 0;
        } catch (Exception ex) {
            System.err.println("No se pudo actualizar evaluacion: " + ex.getMessage());
            return false;
        }
    }

    private boolean eliminarEvaluacionBase(int id) {
        try {
            return evaluacionRepository.eliminarPorId(id) > 0;
        } catch (Exception ex) {
            System.err.println("No se pudo eliminar evaluacion: " + ex.getMessage());
            return false;
        }
    }

    private boolean crearEvaluacionBase(Evaluacion e) {
        try {
            Evaluacion guardada = evaluacionRepository.saveAndFlush(e);
            if (guardada != null) {
                e.setIdEvaluacion(guardada.getIdEvaluacion());
                return true;
            }
        } catch (Exception ex) {
            System.err.println("No se pudo crear evaluacion: " + ex.getMessage());
        }
        return false;
    }

    private String escapeJson(String s) {
        return proyectasaber.domain.JsonUtil.escape(s);
    }
}
