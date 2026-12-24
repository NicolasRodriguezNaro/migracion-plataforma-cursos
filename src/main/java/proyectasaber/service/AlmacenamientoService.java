package proyectasaber.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Almacenamiento fisico de los recursos de cursos (PDF) servidos bajo /uploads.
 *
 * Equivale a los metodos de archivos de CursoServlet/ArchivoServlet. El
 * directorio se resuelve asi: -Dmicursos.uploads.dir, propiedad
 * micursos.uploads.dir, variable MICURSOS_UPLOADS_DIR o ./uploads.
 */
@Service
public class AlmacenamientoService {

    // Unica extension permitida para los recursos de los cursos.
    private static final Set<String> EXTENSIONES_PERMITIDAS = Collections.singleton("pdf");

    private final File directorio;

    public AlmacenamientoService(@Value("${micursos.uploads.dir:}") String configurado) {
        String dir = System.getProperty("micursos.uploads.dir");
        if (dir == null || dir.trim().isEmpty()) dir = configurado;
        if (dir == null || dir.trim().isEmpty()) dir = System.getenv("MICURSOS_UPLOADS_DIR");
        if (dir == null || dir.trim().isEmpty()) dir = "uploads";
        this.directorio = new File(dir.trim()).getAbsoluteFile();
    }

    /** Directorio base donde viven los archivos subidos. */
    public File directorio() {
        return directorio;
    }

    /** Nombre original del archivo (sin rutas), a partir del MultpartFile. */
    public String obtenerNombreArchivo(MultipartFile part) {
        if (part == null) return "archivo";
        String nombre = part.getOriginalFilename();
        if (nombre == null) return "archivo";
        int slash = Math.max(nombre.lastIndexOf('/'), nombre.lastIndexOf('\\'));
        if (slash >= 0) nombre = nombre.substring(slash + 1);
        return nombre.isEmpty() ? "archivo" : nombre;
    }

    /**
     * Crea un archivo nuevo de forma exclusiva. Files.createFile falla con
     * FileAlreadyExistsException si otro proceso gano la carrera, en lugar de
     * reutilizar una ruta comprobada con exists().
     */
    public File crearArchivoUnico(File dir, String nombreOriginal) throws IOException {
        if (dir == null) throw new IOException("Directorio de uploads no disponible");
        if (!dir.isDirectory() && !dir.mkdirs() && !dir.isDirectory()) {
            throw new IOException("No se pudo crear el directorio de uploads");
        }
        String nombre = sanitizarNombre(nombreOriginal);
        int punto = nombre.lastIndexOf('.');
        String base = punto >= 0 ? nombre.substring(0, punto) : nombre;
        String ext = punto >= 0 ? nombre.substring(punto) : "";
        if (base.isEmpty()) base = "archivo";
        if (base.length() > 80) base = base.substring(0, 80);
        if (ext.length() > 10) ext = "";
        for (int intento = 0; intento < 5; intento++) {
            String candidato = base + "_"
                    + UUID.randomUUID().toString().replace("-", "").substring(0, 16) + ext;
            Path destino = dir.toPath().resolve(candidato);
            try {
                Files.createFile(destino);
                return destino.toFile();
            } catch (FileAlreadyExistsException e) {
                // Otro proceso uso el mismo nombre: se reintenta con otro UUID.
            }
        }
        throw new IOException("No se pudo generar un nombre unico");
    }

    public void guardarPartEnArchivo(MultipartFile part, File destino) throws IOException {
        try (InputStream in = part.getInputStream();
             OutputStream out = Files.newOutputStream(destino.toPath(),
                     StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING)) {
            byte[] buffer = new byte[8192];
            int leidos;
            while ((leidos = in.read(buffer)) != -1) out.write(buffer, 0, leidos);
        }
    }

    public void borrarArchivoSilencioso(File archivo) {
        if (archivo == null) return;
        try { Files.deleteIfExists(archivo.toPath()); } catch (Exception e) { }
    }

    public void limpiarArchivos(List<File> archivos) {
        if (archivos == null) return;
        for (File f : archivos) borrarArchivoSilencioso(f);
    }

    private String sanitizarNombre(String nombre) {
        if (nombre == null || nombre.trim().isEmpty()) return "archivo";
        String limpio = nombre.replace("\\", "_").replace("/", "_").replace("..", "_");
        limpio = limpio.replaceAll("[^a-zA-Z0-9._\\- ]", "_");
        return limpio.trim().isEmpty() ? "archivo" : limpio;
    }

    public boolean extensionPermitida(String nombreArchivo) {
        if (nombreArchivo == null) return false;
        int punto = nombreArchivo.lastIndexOf('.');
        if (punto < 0 || punto == nombreArchivo.length() - 1) return false;
        String ext = nombreArchivo.substring(punto + 1).toLowerCase();
        return EXTENSIONES_PERMITIDAS.contains(ext);
    }

    public String mensajePdfInvalido(String nombreArchivo) {
        String detalle = (nombreArchivo == null || nombreArchivo.trim().isEmpty())
                ? "" : " (" + nombreArchivo + ")";
        return "Formato no permitido. Solo se pueden subir archivos PDF" + detalle + ".";
    }

    public String mensajePdfNoSeguro(String nombreArchivo) {
        String detalle = (nombreArchivo == null || nombreArchivo.trim().isEmpty())
                ? "" : " (" + nombreArchivo + ")";
        return "El archivo PDF no es valido o contiene contenido activo no permitido" + detalle + ".";
    }

    /** Borra el archivo fisico asociado a una URL interna /MiCurosSof/uploads/... */
    public void borrarFisico(String url) {
        if (url == null || !url.startsWith("/MiCurosSof/uploads/")) return;
        try {
            String nombre = url.substring("/MiCurosSof/uploads/".length());
            int q = nombre.indexOf('?');
            if (q >= 0) nombre = nombre.substring(0, q);
            if (nombre.contains("..") || nombre.contains("/") || nombre.contains("\\")) return;
            File f = new File(directorio, nombre);
            if (f.isFile()) f.delete();
        } catch (Exception e) { }
    }

    /** Solo HTTPS externo (sin credenciales embebidas) o rutas internas /MiCurosSof/. */
    public boolean urlRecursoPermitida(String u) {
        if (u == null || u.isEmpty()) return false;
        if (u.startsWith("/MiCurosSof/")) {
            return !u.contains("..") && !u.contains("\\") && !u.startsWith("//");
        }
        try {
            URI uri = new URI(u);
            return "https".equalsIgnoreCase(uri.getScheme())
                    && uri.getHost() != null
                    && !uri.getHost().isEmpty()
                    && uri.getUserInfo() == null;
        } catch (Exception e) {
            return false;
        }
    }

    public int parseIntSafe(String valor) {
        if (valor == null || valor.isEmpty()) return 0;
        try { return Integer.parseInt(valor); } catch (NumberFormatException e) { return 0; }
    }

    public String nombreArchivo(String url) {
        if (url == null || url.isEmpty()) return "Recurso";
        String limpia = url;
        int q = limpia.indexOf('?');
        if (q >= 0) limpia = limpia.substring(0, q);
        int slash = limpia.lastIndexOf('/');
        String nombre = slash >= 0 ? limpia.substring(slash + 1) : limpia;
        return nombre.isEmpty() ? "Recurso" : nombre;
    }
}
