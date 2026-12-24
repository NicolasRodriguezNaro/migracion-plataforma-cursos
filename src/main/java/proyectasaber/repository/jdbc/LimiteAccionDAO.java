package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * JAVA-02: limite de frecuencia atomico para acciones publicas que envian
 * correo.
 *
 * La comprobacion y el registro de los contadores se hacen en una sola
 * transaccion, con SELECT ... FOR UPDATE sobre las claves ordenadas. Asi dos
 * solicitudes concurrentes no pueden pasar el limite leyendo el contador
 * antes de que la otra lo incremente.
 */
public class LimiteAccionDAO {

    private static final class Regla {
        final String clave;
        final int max;
        final long ventanaMs;
        final long intervaloMinMs;

        Regla(String clave, int max, long ventanaMs, long intervaloMinMs) {
            this.clave = clave;
            this.max = max;
            this.ventanaMs = ventanaMs;
            this.intervaloMinMs = intervaloMinMs;
        }
    }

    public boolean permitirYRegistrar(String claveEmail, int maxEmail,
            long ventanaEmail, long intervaloEmail,
            String claveIp, int maxIp, long ventanaIp) throws SQLException {
        if (claveEmail == null || claveEmail.isEmpty()
                || claveIp == null || claveIp.isEmpty()) {
            return false;
        }
        List<Regla> reglas = new ArrayList<>();
        reglas.add(new Regla(claveEmail, maxEmail, ventanaEmail, intervaloEmail));
        reglas.add(new Regla(claveIp, maxIp, ventanaIp, 0L));
        // Orden estable para que dos transacciones bloqueen en el mismo orden.
        reglas.sort(Comparator.comparing(r -> r.clave));

        try (Connection conn = Conexion.getConnection()) {
            boolean auto = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                for (Regla r : reglas) {
                    try (PreparedStatement ps = conn.prepareStatement(
                            "INSERT IGNORE INTO intento_login "
                            + "(clave_intento_login, intentos_intento_login, "
                            + "primer_intento_login, ultimo_intento_login) "
                            + "VALUES (?, 0, NOW(), NOW())")) {
                        ps.setString(1, r.clave);
                        ps.executeUpdate();
                    }
                }

                boolean permitido = true;
                for (Regla r : reglas) {
                    int intentos = 0;
                    long segundos = Long.MAX_VALUE;
                    try (PreparedStatement ps = conn.prepareStatement(
                            "SELECT intentos_intento_login, "
                            + "TIMESTAMPDIFF(SECOND, ultimo_intento_login, NOW()) "
                            + "FROM intento_login WHERE clave_intento_login = ? "
                            + "FOR UPDATE")) {
                        ps.setString(1, r.clave);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) {
                                intentos = rs.getInt(1);
                                segundos = rs.getLong(2);
                                if (rs.wasNull()) segundos = Long.MAX_VALUE;
                            }
                        }
                    }
                    if (segundos < 0) segundos = 0;
                    boolean ok;
                    if (intentos <= 0) {
                        // Fila recien creada por INSERT IGNORE: es el primer
                        // intento y no debe quedar bloqueado por el intervalo.
                        ok = true;
                    } else if (r.intervaloMinMs > 0
                            && segundos < r.intervaloMinMs / 1000L) {
                        ok = false;
                    } else if (segundos > r.ventanaMs / 1000L) {
                        ok = true;
                    } else {
                        ok = intentos < r.max;
                    }
                    if (!ok) {
                        permitido = false;
                        break;
                    }
                }

                if (!permitido) {
                    conn.rollback();
                    return false;
                }

                for (Regla r : reglas) {
                    long ventanaSeg = Math.max(1L, r.ventanaMs / 1000L);
                    try (PreparedStatement ps = conn.prepareStatement(
                            "UPDATE intento_login SET "
                            + "intentos_intento_login = IF("
                            + "TIMESTAMPDIFF(SECOND, ultimo_intento_login, NOW()) > ?, "
                            + "1, intentos_intento_login + 1), "
                            + "primer_intento_login = IF("
                            + "TIMESTAMPDIFF(SECOND, ultimo_intento_login, NOW()) > ?, "
                            + "NOW(), primer_intento_login), "
                            + "ultimo_intento_login = NOW() "
                            + "WHERE clave_intento_login = ?")) {
                        ps.setLong(1, ventanaSeg);
                        ps.setLong(2, ventanaSeg);
                        ps.setString(3, r.clave);
                        ps.executeUpdate();
                    }
                }
                conn.commit();
                return true;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(auto);
            }
        }
    }
}
