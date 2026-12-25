package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.domain.FirmaUrlUtil;
import proyectasaber.domain.Sesion;
import proyectasaber.domain.Usuario;

import java.io.File;

/**
 * Resolucion y autorizacion de archivos servidos bajo /uploads.
 *
 * Los enlaces firmados estan ligados a un usuario y exigen una sesion activa
 * de esa misma identidad (cookie principal, file_token de compatibilidad o
 * cabecera X-Token-Sesion).
 */
@Service
public class ArchivoService {

    private final SesionService sesionService;
    private final UsuarioJpaService usuarioJpaService;
    private final AlmacenamientoService almacenamiento;

    public ArchivoService(AlmacenamientoService almacenamiento, SesionService sesionService,
                          UsuarioJpaService usuarioJpaService) {
        this.almacenamiento = almacenamiento;
        this.sesionService = sesionService;
        this.usuarioJpaService = usuarioJpaService;
    }

    /** Resultado: 200 con archivo, o el estado HTTP de rechazo. */
    public record Resultado(int status, File archivo) {
    }

    public Resultado resolver(String nombre, String exp, String usuario, String firma, String tokenArchivo) {
        if (usuario == null) usuario = "0";
        if (!FirmaUrlUtil.validar(nombre, exp, usuario, firma)) {
            return new Resultado(403, null);
        }
        int uid;
        try { uid = Integer.parseInt(usuario); } catch (NumberFormatException e) {
            return new Resultado(403, null);
        }
        if (tokenArchivo == null || tokenArchivo.trim().isEmpty()) {
            return new Resultado(401, null);
        }
        Sesion sesion = sesionService.buscarPorToken(tokenArchivo.trim());
        if (sesion == null || sesion.fechaExpiracionSesion == null
                || sesion.fechaExpiracionSesion.before(new java.util.Date())
                || sesion.idUsuario != uid) {
            return new Resultado(403, null);
        }
        Usuario u = usuarioJpaService.buscarPorId(uid);
        if (u == null || !u.activoUsuario) {
            return new Resultado(403, null);
        }
        File archivo = new File(almacenamiento.directorio(), nombre);
        if (!archivo.exists() || !archivo.isFile()) {
            return new Resultado(404, null);
        }
        return new Resultado(200, archivo);
    }

    /** Tipo MIME seguro: solo los formatos permitidos en la subida. */
    public String mimeSeguro(String nombre) {
        String n = nombre.toLowerCase();
        if (n.endsWith(".pdf")) return "application/pdf";
        if (n.endsWith(".mp4")) return "video/mp4";
        if (n.endsWith(".webm")) return "video/webm";
        if (n.endsWith(".mp3")) return "audio/mpeg";
        if (n.endsWith(".wav")) return "audio/wav";
        if (n.endsWith(".ogg")) return "audio/ogg";
        if (n.endsWith(".m4a")) return "audio/mp4";
        if (n.endsWith(".jpg") || n.endsWith(".jpeg")) return "image/jpeg";
        if (n.endsWith(".png")) return "image/png";
        if (n.endsWith(".gif")) return "image/gif";
        if (n.endsWith(".webp")) return "image/webp";
        return "application/octet-stream";
    }
}
