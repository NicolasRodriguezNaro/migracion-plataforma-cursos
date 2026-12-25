package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.config.Conexion;
import proyectasaber.domain.ConfiguracionEvaluacionIA;
import proyectasaber.domain.ConfiguracionSistema;
import proyectasaber.domain.Evaluacion;
import proyectasaber.domain.Inscripcion;
import proyectasaber.domain.MensajeConversacion;
import proyectasaber.domain.Modulo;
import proyectasaber.domain.ResultadoEvaluacion;
import proyectasaber.domain.SesionEvaluacionOral;
import proyectasaber.domain.Tema;
import proyectasaber.domain.enums.EstadoResultado;
import proyectasaber.domain.enums.EstadoSesionOral;
import proyectasaber.domain.enums.RolMensaje;
import proyectasaber.repository.jpa.EvaluacionRepository;
import proyectasaber.repository.jpa.ServicioEvaluacionIARepository;
import proyectasaber.util.LogUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.List;
import java.util.logging.Logger;

/**
 * Logica de negocio de la evaluacion oral con IA (portada de SesionOralServlet):
 * inicio de sesion con ticket WebSocket de un solo uso, respuestas de texto
 * (respaldo), finalizacion con calificacion sugerida por IA y marcado de error.
 */
@Service
public class SesionOralService {

    private static final Logger LOG = Logger.getLogger(SesionOralService.class.getName());

    private final SesionEvaluacionOralJpaService sesionJpaService;
    private final MensajeConversacionJpaService mensajeJpaService;
    private final ConfiguracionEvaluacionIAService configuracionIAService;
    private final ConfiguracionSistemaService configuracionSistemaService;
    private final ServicioEvaluacionIARepository servicioEvaluacionIARepository;
    private final EvaluacionRepository evaluacionRepository;
    private final ResultadoEvaluacionJpaService resultadoJpaService;
    private final InscripcionJpaService inscripcionJpaService;
    private final TemaService temaService;
    private final ModuloService moduloService;
    private final CursoVersionService versionService;
    private final ServicioEvaluacionIA servicioIA;
    private final AutorizacionJpaService autorizacionJpaService;
    private final TicketOralStore ticketOralStore;

    public SesionOralService(TicketOralStore ticketOralStore,
                             ConfiguracionEvaluacionIAService configuracionIAService,
                             ConfiguracionSistemaService configuracionSistemaService,
                             ServicioEvaluacionIARepository servicioEvaluacionIARepository,
                             EvaluacionRepository evaluacionRepository,
                             TemaService temaService,
                             ModuloService moduloService,
                             ServicioEvaluacionIA servicioIA,
                             CursoVersionService versionService,
                             InscripcionJpaService inscripcionJpaService,
                             ResultadoEvaluacionJpaService resultadoJpaService,
                             SesionEvaluacionOralJpaService sesionJpaService,
                             MensajeConversacionJpaService mensajeJpaService,
                             AutorizacionJpaService autorizacionJpaService) {
        this.ticketOralStore = ticketOralStore;
        this.configuracionIAService = configuracionIAService;
        this.configuracionSistemaService = configuracionSistemaService;
        this.servicioEvaluacionIARepository = servicioEvaluacionIARepository;
        this.evaluacionRepository = evaluacionRepository;
        this.temaService = temaService;
        this.moduloService = moduloService;
        this.servicioIA = servicioIA;
        this.versionService = versionService;
        this.inscripcionJpaService = inscripcionJpaService;
        this.resultadoJpaService = resultadoJpaService;
        this.sesionJpaService = sesionJpaService;
        this.mensajeJpaService = mensajeJpaService;
        this.autorizacionJpaService = autorizacionJpaService;
    }

    /** Resultado de una operacion: estado HTTP + cuerpo JSON. */
    public record Resultado(int status, String json) {
    }

    // ---------- Consultas y permisos ----------

    public SesionEvaluacionOral buscarSesion(int id) {
        return sesionJpaService.buscarPorId(id);
    }

    public boolean esInscripcionDeAprendiz(int inscripcionId, int usuarioId) {
        Inscripcion ins = inscripcionJpaService.buscarPorId(inscripcionId);
        return ins != null && ins.idAprendiz == usuarioId;
    }

    public Integer versionDeEvaluacion(int evaluacionId) {
        return autorizacionJpaService.versionDeEvaluacion(evaluacionId);
    }

    public Integer versionDeInscripcion(int inscripcionId) {
        return autorizacionJpaService.versionDeInscripcion(inscripcionId);
    }

    public String sesionJson(SesionEvaluacionOral s) {
        return toJsonSesion(s, mensajeJpaService.buscarPorSesionEvaluacionOral(s.getIdSesionEvaluacionOral()));
    }

    public String porInscripcionJson(int evaluacionOralId, int inscripcionId) {
        SesionEvaluacionOral encontrada = null;
        for (SesionEvaluacionOral s : sesionJpaService.buscarPorInscripcion(inscripcionId)) {
            if (s.idEvaluacionOral == evaluacionOralId) {
                encontrada = s;
            }
        }
        if (encontrada == null) {
            return "{\"vacia\":true}";
        }
        return toJsonSesion(encontrada,
                mensajeJpaService.buscarPorSesionEvaluacionOral(encontrada.getIdSesionEvaluacionOral()));
    }

    // ---------- Inicio de sesion oral ----------

    public Resultado iniciar(int evaluacionOralId, int inscripcionId, Integer usuarioId,
            String rol, String contextPath) throws Exception {
        ConfiguracionEvaluacionIA config = configuracionIAService.buscarPorEvaluacionOral(evaluacionOralId);
        if (config == null) {
            return new Resultado(200,
                    "{\"error\":\"Esta evaluacion oral no tiene configuracion de IA. Contacta al docente.\"}");
        }

        ConfiguracionSistema cs = configuracionSistemaService.buscar();
        String apiKey = cs != null ? cs.apiKeyIAConfiguracionSistema : null;
        if (apiKey == null || apiKey.trim().isEmpty()) {
            return new Resultado(200,
                    "{\"error\":\"El administrador no ha configurado la API key de IA en Configuracion del Sistema.\"}");
        }
        String modelo = (cs != null && cs.modeloIAConfiguracionSistema != null
                && !cs.modeloIAConfiguracionSistema.trim().isEmpty())
                ? cs.modeloIAConfiguracionSistema.trim() : ServicioEvaluacionIA.MODELO_LIVE_POR_DEFECTO;
        if (!ServicioEvaluacionIA.esModeloLive(modelo)) {
            modelo = ServicioEvaluacionIA.MODELO_LIVE_POR_DEFECTO;
        }
        int duracionMax = config.duracionMaximaSegundosConfiguracionEvaluacionIA > 0
                ? config.duracionMaximaSegundosConfiguracionEvaluacionIA
                : (cs != null ? cs.duracionMaximaEvaluacionOralConfiguracionSistema : 300);

        // Bloques la inscripcion serializan dos inicios simultaneos. La consulta
        // y la creacion se hacen en la misma transaccion; la fecha de inicio de
        // la base sigue siendo la fuente autoritativa para las reconexiones.
        int segundosRestantes = duracionMax;
        SesionEvaluacionOral s = null;
        long ahora = System.currentTimeMillis();
        List<Integer> servicios = servicioEvaluacionIARepository.listarIds();
        try (Connection conn = Conexion.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT id_inscripcion FROM inscripcion WHERE id_inscripcion = ? FOR UPDATE")) {
                    ps.setInt(1, inscripcionId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return new Resultado(409, "{\"error\":\"La inscripcion ya no existe\"}");
                        }
                    }
                }
                s = sesionJpaService.buscarActivaParaActualizar(conn, inscripcionId, evaluacionOralId);
                if (s != null) {
                    int restante = segundosRestantes(s, duracionMax, ahora);
                    if (restante <= 0) {
                        sesionJpaService.marcarErrorSesionEvaluacionOral(conn,
                                s.getIdSesionEvaluacionOral(),
                                "Tiempo maximo de la evaluacion excedido");
                        conn.commit();
                        return new Resultado(409, "{\"error\":\"La sesion expiro por tiempo. Contacta al docente.\"}");
                    }
                    segundosRestantes = restante;
                } else {
                    s = new SesionEvaluacionOral();
                    s.fechaInicioSesionEvaluacionOral = new java.util.Date(ahora);
                    s.estadoSesionEvaluacionOral = EstadoSesionOral.EN_CURSO;
                    s.proveedorIASesionEvaluacionOral = cs != null ? cs.proveedorIAConfiguracionSistema : "gemini";
                    s.modeloIASesionEvaluacionOral = modelo;
                    s.porcentajeAprobacionAplicadoSesionEvaluacionOral = config.porcentajeMinimoAprobacionConfiguracionEvaluacionIA;
                    s.idEvaluacionOral = evaluacionOralId;
                    s.idInscripcion = inscripcionId;
                    s.idServicioEvaluacionIA = servicios.isEmpty() ? 0 : servicios.get(0);
                    if (!sesionJpaService.crearSesionEvaluacionOral(conn, s)) {
                        conn.rollback();
                        return new Resultado(200, "{\"error\":\"No se pudo iniciar la sesion\"}");
                    }
                    segundosRestantes = duracionMax;
                }
                conn.commit();
            } catch (SQLIntegrityConstraintViolationException dup) {
                // Si otra instancia gano la carrera, el indice unico rechaza el
                // duplicado; se reutiliza la sesion ganadora.
                conn.rollback();
                s = sesionJpaService.buscarActiva(inscripcionId, evaluacionOralId);
                if (s == null) {
                    return new Resultado(409, "{\"error\":\"No se pudo iniciar la sesion. Intenta de nuevo.\"}");
                }
                int restante = segundosRestantes(s, duracionMax, ahora);
                if (restante <= 0) {
                    sesionJpaService.marcarErrorSesionEvaluacionOral(
                            s.getIdSesionEvaluacionOral(),
                            "Tiempo maximo de la evaluacion excedido");
                    return new Resultado(409, "{\"error\":\"La sesion expiro por tiempo. Contacta al docente.\"}");
                }
                segundosRestantes = restante;
            } catch (Exception e) {
                conn.rollback();
                throw e;
            }
        }
        if (s == null) {
            return new Resultado(503, "{\"error\":\"No se pudo iniciar la sesion\"}");
        }

        if (usuarioId == null) {
            return new Resultado(401, "{\"error\":\"Sesion no valida\"}");
        }
        String ticket = ticketOralStore.crear(s.getIdSesionEvaluacionOral(), usuarioId, rol);
        if (ticket == null) {
            return new Resultado(503, "{\"error\":\"No se pudo crear el ticket de sesion\"}");
        }

        return new Resultado(200, "{\"id\":" + s.getIdSesionEvaluacionOral()
                + ",\"estado\":\"" + (s.estadoSesionEvaluacionOral != null ? s.estadoSesionEvaluacionOral.name() : "") + "\""
                + ",\"idEvaluacionOral\":" + s.idEvaluacionOral
                + ",\"idInscripcion\":" + s.idInscripcion
                + ",\"wsTicket\":\"" + escapeJson(ticket) + "\""
                + ",\"wsPath\":\"" + escapeJson(contextPath + "/api/sesion-oral/live") + "\""
                + ",\"umbral\":" + s.porcentajeAprobacionAplicadoSesionEvaluacionOral
                + ",\"duracionMax\":" + duracionMax
                + ",\"segundosRestantes\":" + segundosRestantes
                + ",\"mensajes\":" + mensajesJson(mensajeJpaService.buscarPorSesionEvaluacionOral(s.getIdSesionEvaluacionOral())) + "}");
    }

    private int segundosRestantes(SesionEvaluacionOral s, int duracionMax, long ahora) {
        long inicio = s != null && s.fechaInicioSesionEvaluacionOral != null
                ? s.fechaInicioSesionEvaluacionOral.getTime() : ahora;
        long transcurrido = Math.max(0L, ahora - inicio) / 1000L;
        return duracionMax - (int) transcurrido;
    }

    // ---------- Respuesta de texto (respaldo sin WebSocket) ----------

    public Resultado responder(SesionEvaluacionOral s, String texto) throws Exception {
        int sesionId = s.getIdSesionEvaluacionOral();
        ConfiguracionEvaluacionIA config = configuracionIAService.buscarPorEvaluacionOral(s.idEvaluacionOral);
        int configId = config != null ? config.getIdConfiguracionEvaluacionIA() : 0;
        String seguimiento = "Gracias por tu respuesta. "
                + servicioIA.generarPreguntaServicioEvaluacionIA(configId,
                    contextoDeEvaluacion(s.idEvaluacionOral));

        int ordenFinal;
        try (Connection conn = Conexion.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int orden = mensajeJpaService.ultimoOrden(conn, sesionId) + 1;
                MensajeConversacion usuario = new MensajeConversacion();
                usuario.ordenMensajeConversacion = orden;
                usuario.rolMensajeConversacion = RolMensaje.USUARIO;
                usuario.textoMensajeConversacion = texto;
                usuario.timestampMensajeConversacion = new java.util.Date();
                usuario.origenMensajeConversacion = "TEXTO_SERVIDOR";
                usuario.estadoMensajeConversacion = "BORRADOR";
                usuario.claveIdempotenciaMensaje = java.util.UUID.randomUUID().toString();
                if (!mensajeJpaService.registrarMensajeConversacion(conn, sesionId, usuario)) {
                    throw new SQLException("No se pudo guardar la respuesta del estudiante");
                }

                MensajeConversacion ia = new MensajeConversacion();
                ia.ordenMensajeConversacion = orden + 1;
                ia.rolMensajeConversacion = RolMensaje.IA;
                ia.textoMensajeConversacion = seguimiento;
                ia.timestampMensajeConversacion = new java.util.Date();
                ia.origenMensajeConversacion = "TEXTO_SERVIDOR";
                ia.estadoMensajeConversacion = "BORRADOR";
                ia.claveIdempotenciaMensaje = java.util.UUID.randomUUID().toString();
                if (!mensajeJpaService.registrarMensajeConversacion(conn, sesionId, ia)) {
                    throw new SQLException("No se pudo guardar la pregunta de la IA");
                }
                conn.commit();
                ordenFinal = orden + 1;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
        return new Resultado(200, "{\"mensaje\":\"" + escapeJson(seguimiento)
                + "\",\"orden\":" + ordenFinal + "}");
    }

    // ---------- Finalizacion y calificacion sugerida ----------

    public Resultado finalizar(SesionEvaluacionOral s) throws Exception {
        int sesionId = s.getIdSesionEvaluacionOral();
        if (s.estadoSesionEvaluacionOral == EstadoSesionOral.ERROR) {
            return new Resultado(200, "{\"error\":\"La sesion esta marcada con error\"}");
        }
        if (s.estadoSesionEvaluacionOral == EstadoSesionOral.FINALIZADA) {
            SesionOralActiva.cerrarSesion(sesionId);
            return new Resultado(200, respuestaExistente(s));
        }

        // La transcripcion autoritativa vive en el servidor. El cliente no
        // puede enviar transcripcion ni mensajes en esta peticion.
        SesionOralActiva activa = SesionOralActiva.obtener(sesionId);
        if (activa != null && !activa.prepararFinalizacion()) {
            return new Resultado(500,
                    "{\"error\":\"No se pudo guardar la transcripcion de la evaluacion\"}");
        }

        List<MensajeConversacion> mensajes = mensajeJpaService.buscarPorSesionEvaluacionOral(sesionId);
        String textoEvaluar = construirTranscripcion(mensajes);
        if (textoEvaluar.isEmpty() || !hayMensajeUsuario(mensajes)) {
            sesionJpaService.marcarErrorSesionEvaluacionOral(sesionId, "Sin respuestas del estudiante");
            SesionOralActiva.cerrarSesion(sesionId);
            return new Resultado(200, "{\"error\":\"No hay respuestas para calificar\"}");
        }
        if (textoEvaluar.length() > 30000) {
            textoEvaluar = textoEvaluar.substring(0, 30000) + "...";
        }

        ConfiguracionEvaluacionIA config = configuracionIAService.buscarPorEvaluacionOral(s.idEvaluacionOral);
        int configId = config != null ? config.getIdConfiguracionEvaluacionIA() : 0;
        String contexto = contextoDeEvaluacion(s.idEvaluacionOral);

        float umbral = s.porcentajeAprobacionAplicadoSesionEvaluacionOral > 0
                ? s.porcentajeAprobacionAplicadoSesionEvaluacionOral
                : (config != null ? config.porcentajeMinimoAprobacionConfiguracionEvaluacionIA : 60f);

        ServicioEvaluacionIA.ResultadoIA ia = servicioIA.calificarConGemini(textoEvaluar, configId, contexto);
        // La nota de la IA es siempre una sugerencia. El docente debe
        // confirmarla; asi una inyeccion de prompt no puede fijar la
        // nota academica final por si sola.
        boolean enRevision = true;
        boolean sospechosa = ia != null && ia.sospechoso;
        float nota = ia != null ? Math.round(ia.nota * 10.0f) / 10.0f : 0.0f;
        String justificacion = ia != null
                ? ia.justificacion
                : "No se pudo calificar automaticamente. La evaluacion queda pendiente de revision por el docente.";
        if (sospechosa && (justificacion == null || justificacion.trim().isEmpty())) {
            justificacion = "La transcripcion contiene posibles instrucciones dirigidas al evaluador. "
                    + "Queda pendiente de revision docente.";
        }

        ResultadoEvaluacion r = new ResultadoEvaluacion();
        r.fechaRealizacionResultadoEvaluacion = new java.util.Date();
        r.notaResultadoEvaluacion = nota;
        r.respuestaTextoResultadoEvaluacion = textoEvaluar;
        r.estadoResultadoEvaluacion = EstadoResultado.EN_REVISION;
        r.idEvaluacion = s.idEvaluacionOral;
        r.idInscripcion = s.idInscripcion;

        try (Connection conn = Conexion.getConnection()) {
            conn.setAutoCommit(false);
            try {
                SesionEvaluacionOral bloqueada = sesionJpaService.buscarPorIdParaActualizar(conn, sesionId);
                if (bloqueada == null) {
                    throw new SQLException("Sesion no encontrada");
                }
                if (bloqueada.estadoSesionEvaluacionOral == EstadoSesionOral.FINALIZADA) {
                    conn.rollback();
                    SesionOralActiva.cerrarSesion(sesionId);
                    return new Resultado(200, respuestaExistente(bloqueada));
                }
                mensajeJpaService.consolidarMensajes(conn, sesionId);
                if (!sesionJpaService.finalizarSesionEvaluacionOral(conn, sesionId, nota, justificacion)) {
                    throw new SQLException("No se pudo finalizar la sesion");
                }
                if (!resultadoJpaService.crearResultadoEvaluacion(conn, r)) {
                    throw new SQLException("No se pudo guardar el resultado");
                }
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }

        SesionOralActiva.cerrarSesion(sesionId);
        return new Resultado(200, "{\"mensaje\":\"Evaluacion finalizada\""
                + ",\"nota\":" + nota
                + ",\"umbral\":" + umbral
                + ",\"aprobado\":" + (!enRevision && nota >= umbral)
                + ",\"enRevision\":" + enRevision
                + ",\"justificacion\":\"" + escapeJson(justificacion) + "\""
                + ",\"resultadoId\":" + r.getIdResultadoEvaluacion() + "}");
    }

    public Resultado marcarError(int sesionId, String motivo) {
        boolean ok = sesionJpaService.marcarErrorSesionEvaluacionOral(sesionId, motivo);
        SesionOralActiva.cerrarSesion(sesionId);
        return new Resultado(200, ok
                ? "{\"mensaje\":\"Sesion marcada con error\"}"
                : "{\"error\":\"No se pudo marcar\"}");
    }

    // ---------- Auxiliares ----------

    private String contextoDeEvaluacion(int evaluacionOralId) {
        Evaluacion e = evaluacionRepository.findById(evaluacionOralId).orElse(null);
        if (e == null) return "";
        Tema t = temaService.buscarPorId(e.idTema);
        Modulo m = t != null ? moduloService.buscarPorId(t.idModulo) : null;
        StringBuilder sb = new StringBuilder();
        if (m != null) {
            String contextoCurso = versionService.obtenerContextoIACursoVersion(m.idCursoVersion);
            if (contextoCurso != null && !contextoCurso.trim().isEmpty()) sb.append(contextoCurso);
            if (esTexto(m.tituloModulo)) sb.append("Modulo: ").append(m.tituloModulo.trim()).append("\n");
        }
        if (t != null) {
            if (esTexto(t.tituloTema)) sb.append("Tema: ").append(t.tituloTema.trim()).append("\n");
            if (esTexto(t.contenidoTema)) {
                String contenido = t.contenidoTema.trim();
                if (contenido.length() > 4000) contenido = contenido.substring(0, 4000) + "...";
                sb.append("Contenido del tema:\n").append(contenido).append("\n");
            }
        }
        if (esTexto(e.instruccionesEvaluacion)) {
            sb.append("Instrucciones de la evaluacion: ").append(e.instruccionesEvaluacion.trim()).append("\n");
        }
        return sb.toString();
    }

    private String construirTranscripcion(List<MensajeConversacion> mensajes) {
        StringBuilder sb = new StringBuilder();
        for (MensajeConversacion m : mensajes) {
            if (m.textoMensajeConversacion == null || m.textoMensajeConversacion.trim().isEmpty()) continue;
            sb.append(m.rolMensajeConversacion == RolMensaje.IA ? "Evaluador IA: " : "Estudiante: ")
              .append(m.textoMensajeConversacion.trim())
              .append("\n\n");
        }
        return sb.toString().trim();
    }

    private boolean hayMensajeUsuario(List<MensajeConversacion> mensajes) {
        for (MensajeConversacion m : mensajes) {
            if (m.rolMensajeConversacion == RolMensaje.USUARIO
                    && m.textoMensajeConversacion != null
                    && !m.textoMensajeConversacion.trim().isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private float umbralDe(SesionEvaluacionOral s) {
        if (s.porcentajeAprobacionAplicadoSesionEvaluacionOral > 0) {
            return s.porcentajeAprobacionAplicadoSesionEvaluacionOral;
        }
        ConfiguracionEvaluacionIA config = configuracionIAService.buscarPorEvaluacionOral(s.idEvaluacionOral);
        return config != null ? config.porcentajeMinimoAprobacionConfiguracionEvaluacionIA : 60f;
    }

    /** Respuesta idempotente. Si falta el resultado, lo repara desde la sesion. */
    private String respuestaExistente(SesionEvaluacionOral s) {
        ResultadoEvaluacion r = resultadoJpaService.buscarPorEvaluacionEInscripcion(
                s.idEvaluacionOral, s.idInscripcion);
        if (r == null) {
            try (Connection conn = Conexion.getConnection()) {
                conn.setAutoCommit(false);
                try {
                    SesionEvaluacionOral bloqueada = sesionJpaService.buscarPorIdParaActualizar(
                            conn, s.getIdSesionEvaluacionOral());
                    if (bloqueada == null) throw new SQLException("Sesion no encontrada");
                    r = resultadoJpaService.buscarPorEvaluacionEInscripcion(
                            conn, bloqueada.idEvaluacionOral, bloqueada.idInscripcion);
                    if (r == null) {
                        List<MensajeConversacion> mensajes = mensajeJpaService
                                .buscarPorSesionEvaluacionOral(conn, bloqueada.getIdSesionEvaluacionOral());
                        mensajeJpaService.consolidarMensajes(conn, bloqueada.getIdSesionEvaluacionOral());
                        r = new ResultadoEvaluacion();
                        r.fechaRealizacionResultadoEvaluacion = new java.util.Date();
                        r.notaResultadoEvaluacion = bloqueada.notaIASesionEvaluacionOral;
                        r.respuestaTextoResultadoEvaluacion = construirTranscripcion(mensajes);
                        r.estadoResultadoEvaluacion = bloqueada.notaIASesionEvaluacionOral <= 0
                                ? EstadoResultado.EN_REVISION
                                : (bloqueada.notaIASesionEvaluacionOral >= umbralDe(bloqueada)
                                    ? EstadoResultado.APROBADO : EstadoResultado.REPROBADO);
                        r.idEvaluacion = bloqueada.idEvaluacionOral;
                        r.idInscripcion = bloqueada.idInscripcion;
                        if (!resultadoJpaService.crearResultadoEvaluacion(conn, r)) {
                            throw new SQLException("No se pudo reparar el resultado");
                        }
                    }
                    conn.commit();
                } catch (SQLException ex) {
                    conn.rollback();
                    LogUtil.error(LOG, "SesionOralService.respuestaExistente", ex);
                    r = null;
                } finally {
                    conn.setAutoCommit(true);
                }
            } catch (SQLException ex) {
                LogUtil.error(LOG, "SesionOralService.respuestaExistente", ex);
            }
        }
        if (r == null) {
            return "{\"error\":\"La sesion esta finalizada pero no tiene resultado\"}";
        }
        boolean enRevision = r.estadoResultadoEvaluacion == EstadoResultado.EN_REVISION;
        float umbral = umbralDe(s);
        boolean aprobado = !enRevision && r.notaResultadoEvaluacion >= umbral;
        return "{\"mensaje\":\"Evaluacion ya calificada\""
                + ",\"nota\":" + r.notaResultadoEvaluacion
                + ",\"umbral\":" + umbral
                + ",\"aprobado\":" + aprobado
                + ",\"enRevision\":" + enRevision
                + ",\"justificacion\":\"" + escapeJson(s.justificacionNotaSesionEvaluacionOral) + "\""
                + ",\"resultadoId\":" + r.getIdResultadoEvaluacion() + "}";
    }

    private boolean esTexto(String s) {
        return s != null && !s.trim().isEmpty();
    }

    private String mensajesJson(List<MensajeConversacion> mensajes) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < mensajes.size(); i++) {
            MensajeConversacion m = mensajes.get(i);
            sb.append("{\"orden\":").append(m.ordenMensajeConversacion)
              .append(",\"rol\":\"").append(m.rolMensajeConversacion != null ? m.rolMensajeConversacion.name() : "").append("\"")
              .append(",\"texto\":\"").append(escapeJson(m.textoMensajeConversacion)).append("\"}");
            if (i < mensajes.size() - 1) sb.append(",");
        }
        sb.append("]");
        return sb.toString();
    }

    private String toJsonSesion(SesionEvaluacionOral s, List<MensajeConversacion> mensajes) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"id\":").append(s.getIdSesionEvaluacionOral())
          .append(",\"estado\":\"").append(s.estadoSesionEvaluacionOral != null ? s.estadoSesionEvaluacionOral.name() : "").append("\"")
          .append(",\"idEvaluacionOral\":").append(s.idEvaluacionOral)
          .append(",\"idInscripcion\":").append(s.idInscripcion)
          .append(",\"notaIA\":").append(s.notaIASesionEvaluacionOral)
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

    private String escapeJson(String s) {
        return proyectasaber.domain.JsonUtil.escape(s);
    }
}
