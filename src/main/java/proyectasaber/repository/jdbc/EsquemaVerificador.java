package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

/**
 * SQL-001/002/003: comprobaciones del esquema instalado.
 *
 * - Motor: MySQL 8.0.16 o superior (no MariaDB), igual que sql/bd_curso.sql.
 * - Version del esquema registrada en la tabla esquema_version.
 * - Presencia de los triggers que garantizan la integridad de roles,
 *   la clave anti-duplicado de suscripciones y la coherencia de versiones.
 *
 * Solo lee information_schema; nunca modifica la base.
 */
public final class EsquemaVerificador {

    private static final Logger LOG = Logger.getLogger(EsquemaVerificador.class.getName());

    /** Version que esperan este codigo y sql/actualizar_esquema.sql. */
    public static final int VERSION_ESPERADA = 8;

    public static final String SCRIPT_ACTUALIZACION = "sql/actualizar_esquema.sql";

    /** Triggers definidos en sql/bd_curso.sql. */
    public static final String[] TRIGGERS_REQUERIDOS = {
        "trg_administrador_rol_bi", "trg_administrador_rol_bu",
        "trg_autodidacta_rol_bi", "trg_autodidacta_rol_bu",
        "trg_docente_rol_bi", "trg_docente_rol_bu",
        "trg_estudiante_rol_bi", "trg_estudiante_rol_bu",
        "trg_suscripcion_clave_bi", "trg_suscripcion_clave_bu",
        "trg_usuario_rol_bu",
        "trg_tema_completado_version_bi", "trg_tema_completado_version_bu",
        "trg_certificado_version_bi", "trg_certificado_version_bu",
        "trg_resultado_evaluacion_version_bi", "trg_resultado_evaluacion_version_bu",
        "trg_sesion_oral_version_bi", "trg_sesion_oral_version_bu",
        "trg_inscripcion_version_bu", "trg_evaluacion_tema_bu",
        "trg_tema_modulo_bu", "trg_modulo_version_bu",
        "trg_curso_version_curso_bu"
    };

    private EsquemaVerificador() {
    }

    /**
     * Devuelve null si el motor es compatible; si no, un mensaje legible.
     */
    public static String errorVersionMotor(Connection conn) throws SQLException {
        String version;
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT VERSION()")) {
            version = rs.next() ? rs.getString(1) : "";
        }
        DatabaseMetaData md = conn.getMetaData();
        String producto = md.getDatabaseProductName();
        String v = version == null ? "" : version;
        if (v.toLowerCase(Locale.ROOT).contains("mariadb")
                || (producto != null && producto.toLowerCase(Locale.ROOT).contains("mariadb"))) {
            return "ProyectaSaber requiere MySQL 8.0.16 o superior; MariaDB no esta soportado (servidor: "
                    + v + ").";
        }
        int[] partes = new int[3];
        String[] trozos = v.split("[^0-9]+");
        int n = 0;
        for (String t : trozos) {
            if (t.isEmpty()) continue;
            if (n >= 3) break;
            try {
                partes[n++] = Integer.parseInt(t);
            } catch (NumberFormatException e) {
                break;
            }
        }
        if (n == 0) {
            partes[0] = md.getDatabaseMajorVersion();
            partes[1] = md.getDatabaseMinorVersion();
        }
        boolean antigua = partes[0] < 8
                || (partes[0] == 8 && partes[1] == 0 && partes[2] < 16);
        if (antigua) {
            return "ProyectaSaber requiere MySQL 8.0.16 o superior (servidor: " + v + ").";
        }
        return null;
    }

    /** Version registrada en esquema_version, o 0 si la tabla no existe. */
    public static int versionActual(Connection conn) throws SQLException {
        if (!EsquemaUtil.existeTabla(conn, "esquema_version")) return 0;
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COALESCE(MAX(version), 0) FROM esquema_version")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    /**
     * Triggers requeridos que faltan. Devuelve una lista vacia si estan
     * todos, o null si no es posible verificarlo: MySQL solo muestra filas de
     * information_schema.TRIGGERS a cuentas con privilegio TRIGGER, y la
     * cuenta de la aplicacion solo tiene SELECT/INSERT/UPDATE/DELETE.
     * En ese caso la garantia es esquema_version, que actualizar_esquema.sql
     * solo registra despues de comprobar los triggers con una cuenta DDL.
     */
    public static List<String> triggersFaltantes(Connection conn) throws SQLException {
        List<String> faltan = triggersNoVisibles(conn);
        if (faltan.size() == TRIGGERS_REQUERIDOS.length) return null;
        return faltan;
    }

    /**
     * Problema de integridad del esquema, o null si todo esta bien.
     */
    public static String problemaIntegridad(Connection conn) throws SQLException {
        List<String> faltan = triggersFaltantes(conn);
        if (faltan != null && !faltan.isEmpty()) {
            return "Faltan triggers de integridad en la base de datos: " + String.join(", ", faltan)
                    + ". Ejecuta " + SCRIPT_ACTUALIZACION + " antes de continuar.";
        }
        int version = versionActual(conn);
        if (version < VERSION_ESPERADA) {
            return "El esquema de la base esta en la version " + version + " y se requiere la "
                    + VERSION_ESPERADA + ". Ejecuta " + SCRIPT_ACTUALIZACION
                    + " con una cuenta administradora de MySQL antes de continuar.";
        }
        return null;
    }

    private static List<String> triggersNoVisibles(Connection conn) throws SQLException {
        Set<String> existentes = new HashSet<>();
        String sql = "SELECT TRIGGER_NAME FROM information_schema.TRIGGERS "
                + "WHERE TRIGGER_SCHEMA = DATABASE()";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                existentes.add(rs.getString(1).toLowerCase(Locale.ROOT));
            }
        }
        List<String> faltan = new ArrayList<>();
        for (String t : TRIGGERS_REQUERIDOS) {
            if (!existentes.contains(t)) faltan.add(t);
        }
        return faltan;
    }

    /**
     * Revision al arrancar: solo registra advertencias, nunca bloquea la
     * aplicacion ni lanza excepciones.
     */
    public static void verificarAlArrancar() {
        if (!proyectasaber.config.ConfiguracionBD.estaConfigurada()) return;
        try (Connection conn = Conexion.getConnection()) {
            String motor = errorVersionMotor(conn);
            if (motor != null) LOG.warning(motor);

            int version = versionActual(conn);
            if (version < VERSION_ESPERADA) {
                LOG.warning("El esquema de la base esta en la version " + version
                        + " y la aplicacion espera la " + VERSION_ESPERADA
                        + ". Ejecute " + SCRIPT_ACTUALIZACION + ".");
            }
            List<String> faltan = triggersFaltantes(conn);
            if (faltan != null && !faltan.isEmpty()) {
                LOG.severe("Faltan " + faltan.size() + " triggers de integridad en la base: "
                        + String.join(", ", faltan) + ". Ejecute " + SCRIPT_ACTUALIZACION + ".");
            } else if (version >= VERSION_ESPERADA && motor == null) {
                LOG.info("Esquema verificado: version " + version
                        + (faltan == null
                                ? " (triggers certificados por " + SCRIPT_ACTUALIZACION + ")."
                                : ", " + TRIGGERS_REQUERIDOS.length + " triggers presentes."));
            }
        } catch (Exception e) {
            LogUtil.advertencia(LOG, "No se pudo verificar el esquema al arrancar", e);
        }
    }
}
