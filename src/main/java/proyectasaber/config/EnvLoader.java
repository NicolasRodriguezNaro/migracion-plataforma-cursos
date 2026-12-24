package proyectasaber.config;

import jakarta.servlet.ServletContext;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;

/**
 * Lectura del archivo .env de ProyectaSaber.
 *
 * El .env vive fuera del WAR. Se busca, en este orden:
 *   1. -Dmicursos.env=/ruta/.env o la variable de entorno MICURSOS_ENV
 *   2. .env en el directorio actual o en sus padres (hasta 4 niveles)
 *   3. .env junto a la aplicacion desplegada o en sus padres
 *   4. $CATALINA_BASE/conf/.env
 *   5. $CATALINA_BASE/.env
 *   6. $HOME/.micursos/.env
 *
 * Las variables de entorno del sistema con los mismos nombres tienen
 * prioridad sobre el archivo (se aplican en ConfiguracionBD.cargar).
 */
public final class EnvLoader {

    /** Claves reconocidas. Se usan tambien para leer variables del sistema. */
    public static final String[] CLAVES = {
        "DB_URL", "DB_HOST", "DB_PORT", "DB_NAME", "DB_USER", "DB_PASSWORD",
        "DB_SSL_MODE", "DB_TRUSTSTORE_URL", "DB_TRUSTSTORE_PASSWORD",
        "DB_TRUSTSTORE_TYPE",
        "SECRETS_MASTER_KEY", "URL_SIGNING_KEY",
        "APP_URL_BASE", "APP_HOSTS",
        "HTTPS_FORCE", "HTTPS_PORT", "PROXY_TRUSTED", "PROXY_LIST",
        "MAIL_MODE", "MAIL_PROVIDER", "MAIL_FROM", "MAIL_VERIFY_ROLES",
        "BREVO_API_KEY"
    };

    private static final String NOMBRE = ".env";
    private static final int MAX_PADRES = 4;

    private EnvLoader() {
    }

    /** Primer .env legible segun el orden de busqueda, o null. */
    public static File buscar(ServletContext contexto) {
        List<File> candidatos = new ArrayList<>();

        String configurado = System.getProperty("micursos.env");
        if (configurado != null && !configurado.trim().isEmpty()) {
            candidatos.add(new File(configurado.trim()));
        }
        String variable = System.getenv("MICURSOS_ENV");
        if (variable != null && !variable.trim().isEmpty()) {
            candidatos.add(new File(variable.trim()));
        }

        agregarPadres(candidatos, new File(".").getAbsoluteFile(), MAX_PADRES);
        if (contexto != null) {
            try {
                String raiz = contexto.getRealPath("/");
                if (raiz != null && !raiz.trim().isEmpty()) {
                    agregarPadres(candidatos, new File(raiz), MAX_PADRES);
                }
            } catch (Exception e) {
                // Sin ruta real (WAR cerrado): se usan las demas ubicaciones.
            }
        }

        String catalina = System.getProperty("catalina.base");
        if (catalina != null && !catalina.trim().isEmpty()) {
            File base = new File(catalina.trim());
            candidatos.add(new File(base, "conf" + File.separator + NOMBRE));
            candidatos.add(new File(base, NOMBRE));
        }
        String home = System.getProperty("user.home");
        if (home != null && !home.trim().isEmpty()) {
            candidatos.add(new File(home, ".micursos" + File.separator + NOMBRE));
            candidatos.add(new File(home, NOMBRE));
        }

        Set<String> vistos = new LinkedHashSet<>();
        for (File candidato : candidatos) {
            File absoluto;
            try {
                absoluto = candidato.getCanonicalFile();
            } catch (IOException e) {
                absoluto = candidato.getAbsoluteFile();
            }
            if (!vistos.add(absoluto.getPath())) continue;
            if (absoluto.isFile() && absoluto.canRead()) return absoluto;
        }
        return null;
    }

    /** Lee el archivo .env. No falla por lineas invalidas: las advierte y sigue. */
    public static Properties cargar(File archivo) throws IOException {
        Properties p = new Properties();
        String texto = new String(Files.readAllBytes(archivo.toPath()), StandardCharsets.UTF_8);
        if (!texto.isEmpty() && texto.charAt(0) == '\uFEFF') texto = texto.substring(1);
        String[] lineas = texto.split("\\r?\\n", -1);
        for (int i = 0; i < lineas.length; i++) {
            String linea = lineas[i].trim();
            if (linea.isEmpty() || linea.startsWith("#")) continue;
            if (linea.startsWith("export ")) linea = linea.substring("export ".length()).trim();
            int igual = linea.indexOf('=');
            if (igual <= 0) {
                System.err.println("[EnvLoader] Linea ignorada en " + archivo.getName()
                        + ":" + (i + 1) + " (formato no valido)");
                continue;
            }
            String clave = linea.substring(0, igual).trim();
            String valor = linea.substring(igual + 1).trim();
            if (!clave.matches("[A-Za-z_][A-Za-z0-9_.]*")) {
                System.err.println("[EnvLoader] Clave ignorada en " + archivo.getName()
                        + ":" + (i + 1));
                continue;
            }
            p.setProperty(clave, interpretarValor(valor));
        }
        return p;
    }

    private static String interpretarValor(String valor) {
        if (valor == null) return "";
        String v = valor.trim();
        if (v.length() >= 2 && v.charAt(0) == '"' && v.charAt(v.length() - 1) == '"') {
            return desescapar(v.substring(1, v.length() - 1));
        }
        if (v.length() >= 2 && v.charAt(0) == '\'' && v.charAt(v.length() - 1) == '\'') {
            return v.substring(1, v.length() - 1);
        }
        int comentario = v.indexOf(" #");
        if (comentario >= 0) v = v.substring(0, comentario).trim();
        return v;
    }

    private static String desescapar(String v) {
        StringBuilder sb = new StringBuilder(v.length());
        for (int i = 0; i < v.length(); i++) {
            char c = v.charAt(i);
            if (c == '\\' && i + 1 < v.length()) {
                char s = v.charAt(i + 1);
                if (s == 'n') { sb.append('\n'); i++; continue; }
                if (s == 'r') { sb.append('\r'); i++; continue; }
                if (s == 't') { sb.append('\t'); i++; continue; }
                if (s == '"' || s == '\\') { sb.append(s); i++; continue; }
            }
            sb.append(c);
        }
        return sb.toString();
    }

    private static void agregarPadres(List<File> candidatos, File desde, int niveles) {
        File actual = desde;
        for (int i = 0; actual != null && i <= niveles; i++) {
            candidatos.add(new File(actual, NOMBRE));
            actual = actual.getParentFile();
        }
    }
}
