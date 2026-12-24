package proyectasaber.service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import proyectasaber.repository.jdbc.ServicioPagosWompiDAO;

public class ServicioPagosWompi {

    private static final Pattern PATRON_TX_ID =
            Pattern.compile("^[A-Za-z0-9_-]{4,80}$");
    private static final Pattern PATRON_REFERENCIA =
            Pattern.compile("^[A-Za-z0-9_.-]{4,100}$");

    private int idServicioPagosWompi;
    public String proveedorServicioPagosWompi = "WOMPI";
    public String urlBaseServicioPagosWompi = "";
    public String publicKey = "";
    public String privateKey = "";
    public String integritySecret = "";
    public String eventsSecret = "";
    public boolean activo = true;

    public ServicioPagosWompi() {
        recargarConfiguracion();
    }

    private ServicioPagosWompi(boolean cargar) {
        if (cargar) recargarConfiguracion();
    }

    /** Instancia sin cargar de BD (la usa el DAO al mapear filas). */
    public static ServicioPagosWompi vacio() {
        return new ServicioPagosWompi(false);
    }

    /** Recarga las claves desde la BD; se llama al guardar la configuracion. */
    public final void recargarConfiguracion() {
        try {
            ServicioPagosWompi cfg = new ServicioPagosWompiDAO().buscar();
            if (cfg != null) {
                this.idServicioPagosWompi = cfg.idServicioPagosWompi;
                this.proveedorServicioPagosWompi = cfg.proveedorServicioPagosWompi;
                this.urlBaseServicioPagosWompi = cfg.urlBaseServicioPagosWompi;
                this.publicKey = cfg.publicKey;
                this.privateKey = cfg.privateKey;
                this.integritySecret = cfg.integritySecret;
                this.eventsSecret = cfg.eventsSecret;
                this.activo = cfg.activo;
            }
        } catch (Exception e) {
            System.err.println("No se pudo cargar la configuracion de Wompi: " + e.getMessage());
        }
        String base = urlBaseParaPublicKey(publicKey);
        if (!base.isEmpty()) {
            this.urlBaseServicioPagosWompi = base;
        }
    }

    public static String urlBaseParaPublicKey(String publicKey) {
        if (publicKey == null) return "";
        String p = publicKey.trim();
        if (p.startsWith("pub_prod_")) return "https://production.wompi.co/v1";
        if (p.startsWith("pub_test_")) return "https://sandbox.wompi.co/v1";
        return "";
    }

    public static String entornoParaPublicKey(String publicKey) {
        String base = urlBaseParaPublicKey(publicKey);
        if (base.contains("production")) return "PRODUCCION";
        if (base.contains("sandbox")) return "SANDBOX";
        return "DESCONOCIDO";
    }

    public boolean estaConfigurado() {
        return activo
                && publicKey != null && !publicKey.trim().isEmpty()
                && privateKey != null && !privateKey.trim().isEmpty()
                && integritySecret != null && !integritySecret.trim().isEmpty()
                && !urlBaseServicioPagosWompi.isEmpty();
    }

    public int getIdServicioPagosWompi() { return idServicioPagosWompi; }
    public void setIdServicioPagosWompi(int id) { this.idServicioPagosWompi = id; }

    public String getPublicKey() { return publicKey; }

    // Firma de integridad: SHA256(referencia + amountInCents + "COP" + integritySecret)
    public String generarFirma(String referencia, int amountInCents) {
        try {
            if (integritySecret == null || integritySecret.trim().isEmpty()) return "";
            String payload = referencia + String.valueOf(amountInCents) + "COP" + integritySecret;
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(payload.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                String h = Integer.toHexString(0xff & b);
                if (h.length() == 1) hex.append('0');
                hex.append(h);
            }
            return hex.toString();
        } catch (Exception e) {
            System.err.println("Error generando firma Wompi: " + e.getMessage());
            return "";
        }
    }

    public static boolean esTransaccionIdValido(String transactionId) {
        return transactionId != null
                && PATRON_TX_ID.matcher(transactionId.trim()).matches();
    }

    public static boolean esReferenciaValida(String referencia) {
        return referencia != null
                && PATRON_REFERENCIA.matcher(referencia.trim()).matches();
    }

    public String crearPreferenciaServicioPagosWompi(String referencia, int amountInCents, String descripcion) {
        if (!estaConfigurado()) {
            return "{\"error\":\"Wompi no esta configurado. Completa las credenciales en Configuracion.\"}";
        }
        if (!esReferenciaValida(referencia)) {
            return "{\"error\":\"Referencia de pago no valida\"}";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("{\"referencia\":\"").append(escape(referencia)).append("\"");
        sb.append(",\"monto\":").append(amountInCents);
        sb.append(",\"moneda\":\"COP\"");
        sb.append(",\"descripcion\":\"").append(escape(descripcion != null ? descripcion : "Suscripcion ProyectaSaber")).append("\"");
        sb.append(",\"firma\":\"").append(generarFirma(referencia, amountInCents)).append("\"");
        sb.append(",\"publicKey\":\"").append(escape(publicKey)).append("\"");
        sb.append(",\"entorno\":\"").append(entornoParaPublicKey(publicKey)).append("\"}");
        return sb.toString();
    }

    public TransaccionWompi consultarTransaccion(String transactionId) {
        if (!estaConfigurado() || !esTransaccionIdValido(transactionId)) return null;
        String id = transactionId.trim();
        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(java.time.Duration.ofSeconds(10)).build();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(urlBaseServicioPagosWompi + "/transactions/"
                            + URLEncoder.encode(id, StandardCharsets.UTF_8)))
                    .header("Authorization", "Bearer " + privateKey)
                    .timeout(java.time.Duration.ofSeconds(15))
                    .GET()
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                System.err.println("Wompi consulta " + response.statusCode() + ": " + response.body());
                return null;
            }
            return TransaccionWompi.parse(response.body());
        } catch (Exception e) {
            System.err.println("Error consultando transaccion Wompi: " + e.getMessage());
            return null;
        }
    }

    private String escape(String s) {
        return proyectasaber.domain.JsonUtil.escape(s);
    }

    public static class TransaccionWompi {
        public String id;
        public String status;
        public long amountInCents;
        public String reference;
        public String customerEmail;
        public String paymentMethodType;

        public static TransaccionWompi parse(String json) {
            TransaccionWompi t = new TransaccionWompi();
            t.id = extraer(json, "\"id\":\"([^\"]+)\"");
            t.status = extraer(json, "\"status\":\"([^\"]+)\"");
            t.reference = extraer(json, "\"reference\":\"([^\"]+)\"");
            t.customerEmail = extraer(json, "\"customer_email\":\"([^\"]*)\"");
            t.paymentMethodType = extraer(json, "\"payment_method\":\\{\\s*\"type\":\"([^\"]+)\"");
            String amount = extraer(json, "\"amount_in_cents\":(\\d+)");
            try { t.amountInCents = amount != null ? Long.parseLong(amount) : 0L; }
            catch (Exception e) { t.amountInCents = 0L; }
            return t;
        }

        private static String extraer(String json, String regex) {
            try {
                Matcher m = Pattern.compile(regex).matcher(json);
                if (m.find()) return m.group(1);
            } catch (Exception e) { }
            return null;
        }
    }
}
