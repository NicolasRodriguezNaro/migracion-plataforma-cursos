package proyectasaber.util;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.logging.Logger;

/**
 * Respuestas de error uniformes para la API.
 * El detalle tecnico de la excepcion queda en el log del servidor y nunca
 * se envia al navegador.
 */
public final class ErrorUtil {

    private static final Logger LOG = Logger.getLogger("MiCurosSof");

    private ErrorUtil() {
    }

    public static void responder(HttpServletResponse response, Exception e, String mensajePublico)
            throws IOException {
        responder(response, e, mensajePublico, esErrorDeEntrada(e) ? 400 : 500);
    }

    /** Estado HTTP que corresponde a una excepcion de la API. */
    public static int estadoPara(Exception e) {
        return esErrorDeEntrada(e) ? 400 : 500;
    }

    /** Deja la excepcion en el log del servidor sin exponer el detalle al cliente. */
    public static void registrar(Exception e, String mensajePublico) {
        if (e != null) {
            LogUtil.error(LOG, "Error en la API: " + mensajePublico, e);
        }
    }

    public static void responder(HttpServletResponse response, Exception e, String mensajePublico, int estado)
            throws IOException {
        registrar(e, mensajePublico);
        if (!response.isCommitted()) {
            int actual = response.getStatus();
            if (actual < 400) {
                response.setStatus(estado);
            }
            response.setContentType("application/json;charset=UTF-8");
        }
        response.getWriter().print("{\"error\":\"" + escapar(mensajePublico) + "\"}");
    }

    public static String escapar(String texto) {
        if (texto == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(texto.length() + 16);
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.toString();
    }

    private static boolean esErrorDeEntrada(Exception e) {
        return e instanceof NumberFormatException
                || e instanceof IllegalArgumentException
                || e instanceof java.time.format.DateTimeParseException;
    }
}
