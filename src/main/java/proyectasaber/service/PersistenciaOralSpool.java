package proyectasaber.service;

import proyectasaber.config.Conexion;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.*;
import java.util.logging.Level;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;
import proyectasaber.domain.MensajeConversacion;
import proyectasaber.domain.SecretosUtil;

/**
 * Respaldo local de mensajes cuando MySQL no esta disponible al cerrar una
 * sesion oral. El contenido se cifra con AES-GCM (SecretosUtil) y se guarda
 * fuera del webroot, en un directorio con permisos restrictivos.
 *
 * La recuperacion es idempotente: cada mensaje lleva una clave unica y la
 * insercion usa ON DUPLICATE KEY UPDATE. Si la transaccion confirma pero el
 * archivo no se borra, el siguiente intento no duplica filas.
 */
public final class PersistenciaOralSpool {

    private static final Logger LOG = Logger.getLogger("MiCurosSof.OralSpool");
    private static final String SUFIJO_CIFRADO = ".enc";
    private static final String SUFIJO_LEGADO = ".bin";

    /**
     * JAVA-004: allowlist estricta para los respaldos serializados. Aplica al
     * formato cifrado y al legado .bin; un archivo manipulado no puede
     * instanciar clases arbitrarias.
     */
    private static final ObjectInputFilter FILTRO_SERIALIZACION = info -> {
        if (info.depth() > 20 || info.references() > 10000
                || info.streamBytes() > 10_000_000L) {
            return ObjectInputFilter.Status.REJECTED;
        }
        Class<?> c = info.serialClass();
        if (c == null) return ObjectInputFilter.Status.UNDECIDED;
        if (c.isArray()) {
            Class<?> componente = c.getComponentType();
            if (componente == Object.class || componente == MensajeConversacion.class) {
                return ObjectInputFilter.Status.ALLOWED;
            }
            return ObjectInputFilter.Status.REJECTED;
        }
        if (c == ArrayList.class
                || c == MensajeConversacion.class
                || c == proyectasaber.domain.enums.RolMensaje.class
                || c == String.class
                || c == Enum.class
                || c == Date.class
                || c == java.sql.Timestamp.class
                || c == Integer.class
                || c == Long.class
                || c == Float.class
                || c == Boolean.class) {
            return ObjectInputFilter.Status.ALLOWED;
        }
        return ObjectInputFilter.Status.REJECTED;
    };

    /**
     * JAVA-002: la lectura de respaldos heredados .bin (serializados sin
     * cifrar ni autenticar) queda desactivada salvo que el operador la active
     * con -Dmicursos.spool.permitirLegado=true para migrarlos una sola vez.
     */
    static final String PROP_PERMITIR_LEGADO = "micursos.spool.permitirLegado";

    private PersistenciaOralSpool() {
    }

    private static boolean permitirLegado() {
        return Boolean.parseBoolean(System.getProperty(PROP_PERMITIR_LEGADO, "false"));
    }

    /** Guarda una copia cifrada. Devuelve false si no se pudo cifrar/escribir. */
    public static synchronized boolean guardar(int idSesion, List<MensajeConversacion> mensajes) {
        if (mensajes == null || mensajes.isEmpty()) return false;
        try {
            Path dir = directorio();
            crearDirectorioSeguro(dir);
            String cifrado = cifrar(mensajes);
            if (cifrado == null) return false;

            Path destino = dir.resolve(idSesion + SUFIJO_CIFRADO);
            Path temporal = dir.resolve(idSesion + ".tmp");
            Files.write(temporal, cifrado.getBytes(StandardCharsets.UTF_8),
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING,
                    StandardOpenOption.WRITE);
            restringirPermisos(temporal, false);
            try {
                Files.move(temporal, destino, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporal, destino, StandardCopyOption.REPLACE_EXISTING);
            }
            restringirPermisos(destino, false);

            // El respaldo cifrado reemplaza al antiguo archivo en texto plano.
            Files.deleteIfExists(dir.resolve(idSesion + SUFIJO_LEGADO));
            LOG.log(Level.WARNING,
                    "Mensajes de la sesion oral {0} respaldados y cifrados localmente", idSesion);
            return true;
        } catch (Exception e) {
            LogUtil.registrar(LOG, Level.SEVERE,
                    "No se pudo respaldar de forma cifrada la sesion oral " + idSesion, e);
            return false;
        }
    }

    public static synchronized void eliminar(int idSesion) {
        try {
            Path dir = directorio();
            Files.deleteIfExists(dir.resolve(idSesion + SUFIJO_CIFRADO));
            Files.deleteIfExists(dir.resolve(idSesion + SUFIJO_LEGADO));
            Files.deleteIfExists(dir.resolve(idSesion + ".tmp"));
        } catch (Exception e) {
            LogUtil.registrar(LOG, Level.FINE, "No se pudo eliminar el respaldo local de la sesion " + idSesion, e);
        }
    }

    public static synchronized void reintentarPendientes() {
        Path principal = directorio();
        procesarDirectorio(principal, principal, false);

        // Version anterior: catalina.base/work/micursos-oral-pendiente.
        // Se recupera y se migra al almacen cifrado nuevo.
        Path legado = directorioLegado();
        if (legado != null && Files.isDirectory(legado)) {
            procesarDirectorio(legado, principal, true);
        }
    }

    private static void procesarDirectorio(Path origen, Path principal, boolean esLegado) {
        try {
            if (!Files.isDirectory(origen)) return;

            // Prefiere .enc sobre un .bin heredado para la misma sesion.
            Map<Integer, Path> archivos = new TreeMap<>();
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(origen)) {
                for (Path archivo : stream) {
                    String nombre = archivo.getFileName().toString();
                    int idSesion = idSesionDe(nombre);
                    if (idSesion <= 0) continue;
                    if (nombre.endsWith(SUFIJO_CIFRADO)) {
                        archivos.put(idSesion, archivo);
                    } else if (nombre.endsWith(SUFIJO_LEGADO) && !archivos.containsKey(idSesion)) {
                        // JAVA-002: el formato heredado sin cifrar solo se
                        // procesa con autorizacion explicita del operador.
                        if (!permitirLegado()) {
                            LOG.log(Level.WARNING,
                                    "Respaldo heredado sin cifrar ignorado: {0}. Active "
                                    + "-D" + PROP_PERMITIR_LEGADO + "=true para migrarlo.", archivo);
                            continue;
                        }
                        archivos.put(idSesion, archivo);
                    }
                }
            }

            for (Map.Entry<Integer, Path> entrada : archivos.entrySet()) {
                int idSesion = entrada.getKey();
                Path archivo = entrada.getValue();

                // Si ya hay una copia en el directorio nuevo, esa es la
                // version vigente; no se vuelve a procesar el archivo viejo.
                if (esLegado && (Files.exists(principal.resolve(idSesion + SUFIJO_CIFRADO))
                        || Files.exists(principal.resolve(idSesion + SUFIJO_LEGADO)))) {
                    continue;
                }

                List<MensajeConversacion> mensajes = cargar(archivo);
                if (mensajes == null || mensajes.isEmpty()) continue;
                if (insertar(idSesion, mensajes)) {
                    eliminar(idSesion);
                    Files.deleteIfExists(archivo);
                    LOG.log(Level.INFO,
                            "Mensajes pendientes de la sesion oral {0} recuperados", idSesion);
                }
            }
        } catch (Exception e) {
            LogUtil.registrar(LOG, Level.SEVERE, "No se pudieron reintentar los respaldos locales orales", e);
        }
    }

    private static String cifrar(List<MensajeConversacion> mensajes) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
                out.writeObject(new ArrayList<>(mensajes));
            }
            String base64 = Base64.getEncoder().encodeToString(bytes.toByteArray());
            return SecretosUtil.cifrar(base64);
        } catch (Exception e) {
            // No se escribe nunca en texto plano: si el cifrado falla, los
            // mensajes se conservan en memoria y se reintenta la persistencia.
            LOG.log(Level.SEVERE,
                    "No se pudo cifrar el respaldo oral; no se escribira en texto plano", e);
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private static List<MensajeConversacion> cargar(Path archivo) {
        String nombre = archivo.getFileName().toString();
        try {
            if (nombre.endsWith(SUFIJO_CIFRADO)) {
                String contenido = new String(Files.readAllBytes(archivo), StandardCharsets.UTF_8).trim();
                if (!SecretosUtil.esCifrado(contenido)) {
                    LOG.log(Level.SEVERE,
                            "El respaldo {0} no esta cifrado; se conserva sin procesar", archivo);
                    return null;
                }
                String base64 = SecretosUtil.descifrar(contenido);
                if (base64 == null || base64.isEmpty()) {
                    LOG.log(Level.SEVERE, "No se pudo descifrar el respaldo {0}", archivo);
                    return null;
                }
                byte[] bytes = Base64.getDecoder().decode(base64);
                try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes))) {
                    in.setObjectInputFilter(FILTRO_SERIALIZACION);
                    Object obj = in.readObject();
                    if (obj instanceof List) return (List<MensajeConversacion>) obj;
                }
            } else {
                // Compatibilidad con el formato anterior en texto plano. Se
                // lee, se reescribe cifrado y se elimina el archivo legado.
                // Desactivado por defecto (JAVA-002).
                if (!permitirLegado()) {
                    LOG.log(Level.WARNING, "Respaldo heredado sin cifrar no procesado: {0}", archivo);
                    return null;
                }
                try (ObjectInputStream in = new ObjectInputStream(Files.newInputStream(archivo))) {
                    in.setObjectInputFilter(FILTRO_SERIALIZACION);
                    Object obj = in.readObject();
                    if (obj instanceof List) {
                        List<MensajeConversacion> lista = (List<MensajeConversacion>) obj;
                        int idSesion = idSesionDe(nombre);
                        if (idSesion > 0 && guardar(idSesion, lista)) {
                            // El respaldo cifrado ya existe; el archivo en
                            // texto plano se elimina de inmediato.
                            Files.deleteIfExists(archivo);
                        }
                        return lista;
                    }
                }
            }
        } catch (Exception e) {
            LogUtil.registrar(LOG, Level.SEVERE, "No se pudo leer el respaldo oral " + archivo, e);
        }
        return null;
    }

    private static boolean insertar(int idSesion, List<MensajeConversacion> mensajes) {
        try (Connection conn = Conexion.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int orden;
                String sqlOrden = "SELECT COALESCE(MAX(orden_mensaje_conversacion), 0) "
                        + "FROM mensaje_conversacion WHERE id_sesion_evaluacion_oral = ?";
                try (PreparedStatement ps = conn.prepareStatement(sqlOrden)) {
                    ps.setInt(1, idSesion);
                    try (ResultSet rs = ps.executeQuery()) {
                        orden = (rs.next() ? rs.getInt(1) : 0) + 1;
                    }
                }
                String sqlInsert = "INSERT INTO mensaje_conversacion (orden_mensaje_conversacion, "
                        + "rol_mensaje_conversacion, texto_mensaje_conversacion, url_audio_mensaje_conversacion, "
                        + "timestamp_mensaje_conversacion, origen_mensaje_conversacion, estado_mensaje_conversacion, "
                        + "id_sesion_evaluacion_oral, clave_idempotencia_mensaje) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) "
                        + "ON DUPLICATE KEY UPDATE id_mensaje_conversacion = id_mensaje_conversacion";
                try (PreparedStatement ps = conn.prepareStatement(sqlInsert, Statement.RETURN_GENERATED_KEYS)) {
                    for (MensajeConversacion m : mensajes) {
                        if (m == null) continue;
                        m.idSesionEvaluacionOral = idSesion;
                        m.ordenMensajeConversacion = orden++;
                        if (m.claveIdempotenciaMensaje == null
                                || m.claveIdempotenciaMensaje.trim().isEmpty()) {
                            m.claveIdempotenciaMensaje = UUID.randomUUID().toString();
                        }
                        ps.setInt(1, m.ordenMensajeConversacion);
                        ps.setString(2, m.rolMensajeConversacion != null
                                ? m.rolMensajeConversacion.name() : "USUARIO");
                        ps.setString(3, m.textoMensajeConversacion);
                        ps.setString(4, m.urlAudioMensajeConversacion);
                        ps.setTimestamp(5, m.timestampMensajeConversacion != null
                                ? new Timestamp(m.timestampMensajeConversacion.getTime())
                                : new Timestamp(System.currentTimeMillis()));
                        ps.setString(6, m.origenMensajeConversacion != null
                                ? m.origenMensajeConversacion : "LIVE_PROXY");
                        ps.setString(7, m.estadoMensajeConversacion != null
                                ? m.estadoMensajeConversacion : "BORRADOR");
                        ps.setInt(8, idSesion);
                        ps.setString(9, m.claveIdempotenciaMensaje);
                        int filas = ps.executeUpdate();
                        if (filas <= 0) {
                            // En modo idempotente el UPDATE duplicado puede devolver 0.
                            try (ResultSet keys = ps.getGeneratedKeys()) {
                                if (keys.next()) m.setIdMensajeConversacion(keys.getInt(1));
                            }
                        } else {
                            try (ResultSet keys = ps.getGeneratedKeys()) {
                                if (keys.next()) m.setIdMensajeConversacion(keys.getInt(1));
                            }
                        }
                    }
                }
                conn.commit();
                return true;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            LogUtil.registrar(LOG, Level.WARNING,
                    "MySQL no disponible para recuperar la sesion oral " + idSesion, e);
            return false;
        }
    }

    private static int idSesionDe(String nombre) {
        String base;
        if (nombre.endsWith(SUFIJO_CIFRADO)) {
            base = nombre.substring(0, nombre.length() - SUFIJO_CIFRADO.length());
        } else if (nombre.endsWith(SUFIJO_LEGADO)) {
            base = nombre.substring(0, nombre.length() - SUFIJO_LEGADO.length());
        } else {
            return -1;
        }
        try {
            return Integer.parseInt(base);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static Path directorioLegado() {
        String base = System.getProperty("catalina.base");
        if (base == null || base.trim().isEmpty()) return null;
        Path legado = Paths.get(base, "work", "micursos-oral-pendiente");
        return legado.equals(directorio()) ? null : legado;
    }

    private static Path directorio() {
        String configurado = System.getProperty("micursos.spool.dir");
        if (configurado != null && !configurado.trim().isEmpty()) {
            return Paths.get(configurado.trim());
        }
        String home = System.getProperty("user.home");
        if (home != null && !home.trim().isEmpty()) {
            return Paths.get(home, ".micursos", "oral-pendiente");
        }
        String base = System.getProperty("catalina.base");
        if (base != null && !base.trim().isEmpty()) {
            return Paths.get(base, "work", "micursos-oral-pendiente");
        }
        return Paths.get(System.getProperty("java.io.tmpdir"), "micursos-oral-pendiente");
    }

    private static void crearDirectorioSeguro(Path dir) throws IOException {
        Files.createDirectories(dir);
        restringirPermisos(dir, true);
    }

    /**
     * En POSIX aplica 700/600. En Windows intenta una ACL limitada al usuario
     * actual; si el sistema de archivos no lo permite, el directorio sigue
     * estando bajo el perfil del usuario del servidor.
     */
    private static void restringirPermisos(Path ruta, boolean directorio) {
        try {
            if (Files.getFileAttributeView(ruta, PosixFileAttributeView.class) != null) {
                Files.setPosixFilePermissions(ruta, PosixFilePermissions.fromString(
                        directorio ? "rwx------" : "rw-------"));
                return;
            }
        } catch (Exception e) {
            LogUtil.registrar(LOG, Level.FINE, "No se pudieron aplicar permisos POSIX a " + ruta, e);
        }

        try {
            AclFileAttributeView acl = Files.getFileAttributeView(ruta, AclFileAttributeView.class);
            if (acl == null) return;
            String usuarioActual = System.getProperty("user.name");
            if (usuarioActual == null || usuarioActual.trim().isEmpty()) return;

            UserPrincipal propietario = ruta.getFileSystem().getUserPrincipalLookupService()
                    .lookupPrincipalByName(usuarioActual);
            EnumSet<AclEntryPermission> permisos = EnumSet.of(
                    AclEntryPermission.READ_DATA, AclEntryPermission.WRITE_DATA,
                    AclEntryPermission.APPEND_DATA, AclEntryPermission.READ_ATTRIBUTES,
                    AclEntryPermission.WRITE_ATTRIBUTES, AclEntryPermission.READ_ACL,
                    AclEntryPermission.WRITE_ACL, AclEntryPermission.DELETE,
                    AclEntryPermission.READ_NAMED_ATTRS, AclEntryPermission.WRITE_NAMED_ATTRS,
                    AclEntryPermission.SYNCHRONIZE);
            if (directorio) {
                permisos.add(AclEntryPermission.LIST_DIRECTORY);
                permisos.add(AclEntryPermission.ADD_FILE);
                permisos.add(AclEntryPermission.ADD_SUBDIRECTORY);
                permisos.add(AclEntryPermission.DELETE_CHILD);
            }
            AclEntry entrada = AclEntry.newBuilder()
                    .setType(AclEntryType.ALLOW)
                    .setPrincipal(propietario)
                    .setPermissions(permisos)
                    .build();
            acl.setAcl(Collections.singletonList(entrada));
        } catch (Exception e) {
            LogUtil.registrar(LOG, Level.FINE, "No se pudieron aplicar permisos ACL a " + ruta, e);
        }
    }
}
