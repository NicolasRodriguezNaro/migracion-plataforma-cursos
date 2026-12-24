package proyectasaber.service;

import proyectasaber.config.Conexion;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;
import proyectasaber.domain.ConfiguracionSistema;
import proyectasaber.domain.MensajeConversacion;
import proyectasaber.domain.enums.RolMensaje;
import proyectasaber.repository.jdbc.ConfiguracionSistemaDAO;
import proyectasaber.repository.jdbc.MensajeConversacionDAO;
import proyectasaber.util.ErrorUtil;

/**
 * Estado vivo de una evaluacion oral.
 *
 * El navegador recibe una copia de la transcripcion solo para mostrarla.
 * La copia autoritativa la construye esta clase a partir de lo que el
 * servidor recibe directamente de Gemini Live.
 */
public final class SesionOralActiva {

    private static final Logger LOG = Logger.getLogger("MiCurosSof.Oral");
    private static final ConcurrentHashMap<Integer, SesionOralActiva> ACTIVAS = new ConcurrentHashMap<>();
    // Los tokens efimeros de Gemini Live usan el endpoint "Constrained".
    private static final String GEMINI_WS = System.getProperty("micursos.gemini.ws",
            "wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1beta"
            + ".GenerativeService.BidiGenerateContentConstrained");
    private static final long MAX_INACTIVIDAD_MS = 5L * 60L * 1000L;
    private static volatile ScheduledExecutorService scheduler;

    private final int idSesion;
    private final int idUsuario;
    private final int idEvaluacionOral;
    private final int idInscripcion;
    private final int configuracionId;
    private final String modelo;
    private final String voz;
    private final int duracionMax;
    private final String instruccion;
    private final float umbral;
    private final long inicio;
    private final MensajeConversacionDAO mensajeDAO = new MensajeConversacionDAO();
    private final List<Pendiente> pendientes = new ArrayList<>();
    /** Transporte del navegador (WebSocket) hacia la interfaz del estudiante. */
    public interface Navegador {
        void enviar(String json);
        void cerrar(String motivo);
        boolean estaAbierto();
    }

    private final StringBuilder bufferGemini = new StringBuilder();
    private Navegador navegador;
    private WebSocket gemini;
    private Pendiente pendienteUsuario;
    private Pendiente pendienteIA;
    private boolean cerrada;
    private boolean finalizando;
    private boolean pendientePersistencia;
    private long ultimaActividad = System.currentTimeMillis();
    private ScheduledFuture<?> cierreProgramado;

    public SesionOralActiva(int idSesion, int idUsuario, int idEvaluacionOral, int idInscripcion,
            int configuracionId, String modelo, String voz, int duracionMax, String instruccion, float umbral,
            long inicio) {
        this.idSesion = idSesion;
        this.idUsuario = idUsuario;
        this.idEvaluacionOral = idEvaluacionOral;
        this.idInscripcion = idInscripcion;
        this.configuracionId = configuracionId;
        this.modelo = modelo;
        this.voz = voz;
        this.duracionMax = duracionMax;
        this.instruccion = instruccion;
        this.umbral = umbral;
        this.inicio = inicio > 0 ? inicio : System.currentTimeMillis();
    }

    public static SesionOralActiva registrar(SesionOralActiva nueva) {
        limpiarExpiradas();
        SesionOralActiva anterior = ACTIVAS.get(nueva.idSesion);
        if (anterior != null && anterior != nueva) {
            if (!anterior.cerrarSesion()) {
                throw new IllegalStateException(
                        "La sesion anterior tiene mensajes pendientes de guardar");
            }
        }
        ACTIVAS.put(nueva.idSesion, nueva);
        return nueva;
    }

    public static SesionOralActiva obtener(int idSesion) {
        return ACTIVAS.get(idSesion);
    }

    public static boolean cerrarSesion(int idSesion) {
        SesionOralActiva a = ACTIVAS.get(idSesion);
        return a == null || a.cerrarSesion();
    }

    public static void reintentarPersistencias() {
        for (SesionOralActiva a : ACTIVAS.values()) {
            a.reintentarPersistencia();
        }
    }

    public static void configurarScheduler(ScheduledExecutorService s) {
        scheduler = s;
    }

    public static void limpiarExpiradas() {
        long ahora = System.currentTimeMillis();
        for (SesionOralActiva a : ACTIVAS.values()) {
            a.reintentarPersistencia();
            if (a.cerrada) continue;
            boolean porDuracion = a.duracionMax > 0
                    && (ahora - a.inicio) > a.duracionMax * 1000L;
            boolean porInactividad = (ahora - a.ultimaActividad) > MAX_INACTIVIDAD_MS;
            if (porDuracion || porInactividad) {
                a.enviarNavegador("{\"tipo\":\"error\",\"mensaje\":\"La sesion de evaluacion expiro\"}");
                a.cerrarSesion();
            }
        }
    }

    private synchronized void programarCierre() {
        cancelarCierre();
        ScheduledExecutorService s = scheduler;
        if (s != null && duracionMax > 0) {
            long transcurrido = Math.max(0L, System.currentTimeMillis() - inicio);
            long restante = duracionMax - (transcurrido / 1000L);
            if (restante <= 0) {
                enviarNavegador("{\"tipo\":\"error\",\"mensaje\":\"Se alcanzo el tiempo maximo de la evaluacion\"}");
                cerrarSesion();
                return;
            }
            cierreProgramado = s.schedule(() -> {
                enviarNavegador("{\"tipo\":\"error\",\"mensaje\":\"Se alcanzo el tiempo maximo de la evaluacion\"}");
                cerrarSesion();
            }, restante, TimeUnit.SECONDS);
        }
    }

    private synchronized void cancelarCierre() {
        if (cierreProgramado != null) {
            cierreProgramado.cancel(false);
            cierreProgramado = null;
        }
    }

    public int getIdSesion() { return idSesion; }
    public int getIdUsuario() { return idUsuario; }
    public int getIdEvaluacionOral() { return idEvaluacionOral; }
    public int getIdInscripcion() { return idInscripcion; }
    public int getConfiguracionId() { return configuracionId; }
    public float getUmbral() { return umbral; }

    public synchronized void setNavegador(Navegador navegador) {
        this.navegador = navegador;
        programarCierre();
    }

    public synchronized void conectarGemini() throws Exception {
        ConfiguracionSistema cs = new ConfiguracionSistemaDAO().buscar();
        String apiKey = cs != null ? cs.apiKeyIAConfiguracionSistema : null;
        if (apiKey == null || apiKey.trim().isEmpty()) {
            throw new IllegalStateException("API key de IA no configurada");
        }
        // JAVA-005: la API key de larga duracion no se envia en la URL. Se
        // crea un token efimero de un solo uso y se envia en el header
        // Authorization, tal como documenta Gemini Live API.
        String tokenEfimero;
        try {
            tokenEfimero = crearTokenEfimero(apiKey);
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo autenticar con el servicio de IA ("
                    + e.getClass().getSimpleName() + ")");
        }
        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(10))
                    .build();
            gemini = client.newWebSocketBuilder()
                    .header("Authorization", "Token " + tokenEfimero)
                    .buildAsync(URI.create(GEMINI_WS), new GeminiListener())
                    .get(20, TimeUnit.SECONDS);
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo conectar con el servicio de IA ("
                    + e.getClass().getSimpleName() + ")");
        }

        String setup = "{\"setup\":{\"model\":\"models/" + ErrorUtil.escapar(modelo) + "\","
                + "\"generationConfig\":{\"responseModalities\":[\"AUDIO\"],"
                + "\"speechConfig\":{\"voiceConfig\":{\"prebuiltVoiceConfig\":{\"voiceName\":\""
                + ErrorUtil.escapar(voz) + "\"}}}},"
                + "\"systemInstruction\":{\"parts\":[{\"text\":\"" + ErrorUtil.escapar(instruccion) + "\"}]},"
                + "\"inputAudioTranscription\":{},\"outputAudioTranscription\":{}}}";
        gemini.sendText(setup, true);
    }

    /** Crea un token efimero de un solo uso para autenticar el WebSocket Live. */
    private static String crearTokenEfimero(String apiKey) throws Exception {
        Instant ahora = Instant.now();
        String cuerpo = "{\"uses\":1,\"expireTime\":\"" + ahora.plusSeconds(1800)
                + "\",\"newSessionExpireTime\":\"" + ahora.plusSeconds(60) + "\"}";
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://generativelanguage.googleapis.com/v1beta/auth_tokens"))
                .timeout(Duration.ofSeconds(20))
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", apiKey.trim())
                .POST(HttpRequest.BodyPublishers.ofString(cuerpo, StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException("auth_tokens respondio " + response.statusCode());
        }
        Matcher matcher = Pattern.compile("\"name\"\\s*:\\s*\"([^\"]+)\"")
                .matcher(response.body());
        if (!matcher.find()) {
            throw new IllegalStateException("auth_tokens no devolvio token");
        }
        return matcher.group(1);
    }

    public void recibirNavegador(String mensaje) {
        if (mensaje == null || mensaje.length() > 3_000_000) return;
        synchronized (this) {
            if (cerrada || finalizando) return;
            ultimaActividad = System.currentTimeMillis();
            if (duracionMax > 0 && System.currentTimeMillis() - inicio > duracionMax * 1000L) {
                enviarNavegador("{\"tipo\":\"error\",\"mensaje\":\"Se alcanzo el tiempo maximo de la evaluacion\"}");
                cerrarSesion();
                return;
            }
        }

        String tipo = extraerCampo(mensaje, "tipo");
        if ("audio".equals(tipo)) {
            String data = extraerCampo(mensaje, "data");
            if (data == null || data.isEmpty() || data.length() > 2_000_000) return;
            String mime = extraerCampo(mensaje, "mimeType");
            if (mime == null || mime.trim().isEmpty()) mime = "audio/pcm;rate=16000";
            enviarGemini("{\"realtimeInput\":{\"audio\":{\"data\":\""
                    + ErrorUtil.escapar(data) + "\",\"mimeType\":\""
                    + ErrorUtil.escapar(mime) + "\"}}}");
        } else if ("texto".equals(tipo)) {
            String texto = extraerCampo(mensaje, "texto");
            if (texto == null || texto.trim().isEmpty() || texto.length() > 4000) return;
            enviarGemini("{\"realtimeInput\":{\"text\":\"" + ErrorUtil.escapar(texto) + "\"}}");
        }
    }

    private synchronized void procesarGemini(String json) {
        if (json == null || json.trim().isEmpty()) return;
        ultimaActividad = System.currentTimeMillis();

        // El navegador recibe la copia visual, pero no puede alterar esta copia.
        enviarNavegador("{\"tipo\":\"gemini\",\"mensaje\":" + json + "}");

        if (json.contains("\"setupComplete\"")) {
            enviarNavegador("{\"tipo\":\"listo\"}");
        }
        String salida = extraerTextoTranscripcion(json, "outputTranscription");
        if (salida != null && !salida.isEmpty()) {
            agregarTranscripcion(RolMensaje.IA, salida);
        }
        String entrada = extraerTextoTranscripcion(json, "inputTranscription");
        if (entrada != null && !entrada.isEmpty()) {
            agregarTranscripcion(RolMensaje.USUARIO, entrada);
        }
        if (json.contains("\"turnComplete\":true") || json.contains("\"generationComplete\":true")) {
            cerrarTurno();
        }
    }

    private synchronized void agregarTranscripcion(RolMensaje rol, String texto) {
        if (texto == null || texto.trim().isEmpty()) return;
        Pendiente p = rol == RolMensaje.IA ? pendienteIA : pendienteUsuario;
        if (p == null) {
            p = new Pendiente(rol, "LIVE_PROXY");
            pendientes.add(p);
            if (rol == RolMensaje.IA) pendienteIA = p; else pendienteUsuario = p;
        }
        if (p.texto.length() < 20_000) {
            p.texto.append(texto);
        }
    }

    private synchronized void cerrarTurno() {
        pendienteUsuario = null;
        pendienteIA = null;
        flushMensajes();
    }

    /**
     * Guarda en la base los turnos pendientes. Es idempotente: si la
     * conexion falla, los pendientes se conservan para el siguiente intento.
     */
    public synchronized boolean flushMensajes() {
        if (pendientes.isEmpty()) return true;
        try (Connection conn = Conexion.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int orden = mensajeDAO.ultimoOrden(conn, idSesion) + 1;
                for (Pendiente p : pendientes) {
                    String texto = p.texto.toString().trim();
                    if (texto.isEmpty()) continue;
                    MensajeConversacion m = new MensajeConversacion();
                    m.ordenMensajeConversacion = orden++;
                    m.rolMensajeConversacion = p.rol;
                    m.textoMensajeConversacion = texto;
                    m.origenMensajeConversacion = p.origen;
                    m.estadoMensajeConversacion = "BORRADOR";
                    m.claveIdempotenciaMensaje = p.clave;
                    m.timestampMensajeConversacion = new Date();
                    if (!mensajeDAO.registrarMensajeConversacionIdempotente(conn, idSesion, m)) {
                        throw new SQLException("No se pudo guardar un mensaje de la sesion " + idSesion);
                    }
                }
                conn.commit();
                pendientes.clear();
                PersistenciaOralSpool.eliminar(idSesion);
                return true;
            } catch (SQLException ex) {
                conn.rollback();
                LogUtil.registrar(LOG, Level.SEVERE, "No se pudo guardar la transcripcion oral", ex);
                return false;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            LogUtil.registrar(LOG, Level.SEVERE, "No se pudo abrir la conexion para la transcripcion oral", ex);
            return false;
        }
    }

    private synchronized List<MensajeConversacion> pendientesComoMensajes() {
        List<MensajeConversacion> lista = new ArrayList<>();
        int orden = 1;
        for (Pendiente p : pendientes) {
            String texto = p.texto.toString().trim();
            if (texto.isEmpty()) continue;
            MensajeConversacion m = new MensajeConversacion();
            m.ordenMensajeConversacion = orden++;
            m.rolMensajeConversacion = p.rol;
            m.textoMensajeConversacion = texto;
            m.origenMensajeConversacion = p.origen;
            m.estadoMensajeConversacion = "BORRADOR";
            m.claveIdempotenciaMensaje = p.clave;
            m.timestampMensajeConversacion = new Date();
            lista.add(m);
        }
        return lista;
    }

    /** Flush final antes de calificar. Cierra la conexion con Gemini. */
    public synchronized boolean prepararFinalizacion() {
        finalizando = true;
        boolean ok = flushMensajes();
        try {
            if (gemini != null) {
                gemini.sendClose(WebSocket.NORMAL_CLOSURE, "Finalizando evaluacion");
            }
        } catch (Exception e) {
            LogUtil.registrar(LOG, Level.FINE, "No se pudo cerrar Gemini al finalizar", e);
        }
        return ok;
    }

    public synchronized void navegadorCerrado() {
        if (cerrada) return;
        cancelarCierre();
        boolean ok = flushMensajes();
        Navegador s = navegador;
        navegador = null;
        try {
            if (gemini != null) {
                gemini.sendClose(WebSocket.NORMAL_CLOSURE, "Navegador desconectado");
            }
        } catch (Exception e) {
            LogUtil.registrar(LOG, Level.FINE, "No se pudo cerrar Gemini tras desconexion", e);
        }
        // Si Gemini cerro la conexion, tambien se cierra el WebSocket del
        // navegador para que la interfaz active el modo texto de respaldo.
        try {
            if (s != null && s.estaAbierto()) {
                s.cerrar("Conexion con IA finalizada");
            }
        } catch (Exception e) {
            LogUtil.registrar(LOG, Level.FINE, "No se pudo cerrar el WebSocket del navegador", e);
        }
        if (ok) {
            pendientePersistencia = false;
            cerrada = true;
            ACTIVAS.remove(idSesion, this);
        } else {
            pendientePersistencia = true;
            PersistenciaOralSpool.guardar(idSesion, pendientesComoMensajes());
            LOG.log(Level.SEVERE, "Mensajes pendientes de la sesion oral {0}; se reintentara guardarlos",
                    idSesion);
        }
    }

    public synchronized void reintentarPersistencia() {
        if (!pendientePersistencia || cerrada) return;
        if (flushMensajes()) {
            pendientePersistencia = false;
            cerrada = true;
            PersistenciaOralSpool.eliminar(idSesion);
            ACTIVAS.remove(idSesion, this);
            LOG.log(Level.INFO, "Mensajes pendientes de la sesion oral {0} guardados", idSesion);
        }
    }

    public synchronized boolean cerrarSesion() {
        if (cerrada) return true;
        finalizando = true;
        cancelarCierre();
        boolean ok = flushMensajes();
        try {
            Navegador n = navegador;
            if (n != null && n.estaAbierto()) {
                n.cerrar("Evaluacion finalizada");
            }
        } catch (Exception e) {
            LogUtil.registrar(LOG, Level.FINE, "No se pudo cerrar el WebSocket del navegador", e);
        }
        try {
            if (gemini != null) {
                gemini.sendClose(WebSocket.NORMAL_CLOSURE, "Evaluacion finalizada");
            }
        } catch (Exception e) {
            LogUtil.registrar(LOG, Level.FINE, "No se pudo cerrar Gemini", e);
        }
        if (ok) {
            pendientePersistencia = false;
            cerrada = true;
            ACTIVAS.remove(idSesion, this);
        } else {
            pendientePersistencia = true;
            PersistenciaOralSpool.guardar(idSesion, pendientesComoMensajes());
            LOG.log(Level.SEVERE, "No se pudieron guardar los mensajes pendientes de la sesion oral {0}",
                    idSesion);
        }
        return ok;
    }

    private void enviarNavegador(String json) {
        try {
            Navegador n = navegador;
            if (n != null && n.estaAbierto()) {
                n.enviar(json);
            }
        } catch (Exception e) {
            LogUtil.registrar(LOG, Level.FINE, "No se pudo enviar mensaje al navegador", e);
        }
    }

    private void enviarGemini(String json) {
        try {
            WebSocket w = gemini;
            if (w != null && !cerrada) {
                w.sendText(json, true);
            }
        } catch (Exception e) {
            LogUtil.registrar(LOG, Level.SEVERE, "No se pudo enviar mensaje a Gemini", e);
        }
    }

    private final class GeminiListener implements WebSocket.Listener {
        @Override
        public void onOpen(WebSocket webSocket) {
            webSocket.request(1);
        }

        @Override
        public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
            bufferGemini.append(data);
            if (last) {
                String json = bufferGemini.toString();
                bufferGemini.setLength(0);
                procesarGemini(json);
            }
            webSocket.request(1);
            return null;
        }

        @Override
        public void onError(WebSocket webSocket, Throwable error) {
            LOG.log(Level.SEVERE, "Error en el WebSocket de Gemini", error);
            enviarNavegador("{\"tipo\":\"error\",\"mensaje\":\"Se perdio la conexion con la IA\"}");
            cerrarSesion();
        }

        @Override
        public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
            if (!cerrada) {
                enviarNavegador("{\"tipo\":\"error\",\"mensaje\":\"La sesion de IA finalizo\"}");
                navegadorCerrado();
            }
            return null;
        }
    }

    private static final class Pendiente {
        final RolMensaje rol;
        final String origen;
        final String clave = java.util.UUID.randomUUID().toString();
        final StringBuilder texto = new StringBuilder();

        Pendiente(RolMensaje rol, String origen) {
            this.rol = rol;
            this.origen = origen;
        }
    }

    private static String extraerCampo(String json, String campo) {
        int idx = json.indexOf("\"" + campo + "\"");
        if (idx < 0) return null;
        int colon = json.indexOf(':', idx + campo.length() + 2);
        if (colon < 0) return null;
        int i = colon + 1;
        while (i < json.length() && Character.isWhitespace(json.charAt(i))) i++;
        if (i >= json.length() || json.charAt(i) != '"') return null;
        return leerString(json, i + 1);
    }

    private static String extraerTextoTranscripcion(String json, String clave) {
        int idx = json.indexOf("\"" + clave + "\"");
        if (idx < 0) return null;
        int textIdx = json.indexOf("\"text\"", idx);
        if (textIdx < 0) return null;
        int colon = json.indexOf(':', textIdx + 6);
        if (colon < 0) return null;
        int i = colon + 1;
        while (i < json.length() && Character.isWhitespace(json.charAt(i))) i++;
        if (i >= json.length() || json.charAt(i) != '"') return null;
        return leerString(json, i + 1);
    }

    private static String leerString(String json, int inicio) {
        StringBuilder sb = new StringBuilder();
        for (int i = inicio; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '"') break;
            if (c == '\\' && i + 1 < json.length()) {
                char n = json.charAt(++i);
                switch (n) {
                    case 'n': sb.append('\n'); break;
                    case 'r': sb.append('\r'); break;
                    case 't': sb.append('\t'); break;
                    case 'b': sb.append('\b'); break;
                    case 'f': sb.append('\f'); break;
                    case '"': sb.append('"'); break;
                    case '\\': sb.append('\\'); break;
                    case '/': sb.append('/'); break;
                    case 'u':
                        if (i + 4 < json.length()) {
                            try {
                                sb.append((char) Integer.parseInt(json.substring(i + 1, i + 5), 16));
                                i += 4;
                            } catch (NumberFormatException e) {
                                // Se ignora la secuencia invalida.
                            }
                        }
                        break;
                    default: sb.append(n);
                }
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
