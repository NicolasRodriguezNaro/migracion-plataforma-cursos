package proyectasaber.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import proyectasaber.util.ErrorUtil;
import proyectasaber.util.LogUtil;

import java.io.IOException;
import java.util.logging.Logger;

/**
 * Manejo centralizado de errores para los controladores REST.
 * Mantiene el formato {"error":"..."} y el estado HTTP que usaba ErrorUtil
 * en la version con servlets.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger LOG = Logger.getLogger(GlobalExceptionHandler.class.getName());
    private static final MediaType JSON_UTF8 = MediaType.valueOf("application/json;charset=UTF-8");

    @ExceptionHandler({NoResourceFoundException.class, NoHandlerFoundException.class})
    public void noEncontrado(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (path.startsWith("/api/")) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().print("{\"error\":\"" + ErrorUtil.escapar("Recurso no encontrado") + "\"}");
        } else {
            // Paginas y recursos estaticos: el contenedor aplica /404.html
            // (ErrorPagesConfig), igual que hacia web.xml en Tomcat.
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<String> metodoNoPermitido(HttpRequestMethodNotSupportedException e) {
        return ResponseEntity.status(405).contentType(JSON_UTF8)
                .body("{\"error\":\"" + ErrorUtil.escapar("Metodo no permitido") + "\"}");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<String> manejar(Exception e) {
        String mensaje = "No se pudo procesar la solicitud";
        int estado = ErrorUtil.estadoPara(e);
        if (estado >= 500) {
            LogUtil.error(LOG, "Error no controlado en la API", e);
        }
        return ResponseEntity.status(estado).contentType(JSON_UTF8)
                .body("{\"error\":\"" + ErrorUtil.escapar(mensaje) + "\"}");
    }
}
