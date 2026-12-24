package proyectasaber.controller;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriUtils;
import proyectasaber.security.SesionCookie;
import proyectasaber.service.ArchivoService;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * Archivos subidos (/uploads/*). Equivalente REST de ArchivoServlet.
 * Los enlaces firmados estan ligados a un usuario y exigen la cookie de
 * sesion (o file_token / X-Token-Sesion como compatibilidad).
 */
@RestController
public class ArchivoController {

    private final ArchivoService archivoService;

    public ArchivoController(ArchivoService archivoService) {
        this.archivoService = archivoService;
    }

    @GetMapping("/uploads/**")
    public void descargar(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (!path.startsWith("/uploads/")) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        String nombre = UriUtils.decode(path.substring("/uploads/".length()), StandardCharsets.UTF_8);
        if (nombre.isEmpty()) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        if (nombre.contains("..") || nombre.contains("/") || nombre.contains("\\")) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        String exp = request.getParameter("exp");
        String usuario = request.getParameter("usuario");
        String firma = request.getParameter("firma");

        // La cookie de sesion principal cubre /uploads. Se mantiene file_token
        // como compatibilidad temporal con enlaces emitidos antes del cambio.
        String tokenArchivo = SesionCookie.leer(request);
        if (tokenArchivo == null || tokenArchivo.trim().isEmpty()) {
            if (request.getCookies() != null) {
                for (Cookie c : request.getCookies()) {
                    if ("file_token".equals(c.getName())) {
                        tokenArchivo = c.getValue();
                        break;
                    }
                }
            }
        }
        if (tokenArchivo == null || tokenArchivo.trim().isEmpty()) {
            // Compatibilidad: el header tambien se acepta para descargas via fetch.
            tokenArchivo = request.getHeader("X-Token-Sesion");
        }

        ArchivoService.Resultado res = archivoService.resolver(nombre, exp, usuario, firma, tokenArchivo);
        if (res.status() != 200 || res.archivo() == null) {
            response.sendError(res.status());
            return;
        }
        File archivo = res.archivo();
        String mime = archivoService.mimeSeguro(archivo.getName());
        response.setContentType(mime);
        response.setContentLengthLong(archivo.length());
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("Content-Disposition", "inline; filename=\"" + archivo.getName() + "\"");

        try (InputStream in = new FileInputStream(archivo);
             OutputStream out = response.getOutputStream()) {
            byte[] buffer = new byte[8192];
            int leidos;
            while ((leidos = in.read(buffer)) != -1) {
                out.write(buffer, 0, leidos);
            }
        }
    }
}
