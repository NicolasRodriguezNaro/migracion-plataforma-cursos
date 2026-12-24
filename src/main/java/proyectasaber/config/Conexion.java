package proyectasaber.config;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import javax.sql.DataSource;

/**
 * Punto unico de acceso JDBC usado por los repositorios.
 *
 * Las conexiones salen ahora del pool HikariCP configurado por Spring
 * (DataSourceConfig) en lugar de abrirse con DriverManager en cada llamada.
 * Se conservan las mismas validaciones y mensajes de error.
 */
public class Conexion {

    // Ultimo error de conexion registrado, para poder mostrar un mensaje claro.
    private static volatile String ultimoError = null;
    private static volatile DataSource dataSource = null;

    public static void setDataSource(DataSource ds) {
        dataSource = ds;
    }

    public static Connection conexionDirecta() {
        if (!ConfiguracionBD.estaConfigurada()) {
            ultimoError = "La aplicacion no esta configurada. Crea el archivo .env "
                    + "con DB_HOST, DB_NAME y DB_USER.";
            return null;
        }
        DataSource ds = dataSource;
        if (ds == null) {
            ultimoError = "El pool de conexiones no esta inicializado. "
                    + "Revisa la configuracion de la base de datos.";
            return null;
        }
        try {
            return ds.getConnection();
        } catch (SQLException e) {
            ultimoError = "No se pudo conectar a la base de datos configurada en "
                    + ConfiguracionBD.NOMBRE_ARCHIVO + ". Revisa servidor, puerto, nombre, "
                    + "usuario y clave. Detalle: " + e.getMessage();
            System.err.println(ultimoError);
        }
        return null;
    }

    /**
     * Obtiene una conexion a la base configurada en el archivo .env.
     *
     * Si no hay base de datos disponible lanza SinConexionException con un
     * mensaje legible, en lugar de devolver null. Devolver null provocaba que
     * todos los DAOs terminaran en NullPointerException al usar la config.
     */
    public static Connection getConnection() {
        Connection conn = conexionDirecta();
        if (conn == null) {
            if (ultimoError == null) {
                ultimoError = "No se pudo conectar a la base de datos configurada en "
                        + ConfiguracionBD.NOMBRE_ARCHIVO + ".";
            }
            throw new SinConexionException(ultimoError);
        }

        // Verifica que se haya abierto la base esperada (por si la URL apunta a otra).
        String esperada = ConfiguracionBD.getNombreBD();
        if (esperada != null && !esperada.isEmpty()) {
            try {
                String actual = conn.getCatalog();
                if (actual != null && !actual.equalsIgnoreCase(esperada)) {
                    cerrar(conn);
                    ultimoError = "La conexion se establecio, pero la base activa es '" + actual
                            + "' y se esperaba '" + esperada + "'. Revisa db.nombre o db.url en "
                            + ConfiguracionBD.NOMBRE_ARCHIVO + ".";
                    System.err.println(ultimoError);
                    throw new SinConexionException(ultimoError);
                }
            } catch (SQLException e) {
                System.err.println("No se pudo validar la base de datos activa: "
                        + e.getMessage());
            }
        }

        // La URL JDBC declara serverTimezone=UTC y el pool fija la sesion a UTC
        // en connectionInitSql. Se mantiene el SET como salvaguarda.
        try (Statement st = conn.createStatement()) {
            st.execute("SET time_zone = '+00:00'");
        } catch (SQLException e) {
            System.err.println("No se pudo fijar time_zone UTC en la sesion MySQL: " + e.getMessage());
        }

        ultimoError = null;
        return conn;
    }

    public static void cerrar(Connection conn) {
        if (conn != null) {
            try {
                if (!conn.isClosed()) {
                    conn.close();
                }
            } catch (SQLException e) {
                System.err.println("Error al cerrar conexion: " + e.getMessage());
            }
        }
    }

    /** Mensaje del ultimo fallo de conexion, o null si la ultima conexion fue correcta. */
    public static String getUltimoError() {
        return ultimoError;
    }

    public static void limpiarError() {
        ultimoError = null;
    }
}
