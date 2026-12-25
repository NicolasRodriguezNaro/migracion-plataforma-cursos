package proyectasaber.websocket;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import proyectasaber.domain.ConfiguracionEvaluacionIA;
import proyectasaber.domain.ConfiguracionSistema;
import proyectasaber.domain.Inscripcion;
import proyectasaber.domain.SesionEvaluacionOral;
import proyectasaber.domain.enums.EstadoSesionOral;
import proyectasaber.service.AutorizacionJpaService;
import proyectasaber.service.ConfiguracionEvaluacionIAService;
import proyectasaber.service.ConfiguracionSistemaService;
import proyectasaber.service.ContextoOral;
import proyectasaber.service.InscripcionJpaService;
import proyectasaber.service.MensajeConversacionJpaService;
import proyectasaber.service.ServicioEvaluacionIA;
import proyectasaber.service.SesionEvaluacionOralJpaService;
import proyectasaber.service.SesionOralActiva;
import proyectasaber.service.TicketOralStore;
import proyectasaber.util.LogUtil;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * WebSocket que conecta al navegador con el proxy del servidor hacia Gemini Live.
 * El navegador nunca recibe la API key ni la transcripcion autoritativa.
 *
 * Equivalente Spring de SesionOralLiveSocket (@ServerEndpoint en /api/sesion-oral/live).
 */
@Component
public class OralLiveHandler extends TextWebSocketHandler {

    private static final Logger LOG = Logger.getLogger("MiCurosSof.OralSocket");

    private final SesionEvaluacionOralJpaService sesionJpaService;
    private final MensajeConversacionJpaService mensajeJpaService;
    private final ConfiguracionEvaluacionIAService configuracionIAService;
    private final ConfiguracionSistemaService configuracionSistemaService;
    private final InscripcionJpaService inscripcionJpaService;
    private final AutorizacionJpaService autorizacionJpaService;
    private final TicketOralStore ticketOralStore;
    private final ServicioEvaluacionIA servicioIA;
    private final ContextoOral contextoOral;

    public OralLiveHandler(TicketOralStore ticketOralStore,
                           ConfiguracionEvaluacionIAService configuracionIAService,
                           ConfiguracionSistemaService configuracionSistemaService,
                           ServicioEvaluacionIA servicioIA,
                           ContextoOral contextoOral,
                           InscripcionJpaService inscripcionJpaService,
                           SesionEvaluacionOralJpaService sesionJpaService,
                           MensajeConversacionJpaService mensajeJpaService,
                           AutorizacionJpaService autorizacionJpaService) {
        this.ticketOralStore = ticketOralStore;
        this.configuracionIAService = configuracionIAService;
        this.configuracionSistemaService = configuracionSistemaService;
        this.servicioIA = servicioIA;
        this.contextoOral = contextoOral;
        this.inscripcionJpaService = inscripcionJpaService;
        this.sesionJpaService = sesionJpaService;
        this.mensajeJpaService = mensajeJpaService;
        this.autorizacionJpaService = autorizacionJpaService;
    }

    /** Sesiones vivas indexadas por id de la sesion WebSocket de Spring. */
    private final ConcurrentHashMap<String, SesionOralActiva> activas = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        SesionOralActiva activa = null;
        try {
            String ticket = parametro(session.getUri(), "ticket");
            TicketOralStore.Ticket t = ticketOralStore.consumir(ticket);
            if (t == null) {
                rechazar(session, "Ticket de sesion invalido o expirado");
                return;
            }
            int idSesion = t.idSesion;

            SesionEvaluacionOral s = sesionJpaService.buscarPorId(idSesion);
            if (s == null) {
                rechazar(session, "Sesion no encontrada");
                return;
            }
            if (s.estadoSesionEvaluacionOral != EstadoSesionOral.INICIADA
                    && s.estadoSesionEvaluacionOral != EstadoSesionOral.EN_CURSO) {
                rechazar(session, "La sesion ya no esta activa");
                return;
            }
            if (!esDueno(s, t)) {
                rechazar(session, "No autorizado");
                return;
            }

            ConfiguracionEvaluacionIA config = configuracionIAService.buscarPorEvaluacionOral(s.idEvaluacionOral);
            if (config == null) {
                rechazar(session, "La evaluacion no tiene configuracion de IA");
                return;
            }
            ConfiguracionSistema cs = configuracionSistemaService.buscar();
            String apiKey = cs != null ? cs.apiKeyIAConfiguracionSistema : null;
            if (apiKey == null || apiKey.trim().isEmpty()) {
                rechazar(session, "La API key de IA no esta configurada");
                return;
            }

            String modelo = cs.modeloIAConfiguracionSistema;
            if (modelo == null || modelo.trim().isEmpty() || !ServicioEvaluacionIA.esModeloLive(modelo)) {
                modelo = ServicioEvaluacionIA.MODELO_LIVE_POR_DEFECTO;
            }
            int duracion = config.duracionMaximaSegundosConfiguracionEvaluacionIA > 0
                    ? config.duracionMaximaSegundosConfiguracionEvaluacionIA
                    : (cs.duracionMaximaEvaluacionOralConfiguracionSistema > 0
                        ? cs.duracionMaximaEvaluacionOralConfiguracionSistema : 300);
            String contexto = contextoOral.construir(s.idEvaluacionOral);
            String instruccion = servicioIA
                    .construirInstruccionSistema(config.getIdConfiguracionEvaluacionIA(), contexto);
            float umbral = s.porcentajeAprobacionAplicadoSesionEvaluacionOral > 0
                    ? s.porcentajeAprobacionAplicadoSesionEvaluacionOral
                    : config.porcentajeMinimoAprobacionConfiguracionEvaluacionIA;

            long inicioMs = s.fechaInicioSesionEvaluacionOral != null
                    ? s.fechaInicioSesionEvaluacionOral.getTime()
                    : System.currentTimeMillis();
            if (duracion > 0
                    && (System.currentTimeMillis() - inicioMs) / 1000L >= duracion) {
                sesionJpaService.marcarErrorSesionEvaluacionOral(
                        idSesion, "Tiempo maximo de la evaluacion excedido");
                rechazar(session, "La sesion expiro por tiempo");
                return;
            }

            activa = new SesionOralActiva(idSesion, t.idUsuario, s.idEvaluacionOral, s.idInscripcion,
                    config.getIdConfiguracionEvaluacionIA(), modelo.trim(), "Charon", duracion,
                    instruccion, umbral, inicioMs, apiKey, mensajeJpaService);
            activa.setNavegador(new WebSocketNavegador(session));
            SesionOralActiva.registrar(activa);
            activas.put(session.getId(), activa);
            activa.conectarGemini();
        } catch (Exception e) {
            LogUtil.registrar(LOG, Level.SEVERE, "No se pudo abrir la sesion oral", e);
            if (activa != null) {
                activas.remove(session.getId());
                activa.cerrarSesion();
            }
            rechazar(session, "No se pudo iniciar la sesion de voz");
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        SesionOralActiva activa = activas.get(session.getId());
        if (activa != null) activa.recibirNavegador(message.getPayload());
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        SesionOralActiva activa = activas.remove(session.getId());
        if (activa != null) activa.navegadorCerrado();
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        LOG.log(Level.WARNING, "Error en WebSocket oral del navegador", exception);
        SesionOralActiva activa = activas.remove(session.getId());
        if (activa != null) activa.navegadorCerrado();
    }

    private boolean esDueno(SesionEvaluacionOral s, TicketOralStore.Ticket t) {
        if ("ADMINISTRADOR".equals(t.rol)) return true;
        Inscripcion ins = inscripcionJpaService.buscarPorId(s.idInscripcion);
        if (ins == null || ins.idAprendiz != t.idUsuario) return false;
        Integer versionEval = autorizacionJpaService.versionDeEvaluacion(s.idEvaluacionOral);
        Integer versionIns = autorizacionJpaService.versionDeInscripcion(s.idInscripcion);
        return versionEval != null && versionIns != null && versionEval.equals(versionIns);
    }

    private String parametro(URI uri, String nombre) {
        if (uri == null || uri.getRawQuery() == null) return null;
        for (String par : uri.getRawQuery().split("&")) {
            int igual = par.indexOf('=');
            String clave = igual >= 0 ? par.substring(0, igual) : par;
            if (clave.equals(nombre)) {
                String valor = igual >= 0 ? par.substring(igual + 1) : "";
                try {
                    return URLDecoder.decode(valor, StandardCharsets.UTF_8);
                } catch (Exception e) {
                    return null;
                }
            }
        }
        return null;
    }

    private void rechazar(WebSocketSession session, String motivo) {
        try {
            if (session.isOpen()) {
                session.close(CloseStatus.POLICY_VIOLATION.withReason(motivo));
            }
        } catch (Exception e) {
            LogUtil.registrar(LOG, Level.FINE, "No se pudo cerrar el WebSocket rechazado", e);
        }
    }

    /** Adapta la sesion WebSocket de Spring al contrato Navegador de SesionOralActiva. */
    private static final class WebSocketNavegador implements SesionOralActiva.Navegador {
        private final WebSocketSession session;

        WebSocketNavegador(WebSocketSession session) {
            this.session = session;
        }

        @Override
        public void enviar(String json) {
            synchronized (session) {
                try {
                    if (session.isOpen()) session.sendMessage(new TextMessage(json));
                } catch (Exception e) {
                    LogUtil.registrar(LOG, Level.FINE, "No se pudo enviar mensaje al navegador", e);
                }
            }
        }

        @Override
        public void cerrar(String motivo) {
            synchronized (session) {
                try {
                    if (session.isOpen()) session.close(CloseStatus.NORMAL.withReason(motivo));
                } catch (Exception e) {
                    LogUtil.registrar(LOG, Level.FINE, "No se pudo cerrar el WebSocket del navegador", e);
                }
            }
        }

        @Override
        public boolean estaAbierto() {
            return session.isOpen();
        }
    }
}
