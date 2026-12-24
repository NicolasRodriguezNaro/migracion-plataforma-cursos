package proyectasaber.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import proyectasaber.domain.JsonWriter;
import proyectasaber.service.FinanzasService;
import proyectasaber.service.FinanzasService.ErrorFirma;
import proyectasaber.service.FinanzasService.ErrorNegocio;
import proyectasaber.service.FinanzasService.ErrorTransitorio;
import proyectasaber.util.LogUtil;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Endpoint publico para eventos de Wompi. Se autentica con el checksum
 * SHA-256 del evento (eventsSecret) y luego confirma la transaccion de forma
 * autoritativa contra la API de Wompi con la llave privada.
 * Equivalente REST de WompiWebhookServlet (/api/webhooks/wompi).
 */
@RestController
@RequestMapping("/api/webhooks/wompi")
public class WompiWebhookController {

    private static final Logger LOG = Logger.getLogger(WompiWebhookController.class.getName());
    private static final int MAX_BYTES = 65536;
    private static final MediaType JSON_UTF8 = MediaType.valueOf("application/json;charset=UTF-8");

    private final FinanzasService finanzas;

    public WompiWebhookController(FinanzasService finanzas) {
        this.finanzas = finanzas;
    }

    @GetMapping
    public ResponseEntity<String> obtener() {
        return responder(405, mapa("error", "Metodo no permitido"));
    }

    @PostMapping
    public ResponseEntity<String> recibir(HttpServletRequest request) {
        String cuerpo;
        try {
            cuerpo = leerLimitado(request);
        } catch (IllegalArgumentException e) {
            return responder(413, mapa("error", "Payload demasiado grande"));
        } catch (IOException e) {
            LogUtil.error(LOG, "WompiWebhookController.leer", e);
            return responder(500, mapa("error", "No se pudo procesar el evento"));
        }
        if (cuerpo == null || cuerpo.trim().isEmpty()) {
            return responder(400, mapa("error", "Cuerpo requerido"));
        }
        try {
            Map<String, Object> resultado = finanzas.procesarWebhookWompi(cuerpo);
            return responder(200, resultado);
        } catch (ErrorFirma e) {
            LOG.warning("Webhook Wompi rechazado: firma no valida");
            return responder(401, mapa("error", "Firma no valida"));
        } catch (ErrorNegocio e) {
            return responder(400, mapa("error", e.getMessage()));
        } catch (ErrorTransitorio e) {
            LOG.warning("Webhook Wompi reintentable: " + e.getMessage());
            return responder(500, mapa("error", "No se pudo procesar el evento; reintentar"));
        } catch (Exception e) {
            LogUtil.error(LOG, "WompiWebhookController.doPost", e);
            return responder(500, mapa("error", "No se pudo procesar el evento"));
        }
    }

    private String leerLimitado(HttpServletRequest request) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (Reader r = new InputStreamReader(request.getInputStream(), StandardCharsets.UTF_8)) {
            char[] buf = new char[2048];
            int n;
            int total = 0;
            while ((n = r.read(buf)) >= 0) {
                total += n;
                if (total > MAX_BYTES) throw new IllegalArgumentException("Payload grande");
                sb.append(buf, 0, n);
            }
        }
        return sb.toString();
    }

    private static Map<String, Object> mapa(Object... pares) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i + 1 < pares.length; i += 2) m.put(String.valueOf(pares[i]), pares[i + 1]);
        return m;
    }

    private static ResponseEntity<String> responder(int status, Object body) {
        return ResponseEntity.status(status).contentType(JSON_UTF8).body(JsonWriter.toJson(body));
    }
}
