package proyectasaber.service;

import proyectasaber.config.ConfiguracionBD;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * Envio de correos de verificacion mediante Brevo (API HTTP).
 *
 * En produccion usa Brevo y nunca registra el enlace ni el token en el log.
 * En desarrollo no envia correo real: guarda el mensaje completo en
 * CATALINA_BASE/work/micursos-correos (o en el home del usuario) para poder
 * probar el flujo sin gastar correos. Ese archivo es local, no se publica y
 * solo se genera cuando correo.modo=desarrollo.
 */
public final class CorreoService {

    private static final DateTimeFormatter FORMATO =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS");

    private CorreoService() {
    }

    public static class ResultadoEnvio {
        public final boolean ok;
        public final String detalle;

        public ResultadoEnvio(boolean ok, String detalle) {
            this.ok = ok;
            this.detalle = detalle;
        }
    }

    public static ResultadoEnvio enviarVerificacionDocente(String destinatario, String nombre, String enlace) {
        String asunto = "Verifica tu correo - ProyectaSaber (Docente)";
        String texto = "Hola " + (nombre != null ? nombre : "") + ",\n\n"
                + "Gracias por registrarte como docente en ProyectaSaber.\n"
                + "Para continuar, verifica tu correo abriendo este enlace (valido 24 horas):\n"
                + enlace + "\n\n"
                + "Despues de verificar, un administrador debe aprobar tu cuenta "
                + "antes de que puedas iniciar sesion.\n\n"
                + "Si no solicitaste este registro, ignora este mensaje.";
        String html = "<p>Hola " + escapeHtml(nombre) + ",</p>"
                + "<p>Gracias por registrarte como docente en ProyectaSaber.</p>"
                + "<p><a href=\"" + escapeHtml(enlace) + "\">Verificar mi correo</a> "
                + "(valido 24 horas).</p>"
                + "<p>Despues de verificar, un administrador debe aprobar tu cuenta.</p>";
        return enviar(destinatario, asunto, texto, html);
    }

    /**
     * JAVA-01: verificacion de la nueva direccion cuando un usuario cambia
     * su correo. No incluye el texto de aprobacion de docente.
     */
    public static ResultadoEnvio enviarVerificacionCuenta(String destinatario,
            String nombre, String enlace) {
        String asunto = "Verifica tu nuevo correo - ProyectaSaber";
        String texto = "Hola " + (nombre != null ? nombre : "") + ",\n\n"
                + "Recibimos una solicitud para cambiar el correo de tu cuenta.\n"
                + "Para confirmar la nueva direccion, abre este enlace (valido 24 horas):\n"
                + enlace + "\n\n"
                + "Si no solicitaste este cambio, ignora este mensaje y tu cuenta "
                + "seguira usando el correo anterior.\n";
        String html = "<p>Hola " + escapeHtml(nombre) + ",</p>"
                + "<p>Recibimos una solicitud para cambiar el correo de tu cuenta.</p>"
                + "<p><a href=\"" + escapeHtml(enlace) + "\">Verificar mi nuevo correo</a> "
                + "(valido 24 horas).</p>"
                + "<p>Si no solicitaste este cambio, ignora este mensaje.</p>";
        return enviar(destinatario, asunto, texto, html);
    }

    /**
     * Codigo de 6 digitos para restablecer la contrasena. El codigo no se
     * registra en el log ni se devuelve al cliente.
     */
    public static ResultadoEnvio enviarCodigoRecuperacion(String destinatario,
            String nombre, String codigo, int minutosVigencia) {
        String asunto = "Codigo para restablecer tu contrasena - ProyectaSaber";
        String texto = "Hola " + (nombre != null ? nombre : "") + ",\n\n"
                + "Recibimos una solicitud para restablecer la contrasena de tu cuenta.\n"
                + "Tu codigo de verificacion es: " + codigo + "\n"
                + "El codigo es valido por " + minutosVigencia + " minutos.\n\n"
                + "Si no solicitaste este cambio, ignora este mensaje. "
                + "Tu contrasena actual sigue funcionando.\n";
        String html = "<p>Hola " + escapeHtml(nombre) + ",</p>"
                + "<p>Recibimos una solicitud para restablecer la contrasena de tu cuenta.</p>"
                + "<p style=\"font-size:28px;font-weight:bold;letter-spacing:6px;"
                + "margin:20px 0;\">" + escapeHtml(codigo) + "</p>"
                + "<p>El codigo es valido por " + minutosVigencia + " minutos.</p>"
                + "<p>Si no solicitaste este cambio, ignora este mensaje. "
                + "Tu contrasena actual sigue funcionando.</p>";
        return enviar(destinatario, asunto, texto, html);
    }

    public static ResultadoEnvio enviar(String destinatario, String asunto, String texto, String html) {
        return enviar(ConfiguracionBD.getCorreoModo(),
                ConfiguracionBD.getBrevoApiKeyFlexible(),
                ConfiguracionBD.getCorreoFrom(),
                destinatario, asunto, texto, html);
    }

    /**
     * Prueba manual de configuracion de correo. Usa los valores recibidos
     * sin alterar la configuracion.
     */
    public static ResultadoEnvio probar(String modo, String apiKey, String remitente,
            String destinatario) {
        String asunto = "Prueba de correo - ProyectaSaber";
        String texto = "Este es un correo de prueba de ProyectaSaber.\n\n"
                + "Si lo recibes, el envio de correos esta configurado correctamente.";
        String html = "<p>Este es un correo de prueba de ProyectaSaber.</p>"
                + "<p>Si lo recibes, el envio de correos esta configurado correctamente.</p>";
        return enviar(modo, apiKey, remitente, destinatario, asunto, texto, html);
    }

    private static ResultadoEnvio enviar(String modo, String apiKey, String remitente,
            String destinatario, String asunto, String texto, String html) {
        if (destinatario == null || destinatario.trim().isEmpty()) {
            return new ResultadoEnvio(false, "Destinatario vacio");
        }
        if (!"produccion".equalsIgnoreCase(modo == null ? "" : modo.trim())) {
            return guardarEnDesarrollo(destinatario, remitente, asunto, texto);
        }
        if (apiKey == null || apiKey.trim().isEmpty()) {
            // No se imprime la clave ni el enlace.
            return new ResultadoEnvio(false,
                    "Correo no configurado. El administrador debe configurar el servicio de correo.");
        }
        if (remitente == null || remitente.trim().isEmpty()) {
            return new ResultadoEnvio(false,
                    "Remitente no configurado. Indique un remitente verificado en Brevo.");
        }

        try {
            String cuerpo = "{\"sender\":{\"email\":\"" + escapeJson(remitente.trim()) + "\"},"
                    + "\"to\":[{\"email\":\"" + escapeJson(destinatario.trim()) + "\"}],"
                    + "\"subject\":\"" + escapeJson(asunto) + "\","
                    + "\"textContent\":\"" + escapeJson(texto) + "\","
                    + "\"htmlContent\":\"" + escapeJson(html) + "\"}";
            HttpClient cliente = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(15))
                    .build();
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.brevo.com/v3/smtp/email"))
                    .timeout(Duration.ofSeconds(20))
                    .header("accept", "application/json")
                    .header("content-type", "application/json")
                    .header("api-key", apiKey.trim())
                    .POST(HttpRequest.BodyPublishers.ofString(cuerpo))
                    .build();
            HttpResponse<String> res = cliente.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() >= 200 && res.statusCode() < 300) {
                return new ResultadoEnvio(true, "Correo enviado");
            }
            System.err.println("[CorreoService] Brevo respondio " + res.statusCode());
            return new ResultadoEnvio(false, "Brevo respondio " + res.statusCode());
        } catch (Exception e) {
            System.err.println("[CorreoService] Error de red al enviar correo: "
                    + e.getClass().getSimpleName());
            return new ResultadoEnvio(false, "No se pudo enviar el correo");
        }
    }

    /**
     * En desarrollo no se envia correo real. Se guarda el texto completo en un
     * archivo local para poder abrir el enlace de verificacion. No se registra
     * el token ni el enlace en el log; solo la ruta del archivo.
     */
    private static ResultadoEnvio guardarEnDesarrollo(String destinatario, String remitente,
            String asunto, String texto) {
        try {
            Path dir = directorioDesarrollo();
            Files.createDirectories(dir);
            String seguro = destinatario == null ? "sin-destinatario"
                    : destinatario.trim().replaceAll("[^A-Za-z0-9._@-]", "_");
            if (seguro.length() > 80) seguro = seguro.substring(0, 80);
            String marca = LocalDateTime.now().format(FORMATO) + "-"
                    + UUID.randomUUID().toString().substring(0, 8);
            Path archivo = dir.resolve(marca + "-" + seguro + ".txt");
            StringBuilder sb = new StringBuilder();
            sb.append("Para: ").append(destinatario).append('\n');
            if (remitente != null && !remitente.trim().isEmpty()) {
                sb.append("De: ").append(remitente.trim()).append('\n');
            }
            sb.append("Asunto: ").append(asunto == null ? "" : asunto).append('\n');
            sb.append("Fecha: ").append(LocalDateTime.now()).append("\n\n");
            sb.append(texto == null ? "" : texto).append('\n');
            Files.writeString(archivo, sb.toString(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
            System.out.println("[CorreoService] Correo de desarrollo guardado en "
                    + archivo.toAbsolutePath());
            return new ResultadoEnvio(true, "Correo guardado en " + archivo.toAbsolutePath());
        } catch (Exception e) {
            System.err.println("[CorreoService] No se pudo guardar el correo de desarrollo: "
                    + e.getClass().getSimpleName());
            return new ResultadoEnvio(false, "No se pudo guardar el correo de desarrollo");
        }
    }

    private static Path directorioDesarrollo() {
        String base = System.getProperty("catalina.base");
        if (base != null && !base.trim().isEmpty()) {
            return Paths.get(base.trim(), "work", "micursos-correos");
        }
        String home = System.getProperty("user.home");
        if (home != null && !home.trim().isEmpty()) {
            return Paths.get(home.trim(), ".micuros", "correos-dev");
        }
        return Paths.get(System.getProperty("java.io.tmpdir", "."), "micursos-correos");
    }

    private static String escapeJson(String s) {
        return proyectasaber.domain.JsonUtil.escape(s);
    }

    private static String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
