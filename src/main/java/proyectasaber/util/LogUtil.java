package proyectasaber.util;

import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * JAVA-001: registro controlado de excepciones.
 *
 * En nivel SEVERE solo se escribe el contexto, el tipo de excepcion y, para
 * errores SQL, el SQLState y el codigo del motor. El mensaje de la excepcion
 * no se registra porque MySQL incluye valores de datos (por ejemplo
 * "Duplicate entry 'correo@...'"). La traza completa se emite solo en FINE,
 * desactivado por defecto; se habilita en logging.properties para depurar.
 */
public final class LogUtil {

    private LogUtil() {
    }

    public static void error(Logger log, String contexto, Throwable e) {
        registrar(log, Level.SEVERE, contexto, e);
    }

    public static void advertencia(Logger log, String contexto, Throwable e) {
        registrar(log, Level.WARNING, contexto, e);
    }

    public static void registrar(Logger log, Level nivel, String contexto, Throwable e) {
        if (log == null) return;
        if (log.isLoggable(nivel)) {
            log.log(nivel, resumen(contexto, e));
        }
        if (e != null && log.isLoggable(Level.FINE)) {
            log.log(Level.FINE, "Detalle tecnico: " + contexto, e);
        }
    }

    static String resumen(String contexto, Throwable e) {
        StringBuilder sb = new StringBuilder(96);
        sb.append(contexto == null ? "Error" : contexto);
        if (e == null) return sb.toString();
        sb.append(": ").append(e.getClass().getSimpleName());
        Throwable t = e;
        int profundidad = 0;
        while (t != null && profundidad < 5) {
            if (t instanceof SQLException) {
                SQLException s = (SQLException) t;
                sb.append(" [SQLState=").append(s.getSQLState())
                        .append(", codigo=").append(s.getErrorCode()).append(']');
                break;
            }
            t = t.getCause();
            profundidad++;
        }
        return sb.toString();
    }
}
