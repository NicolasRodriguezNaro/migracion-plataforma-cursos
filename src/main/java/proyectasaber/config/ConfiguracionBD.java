package proyectasaber.config;

import java.io.File;
import java.io.IOException;
import java.net.InetAddress;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Pattern;
import jakarta.servlet.ServletContext;
import jakarta.servlet.http.HttpServletRequest;

/**
 * Configuracion externa de ProyectaSaber desde un archivo .env.
 *
 * El WAR NO contiene credenciales. El .env se busca fuera del WAR (ver
 * EnvLoader). Las variables de entorno del sistema con los mismos nombres
 * tienen prioridad sobre el archivo.
 *
 * Ya no existe instalador web ni lectura de micurossof.properties: si el
 * .env no esta configurado, la aplicacion responde 503 y no se conecta.
 */
public final class ConfiguracionBD {

    public static final String NOMBRE_ARCHIVO = ".env";

    private static final String SERVIDOR_POR_DEFECTO = "";
    private static final String PUERTO_POR_DEFECTO = "3306";
    private static final String BASE_POR_DEFECTO = "bd_micurso";
    private static final String USUARIO_POR_DEFECTO = "";
    // JAVA-003: VERIFY_CA exige validar el certificado del servidor. Para el
    // certificado autogenerado de MySQL se configura un truststore externo.
    private static final String SSL_MODE_POR_DEFECTO = "VERIFY_CA";

    private static final Object CANDADO = new Object();
    private static final Map<String, String> ALIAS = new HashMap<>();

    static {
        ALIAS.put("db.url", "DB_URL");
        ALIAS.put("db.servidor", "DB_HOST");
        ALIAS.put("db.puerto", "DB_PORT");
        ALIAS.put("db.nombre", "DB_NAME");
        ALIAS.put("db.usuario", "DB_USER");
        ALIAS.put("db.clave", "DB_PASSWORD");
        ALIAS.put("db.sslMode", "DB_SSL_MODE");
        ALIAS.put("db.trustCertificateKeyStoreUrl", "DB_TRUSTSTORE_URL");
        ALIAS.put("db.trustCertificateKeyStorePassword", "DB_TRUSTSTORE_PASSWORD");
        ALIAS.put("db.trustCertificateKeyStoreType", "DB_TRUSTSTORE_TYPE");
        ALIAS.put("secretos.masterKey", "SECRETS_MASTER_KEY");
        ALIAS.put("seguridad.urlSigningKey", "URL_SIGNING_KEY");
        ALIAS.put("correo.modo", "MAIL_MODE");
        ALIAS.put("correo.proveedor", "MAIL_PROVIDER");
        ALIAS.put("brevo.apiKey", "BREVO_API_KEY");
        ALIAS.put("correo.brevoApiKey", "BREVO_API_KEY");
        ALIAS.put("correo.from", "MAIL_FROM");
        ALIAS.put("smtp.from", "MAIL_FROM");
        ALIAS.put("correo.verificarRoles", "MAIL_VERIFY_ROLES");
        ALIAS.put("app.urlBase", "APP_URL_BASE");
        ALIAS.put("app.hostsPermitidos", "APP_HOSTS");
        ALIAS.put("seguridad.forzarHttps", "HTTPS_FORCE");
        ALIAS.put("seguridad.httpsPuerto", "HTTPS_PORT");
        ALIAS.put("seguridad.proxyConfiable", "PROXY_TRUSTED");
        ALIAS.put("seguridad.proxiesConfianza", "PROXY_LIST");
    }

    private static volatile Properties propiedades = null;
    private static volatile String origen = "sin configurar";
    private static volatile boolean configurada = false;

    private ConfiguracionBD() {
    }

    public static void cargar(ServletContext contexto) {
        synchronized (CANDADO) {
            Properties p = new Properties();
            String fuente = null;

            File archivo = EnvLoader.buscar(contexto);
            if (archivo != null) {
                try {
                    p = EnvLoader.cargar(archivo);
                    fuente = archivo.getAbsolutePath();
                } catch (IOException e) {
                    System.err.println("[ConfiguracionBD] No se pudo leer " + archivo
                            + ": " + e.getMessage());
                    p = new Properties();
                }
            }

            // Variables del sistema: prevalecen sobre el archivo .env.
            for (String clave : EnvLoader.CLAVES) {
                String v = System.getenv(clave);
                if (v != null && !v.trim().isEmpty()) p.setProperty(clave, v.trim());
            }

            propiedades = p;
            configurada = esConfiguracionValida(p);
            origen = fuente != null ? fuente
                    : (configurada ? "variables de entorno" : "sin configurar");

            System.out.println("[ConfiguracionBD] Configuracion cargada desde " + origen
                    + (configurada ? "" : " (incompleta o inexistente)"));
            if (configurada) {
                System.out.println("[ConfiguracionBD] URL: " + getUrlSegura()
                        + " | usuario: " + getUsuario()
                        + " | base: " + getNombreBD());
            }
        }
    }

    private static String propiedad(Properties p, String nueva, String legado) {
        String v = p.getProperty(nueva);
        if ((v == null || v.trim().isEmpty()) && legado != null) {
            v = p.getProperty(legado);
        }
        if (v == null || v.trim().isEmpty()) v = System.getenv(nueva);
        if ((v == null || v.trim().isEmpty()) && legado != null) {
            v = System.getenv(legado);
        }
        return v == null || v.trim().isEmpty() ? null : v.trim();
    }

    private static String propiedad(String nueva, String legado) {
        return propiedad(props(), nueva, legado);
    }

    private static boolean esConfiguracionValida(Properties p) {
        String url = propiedad(p, "DB_URL", "db.url");
        String servidor = propiedad(p, "DB_HOST", "db.servidor");
        String usuario = propiedad(p, "DB_USER", "db.usuario");
        String base = propiedad(p, "DB_NAME", "db.nombre");
        if (usuario == null || esPlaceholder(usuario)) return false;
        if (url == null) {
            if (servidor == null || esPlaceholder(servidor)) return false;
            if (base == null || esPlaceholder(base)) return false;
        }
        return true;
    }

    private static boolean esPlaceholder(String valor) {
        if (valor == null) return true;
        String v = valor.trim().toLowerCase();
        return v.isEmpty() || v.equals("host") || v.equals("servidor") || v.equals("usuario")
                || v.equals("usuario_app") || v.equals("clave") || v.equals("password")
                || v.equals("cambiar") || v.equals("tu_usuario") || v.equals("tu_clave")
                || v.equals("nombre_bd") || v.startsWith("tu_") || v.startsWith("cambia");
    }

    private static Properties props() {
        if (propiedades == null) {
            cargar(null);
        }
        return propiedades;
    }

    private static String valor(String clave, String porDefecto) {
        String envKey = ALIAS.getOrDefault(clave, clave);
        String v = props().getProperty(envKey);
        if (v == null || v.trim().isEmpty()) v = props().getProperty(clave);
        if (v == null || v.trim().isEmpty()) v = System.getenv(envKey);
        if (v == null || v.trim().isEmpty()) v = System.getenv(clave);
        if (v == null) return porDefecto;
        v = v.trim();
        return v.isEmpty() ? porDefecto : v;
    }

    public static boolean estaConfigurada() {
        if (propiedades == null) {
            cargar(null);
        }
        return configurada;
    }

    public static String getOrigen() {
        return origen;
    }

    public static String getServidor() {
        return valor("db.servidor", SERVIDOR_POR_DEFECTO);
    }

    public static String getPuerto() {
        return valor("db.puerto", PUERTO_POR_DEFECTO);
    }

    public static String getBaseDatos() {
        return valor("db.nombre", BASE_POR_DEFECTO);
    }

    public static String getNombreBD() {
        String url = propiedad("DB_URL", "db.url");
        if (url != null) {
            String deUrl = extraerBaseDeUrl(url);
            if (deUrl != null && !deUrl.isEmpty()) return deUrl;
        }
        return getBaseDatos();
    }

    public static String getUsuario() {
        return valor("db.usuario", USUARIO_POR_DEFECTO);
    }

    public static String getClave() {
        String v = propiedad("DB_PASSWORD", "db.clave");
        return v == null ? "" : v;
    }

    public static String getSslMode() {
        String modo = valor("db.sslMode", SSL_MODE_POR_DEFECTO).trim()
                .toUpperCase(Locale.ROOT);
        if (!modo.matches("REQUIRED|VERIFY_CA|VERIFY_IDENTITY")) {
            System.err.println("[ConfiguracionBD] db.sslMode no valido: " + modo
                    + "; se usa " + SSL_MODE_POR_DEFECTO);
            return SSL_MODE_POR_DEFECTO;
        }
        return modo;
    }

    public static String getTruststoreUrl() {
        return valor("db.trustCertificateKeyStoreUrl", "");
    }

    public static String getTruststorePassword() {
        return valor("db.trustCertificateKeyStorePassword", "");
    }

    public static String getTruststoreType() {
        return valor("db.trustCertificateKeyStoreType", "PKCS12");
    }

    /**
     * URL JDBC final. Si hay db.url se normaliza para exigir TLS; si no, se arma
     * con servidor/puerto/nombre. Nunca se usa useSSL=false.
     */
    public static String getUrl() {
        String url = propiedad("DB_URL", "db.url");
        if (url != null) {
            return normalizarUrl(url);
        }
        String u = "jdbc:mysql://" + getServidor() + ":" + getPuerto() + "/" + getBaseDatos()
                + "?sslMode=" + getSslMode()
                + "&serverTimezone=UTC"
                + "&characterEncoding=UTF-8"
                + "&tcpKeepAlive=true"
                + "&connectTimeout=15000&socketTimeout=30000";
        return agregarParametrosTls(u);
    }

    private static String normalizarUrl(String url) {
        // SQL-003/JAVA: de db.url solo se conservan parametros conocidos.
        // Cualquier otro parametro JDBC se descarta; sslMode siempre se
        // reemplaza por el valor configurado y nunca queda en DISABLED.
        String base = url;
        String query = "";
        int signo = url.indexOf('?');
        if (signo >= 0) {
            base = url.substring(0, signo);
            query = url.substring(signo + 1);
        }
        Set<String> permitidos = new LinkedHashSet<>();
        permitidos.add("servertimezone");
        permitidos.add("characterencoding");
        permitidos.add("tcpkeepalive");
        permitidos.add("connecttimeout");
        permitidos.add("sockettimeout");
        permitidos.add("trustcertificatekeystoreurl");
        permitidos.add("trustcertificatekeystorepassword");
        permitidos.add("trustcertificatekeystoretype");

        StringBuilder params = new StringBuilder();
        if (!query.isEmpty()) {
            for (String par : query.split("&")) {
                int igual = par.indexOf('=');
                String clave = igual >= 0 ? par.substring(0, igual) : par;
                String valor = igual >= 0 ? par.substring(igual + 1) : "";
                if (!permitidos.contains(clave.toLowerCase(Locale.ROOT))) continue;
                if (params.length() > 0) params.append('&');
                params.append(clave).append('=').append(valor);
            }
        }
        if (params.length() > 0) params.append('&');
        params.append("sslMode=").append(getSslMode());
        String u = base + "?" + params;
        u = agregarParametro(u, "tcpKeepAlive", "true");
        u = agregarParametro(u, "connectTimeout", "15000");
        u = agregarParametro(u, "socketTimeout", "30000");
        return agregarParametrosTls(u);
    }

    private static String agregarParametrosTls(String url) {
        String trustUrl = getTruststoreUrl();
        if (trustUrl.isEmpty()) return url;
        String u = agregarParametro(url, "trustCertificateKeyStoreUrl", trustUrl);
        u = agregarParametro(u, "trustCertificateKeyStorePassword", getTruststorePassword());
        u = agregarParametro(u, "trustCertificateKeyStoreType", getTruststoreType());
        return u;
    }

    private static String agregarParametro(String url, String clave, String valor) {
        if (valor == null || valor.trim().isEmpty()) return url;
        String patron = "(?i).*[?&]" + Pattern.quote(clave) + "=.*";
        if (url.matches(patron)) return url;
        return url + (url.contains("?") ? "&" : "?")
                + clave + "=" + URLEncoder.encode(valor.trim(), StandardCharsets.UTF_8);
    }

    public static String getUrlSegura() {
        String url = getUrl();
        url = url.replaceAll("(?i)(password|clave|pwd)=([^&;]*)", "$1=***");
        url = url.replaceAll("(?i)(trustCertificateKeyStorePassword)=([^&;]*)", "$1=***");
        url = url.replaceAll("(//[^/:@]+):([^@/]+)@", "$1:***@");
        return url;
    }

    public static String getMasterKey() {
        return valor("secretos.masterKey", "");
    }

    public static String getUrlSigningKey() {
        String key = valor("seguridad.urlSigningKey", "");
        if (!key.isEmpty()) return key;
        return getMasterKey();
    }

    // ---- Correo (Brevo) ----
    public static String getCorreoModo() {
        return valor("correo.modo", "desarrollo");
    }

    public static String getCorreoProveedor() {
        return valor("correo.proveedor", "brevo");
    }

    public static String getBrevoApiKey() {
        return valor("brevo.apiKey", "");
    }

    // Compatibilidad: tambien se acepta correo.brevoApiKey.
    public static String getBrevoApiKeyFlexible() {
        String v = valor("brevo.apiKey", "");
        if (!v.isEmpty()) return v;
        return valor("correo.brevoApiKey", "");
    }

    public static String getCorreoFrom() {
        return valor("correo.from", valor("smtp.from", "no-responder@micursossof.local"));
    }

    public static String getAppUrlBase() {
        return valor("app.urlBase", "");
    }

    /**
     * JAVA-001: hosts aceptados en la cabecera Host. Si app.urlBase esta
     * configurada, su host se acepta automaticamente. app.hostsPermitidos
     * permite anadir hosts adicionales separados por coma.
     */
    public static String getHostsPermitidos() {
        return valor("app.hostsPermitidos", "");
    }

    public static Set<String> hostsPermitidos() {
        Set<String> hosts = new LinkedHashSet<>();
        String base = getAppUrlBase();
        if (base != null && !base.trim().isEmpty()) {
            try {
                URI uri = URI.create(base.trim());
                if (uri.getHost() != null && !uri.getHost().isEmpty()) {
                    hosts.add(uri.getHost().toLowerCase(Locale.ROOT));
                }
            } catch (Exception e) {
                // Una app.urlBase invalida no desactiva la validacion.
            }
        }
        String cfg = getHostsPermitidos();
        if (cfg != null) {
            for (String entrada : cfg.split("[,;\\s]+")) {
                String h = entrada.trim().toLowerCase(Locale.ROOT);
                if (!h.isEmpty()) hosts.add(h);
            }
        }
        // Acceso local de desarrollo y pruebas.
        hosts.add("localhost");
        hosts.add("127.0.0.1");
        hosts.add("::1");
        hosts.add("[::1]");
        return hosts;
    }

    public static boolean esHostPermitido(String host) {
        if (host == null) return false;
        String h = host.trim().toLowerCase(Locale.ROOT);
        if (h.isEmpty()) return false;
        if (h.startsWith("[")) {
            int fin = h.indexOf(']');
            if (fin > 0) h = h.substring(0, fin + 1);
        } else {
            int dosPuntos = h.indexOf(':');
            if (dosPuntos >= 0) h = h.substring(0, dosPuntos);
        }
        while (h.endsWith(".")) h = h.substring(0, h.length() - 1);
        if (!h.matches("^[a-z0-9._\\-\\[\\]:]+$")) return false;
        return hostsPermitidos().contains(h);
    }

    public static boolean esHostSolicitudPermitido(HttpServletRequest req) {
        if (req == null) return false;
        String host = req.getHeader("Host");
        if (host == null || host.trim().isEmpty()) host = req.getServerName();
        return esHostPermitido(host);
    }

    private static boolean tienePuerto(String autoridad) {
        if (autoridad == null) return false;
        if (autoridad.startsWith("[")) {
            int fin = autoridad.indexOf(']');
            return fin >= 0 && autoridad.indexOf(':', fin + 1) >= 0;
        }
        return autoridad.indexOf(':') >= 0;
    }

    /**
     * JAVA-001: URL base canonica de la aplicacion, sin barra final.
     * Nunca construye la base con un Host no autorizado.
     */
    public static String resolverUrlBaseSegura(HttpServletRequest req) {
        String base = getAppUrlBase();
        if (base != null && !base.trim().isEmpty()) {
            String limpia = base.trim();
            while (limpia.endsWith("/")) limpia = limpia.substring(0, limpia.length() - 1);
            try {
                URI uri = URI.create(limpia);
                if (uri.getScheme() != null && uri.getHost() != null) return limpia;
            } catch (Exception e) {
                throw new IllegalStateException("app.urlBase no es una URL valida");
            }
        }
        if (req == null) throw new IllegalStateException("No se puede resolver la URL base");
        String host = req.getHeader("Host");
        if (host == null || host.trim().isEmpty()) host = req.getServerName();
        if (!esHostPermitido(host)) {
            throw new IllegalStateException("Host de la solicitud no permitido");
        }
        String esquema = esSolicitudSegura(req) ? "https" : "http";
        String autoridad = host.trim();
        if (autoridad.endsWith(":80") && "http".equals(esquema)) {
            autoridad = autoridad.substring(0, autoridad.length() - 3);
        } else if (autoridad.endsWith(":443") && "https".equals(esquema)) {
            autoridad = autoridad.substring(0, autoridad.length() - 4);
        }
        boolean viaProxy = !req.isSecure() && esSolicitudSegura(req);
        int puerto = viaProxy ? 443 : req.getServerPort();
        if (!tienePuerto(autoridad)
                && (("https".equals(esquema) && puerto != 443)
                    || ("http".equals(esquema) && puerto != 80))) {
            autoridad += ":" + puerto;
        }
        StringBuilder sb = new StringBuilder(esquema).append("://").append(autoridad);
        String ctx = req.getContextPath();
        if (ctx != null && !ctx.isEmpty()) sb.append(ctx);
        return sb.toString();
    }

    /**
     * JAVA-001: redireccion HTTPS construida con la URL canonica. Si no hay
     * app.urlBase, usa un Host validado y el puerto HTTPS configurado.
     */
    public static String construirRedireccionHttpsSegura(HttpServletRequest req) {
        if (req == null) throw new IllegalStateException("Solicitud nula");
        String query = req.getQueryString() != null ? "?" + req.getQueryString() : "";
        String uri = req.getRequestURI();
        String ctx = req.getContextPath();
        String ruta = uri;
        if (ctx != null && !ctx.isEmpty() && uri.startsWith(ctx)) {
            ruta = uri.substring(ctx.length());
        }

        String base = getAppUrlBase();
        if (base != null && !base.trim().isEmpty()) {
            String limpia = base.trim();
            while (limpia.endsWith("/")) limpia = limpia.substring(0, limpia.length() - 1);
            try {
                URI uriBase = URI.create(limpia);
                String pathBase = uriBase.getPath();
                if ((pathBase == null || pathBase.isEmpty())
                        && ctx != null && !ctx.isEmpty()) {
                    limpia += ctx;
                }
                return limpia + ruta + query;
            } catch (Exception e) {
                throw new IllegalStateException("app.urlBase no es una URL valida");
            }
        }

        String host = req.getHeader("Host");
        if (host == null || host.trim().isEmpty()) host = req.getServerName();
        if (!esHostPermitido(host)) {
            throw new IllegalStateException("Host de la solicitud no permitido");
        }
        String autoridad = host.trim();
        if (autoridad.startsWith("[")) {
            int fin = autoridad.indexOf(']');
            if (fin > 0) autoridad = autoridad.substring(0, fin + 1);
        } else {
            int dosPuntos = autoridad.indexOf(':');
            if (dosPuntos >= 0) autoridad = autoridad.substring(0, dosPuntos);
        }
        int puerto = getHttpsPuerto();
        return "https://" + autoridad + (puerto == 443 ? "" : ":" + puerto) + uri + query;
    }

    /** Autoridad canonica para directivas CSP (wss://host[:puerto]). */
    public static String getAutoridadCanonica(HttpServletRequest req) {
        String base = getAppUrlBase();
        if (base != null && !base.trim().isEmpty()) {
            try {
                URI uri = URI.create(base.trim());
                String host = uri.getHost();
                if (host != null && !host.isEmpty()) {
                    int puerto = uri.getPort();
                    return host + (puerto > 0 && puerto != 443 ? ":" + puerto : "");
                }
            } catch (Exception e) {
                // Se usa el Host validado de la solicitud.
            }
        }
        String host = req != null ? req.getHeader("Host") : null;
        if (host == null || host.trim().isEmpty()) host = req != null ? req.getServerName() : "localhost";
        if (!esHostPermitido(host)) return "localhost";
        return host.trim();
    }

    /**
     * JAVA-002: valida un Origin/Referer comparando el origen completo
     * (esquema, host y puerto). Solo se acepta si coincide exactamente con:
     *   a) el origen de app.urlBase (URL publica canonica), o
     *   b) el origen efectivo de la propia solicitud: esquema segun la
     *      deteccion HTTPS y host:puerto de la cabecera Host autorizada.
     * Otro puerto o esquema del mismo host se rechaza. Un valor vacio se
     * acepta (el navegador lo omite por privacidad; SameSite=Strict protege).
     */
    public static boolean esOrigenPermitido(String origen, HttpServletRequest req) {
        // JAVA-002: un origen vacio no es un origen permitido; la politica
        // para peticiones sin Origin/Referer la decide SesionCookie.origenValido.
        if (origen == null || origen.trim().isEmpty()) return false;
        String recibido;
        try {
            // Un Referer trae ruta y consulta; solo importa esquema://autoridad.
            String texto = origen.trim();
            int sep = texto.indexOf("://");
            if (sep > 0) {
                int fin = texto.length();
                for (char c : new char[]{'/', '?', '#'}) {
                    int i = texto.indexOf(c, sep + 3);
                    if (i >= 0 && i < fin) fin = i;
                }
                texto = texto.substring(0, fin);
            }
            recibido = origenNormalizado(URI.create(texto));
        } catch (Exception e) {
            return false;
        }
        if (recibido == null) return false;

        String base = getAppUrlBase();
        if (base != null && !base.trim().isEmpty()) {
            try {
                String canonico = origenNormalizado(URI.create(base.trim()));
                if (recibido.equals(canonico)) return true;
            } catch (Exception e) {
                // Una app.urlBase invalida no habilita ningun origen.
            }
        }
        return recibido.equals(origenEfectivo(req));
    }

    /** "esquema://host:puerto" en minusculas, o null si no es http(s) valido. */
    private static String origenNormalizado(URI uri) {
        if (uri == null) return null;
        String esquema = uri.getScheme();
        String host = uri.getHost();
        if (esquema == null || host == null || host.isEmpty()) return null;
        esquema = esquema.toLowerCase(Locale.ROOT);
        if (!"http".equals(esquema) && !"https".equals(esquema)) return null;
        int puerto = uri.getPort();
        if (puerto < 0) puerto = "https".equals(esquema) ? 443 : 80;
        String h = host.toLowerCase(Locale.ROOT);
        while (h.endsWith(".")) h = h.substring(0, h.length() - 1);
        return esquema + "://" + h + ":" + puerto;
    }

    /** Origen con el que el navegador ve esta solicitud, o null si no es valido. */
    private static String origenEfectivo(HttpServletRequest req) {
        if (req == null) return null;
        String host = req.getHeader("Host");
        if (host == null || host.trim().isEmpty()) return null;
        if (!esHostPermitido(host)) return null;
        String esquema = esSolicitudSegura(req) ? "https" : "http";
        try {
            return origenNormalizado(URI.create(esquema + "://" + host.trim()));
        } catch (Exception e) {
            return null;
        }
    }

    public static String getCorreoVerificarRoles() {
        return valor("correo.verificarRoles", "DOCENTE");
    }

    public static boolean requiereVerificacionCorreo(String rol) {
        if (rol == null) return false;
        String cfg = getCorreoVerificarRoles();
        if (cfg == null || cfg.trim().isEmpty() || "NINGUNO".equalsIgnoreCase(cfg.trim())
                || "NONE".equalsIgnoreCase(cfg.trim()) || "false".equalsIgnoreCase(cfg.trim())) {
            return false;
        }
        if ("TODOS".equalsIgnoreCase(cfg.trim()) || "ALL".equalsIgnoreCase(cfg.trim())
                || "*".equals(cfg.trim())) {
            return true;
        }
        for (String r : cfg.split("[,; ]+")) {
            if (rol.equalsIgnoreCase(r.trim())) return true;
        }
        return false;
    }

    // ---- Seguridad / HTTPS ----
    public static boolean isForzarHttps() {
        return Boolean.parseBoolean(valor("seguridad.forzarHttps", "true"));
    }

    public static int getHttpsPuerto() {
        try {
            return Integer.parseInt(valor("seguridad.httpsPuerto", "8443"));
        } catch (NumberFormatException e) {
            return 8443;
        }
    }

    public static boolean isProxyConfiable() {
        return Boolean.parseBoolean(valor("seguridad.proxyConfiable", "false"));
    }

    /**
     * JAVA-001: una solicitud es segura si el contenedor ya la marco como TLS
     * o si viene de un proxy autorizado que informa X-Forwarded-Proto=https.
     * Nunca se confia en esa cabecera de una conexion directa no autorizada.
     */
    public static boolean esSolicitudSegura(HttpServletRequest req) {
        if (req == null) return false;
        if (req.isSecure()) return true;
        if (!isProxyConfiable() || !esProxyDeConfianza(req.getRemoteAddr())) {
            return false;
        }
        return protoEsHttps(req.getHeader("X-Forwarded-Proto"));
    }

    /**
     * JAVA-003: interpreta X-Forwarded-Proto de forma estricta. Solo cuenta
     * el primer valor (el que agrego el proxy mas cercano al cliente) y debe
     * ser exactamente "https"; valores como "http,https" o "xhttps" no valen.
     */
    public static boolean protoEsHttps(String xForwardedProto) {
        if (xForwardedProto == null || xForwardedProto.trim().isEmpty()) return false;
        return "https".equalsIgnoreCase(xForwardedProto.split(",")[0].trim());
    }

    /**
     * JAVA-003: advierte en el log de arranque sobre configuraciones de proxy
     * o HTTPS que dejarian la deteccion de protocolo en un estado inseguro o
     * inutil. No cambia el comportamiento; solo deja evidencia para el operador.
     */
    public static void validarConfiguracionProxy() {
        if (!estaConfigurada()) return;
        java.util.logging.Logger log = java.util.logging.Logger.getLogger("MiCurosSof.Seguridad");
        String lista = getProxiesConfianza();
        boolean listaVacia = lista == null || lista.trim().isEmpty();
        if (isProxyConfiable() && listaVacia) {
            log.warning("seguridad.proxyConfiable=true pero seguridad.proxiesConfianza esta vacia: "
                    + "X-Forwarded-Proto se ignorara. Indique la IP o CIDR del proxy inverso.");
        }
        if (!isProxyConfiable() && !listaVacia) {
            log.warning("seguridad.proxiesConfianza tiene valores pero seguridad.proxyConfiable=false: "
                    + "la lista no se aplicara.");
        }
        if (isProxyConfiable() && !listaVacia) {
            for (String entrada : lista.split("[,;\\s]+")) {
                String ip = entrada.trim();
                int slash = ip.indexOf('/');
                String base = slash > 0 ? ip.substring(0, slash) : ip;
                if (!base.isEmpty() && !esDireccionPrivada(base)) {
                    log.warning("El proxy de confianza " + ip + " no es una direccion privada o de loopback; "
                            + "verifique que solo el proxy inverso pueda conectarse directamente a Tomcat.");
                }
            }
        }
        if (!isForzarHttps()) {
            log.warning("seguridad.forzarHttps=false: las solicitudes HTTP no se redirigiran a HTTPS.");
        }
    }

    public static boolean esDireccionPrivada(String ip) {
        if (ip == null || ip.trim().isEmpty()) return false;
        try {
            InetAddress a = InetAddress.getByName(ip.trim());
            if (a.isLoopbackAddress() || a.isSiteLocalAddress() || a.isLinkLocalAddress()) {
                return true;
            }
            byte[] b = a.getAddress();
            if (b.length == 4) {
                int primero = b[0] & 0xFF;
                int segundo = b[1] & 0xFF;
                // 100.64.0.0/10 (CGNAT) tambien se usa en redes internas.
                if (primero == 100 && segundo >= 64 && segundo <= 127) return true;
            }
            if (b.length == 16 && (b[0] & 0xFE) == 0xFC) {
                // fc00::/7 (unique local address IPv6).
                return true;
            }
        } catch (Exception e) {
            return false;
        }
        return false;
    }

    /**
     * Lista de IPs/CIDR de proxies autorizados. Solo se usa cuando
     * seguridad.proxyConfiable=true. Si esta vacia, X-Forwarded-For se ignora.
     */
    public static String getProxiesConfianza() {
        return valor("seguridad.proxiesConfianza", "");
    }

    public static boolean esProxyDeConfianza(String ip) {
        if (ip == null || ip.trim().isEmpty()) return false;
        String lista = getProxiesConfianza();
        if (lista == null || lista.trim().isEmpty()) return false;
        for (String entrada : lista.split("[,;\\s]+")) {
            String patron = entrada.trim();
            if (patron.isEmpty()) continue;
            if (coincideIp(ip.trim(), patron)) return true;
        }
        return false;
    }

    private static boolean coincideIp(String ip, String patron) {
        if (patron.equalsIgnoreCase(ip)) return true;
        int slash = patron.indexOf('/');
        if (slash < 0) {
            try {
                return InetAddress.getByName(ip).equals(InetAddress.getByName(patron));
            } catch (Exception e) {
                return false;
            }
        }
        try {
            byte[] ipBytes = InetAddress.getByName(ip).getAddress();
            byte[] redBytes = InetAddress.getByName(patron.substring(0, slash)).getAddress();
            int bits = Integer.parseInt(patron.substring(slash + 1));
            if (ipBytes.length != redBytes.length) return false;
            if (bits < 0 || bits > ipBytes.length * 8) return false;
            int bytesCompletos = bits / 8;
            int bitsRestantes = bits % 8;
            for (int i = 0; i < bytesCompletos; i++) {
                if (ipBytes[i] != redBytes[i]) return false;
            }
            if (bitsRestantes > 0) {
                int mascara = 0xFF << (8 - bitsRestantes);
                if ((ipBytes[bytesCompletos] & mascara)
                        != (redBytes[bytesCompletos] & mascara)) {
                    return false;
                }
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static String extraerBaseDeUrl(String url) {
        int esquema = url.indexOf("://");
        if (esquema < 0) return null;
        int barra = url.indexOf('/', esquema + 3);
        if (barra < 0) return null;
        int fin = url.indexOf('?', barra + 1);
        if (fin < 0) fin = url.length();
        String base = url.substring(barra + 1, fin).trim();
        int puntoYComa = base.indexOf(';');
        if (puntoYComa >= 0) base = base.substring(0, puntoYComa);
        return base;
    }
}
