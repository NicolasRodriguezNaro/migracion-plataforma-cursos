package proyectasaber.config;

/**
 * Se lanza cuando no hay conexion con la base de datos configurada.
 *
 * Antes, Conexion.getConnection() devolvia null y cada DAO terminaba en
 * NullPointerException (Cannot invoke java.sql.Connection.prepareStatement
 * because conn is null), lo que mostraba un mensaje tecnico al usuario.
 *
 * Al ser una excepcion no verificada, los DAOs no la silencian y llega hasta
 * el servlet, que ya responde con {"error": ...} usando el mensaje de aqui.
 */
public class SinConexionException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public static final String MENSAJE_POR_DEFECTO =
            "No se pudo conectar a la base de datos. Revisa el archivo .env "
          + "(DB_HOST, DB_PORT, DB_NAME, DB_USER y DB_PASSWORD) "
          + "y que el servidor MySQL este disponible.";

    public SinConexionException() {
        super(MENSAJE_POR_DEFECTO);
    }

    public SinConexionException(String mensaje) {
        super(mensaje);
    }
}
