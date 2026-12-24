package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * JAVA-01/JAVA-02: limite de intentos de login persistido en MySQL.
 *
 * Las comparaciones de tiempo se hacen en SQL con NOW()/TIMESTAMPDIFF para
 * no depender de la zona horaria del JVM ni de serverTimezone. La tabla guarda
 * tres tipos de contadores: cuenta+IP, cuenta global e IP global.
 *
 * Los contadores se registran despues de una contrasena incorrecta y no se
 * consultan antes de PBKDF2. Una contrasena correcta siempre puede iniciar
 * sesion y limpia los tres contadores. El control de concurrencia de PBKDF2
 * se hace en UsuarioServlet con un semaforo global.
 */
public class IntentoLoginDAO {

    /**
     * JAVA-02: los errores de SQL no se ignoran. El llamador debe fallar
     * cerrado (503) si el limite no se puede verificar.
     */
    public boolean estaBloqueado(String clave, int maxIntentos, long ventanaMs)
            throws SQLException {
        if (clave == null || clave.isEmpty()) return false;
        try (Connection conn = Conexion.getConnection()) {
            return estaBloqueado(conn, clave, maxIntentos, ventanaMs);
        }
    }

    /**
     * JAVA-02: registra un fallo en una conexion propia. Se conserva para
     * otros usos; el login usa registrarFallosYEstaBloqueado para actualizar
     * los tres contadores dentro de una misma transaccion.
     */
    public void registrarFallo(String clave, long ventanaMs) throws SQLException {
        if (clave == null || clave.isEmpty()) return;
        try (Connection conn = Conexion.getConnection()) {
            registrarFallo(conn, clave, Math.max(1L, ventanaMs / 1000L));
        }
    }

    /**
     * JAVA-01/JAVA-02: registra los tres fallos y comprueba los tres limites
     * en una sola transaccion. Devuelve true si algun contador quedo bloqueado.
     * No se invoca antes de PBKDF2: una contrasena correcta no pasa por aqui.
     */
    public boolean registrarFallosYEstaBloqueado(String claveLocal, String claveCuenta,
            String claveIp, int maxLocal, int maxCuenta, int maxIp, long ventanaMs)
            throws SQLException {
        long ventanaSeg = Math.max(1L, ventanaMs / 1000L);
        try (Connection conn = Conexion.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // Orden fijo para evitar deadlocks entre solicitudes de login.
                registrarFallo(conn, claveLocal, ventanaSeg);
                registrarFallo(conn, claveCuenta, ventanaSeg);
                registrarFallo(conn, claveIp, ventanaSeg);
                boolean bloqueado = estaBloqueado(conn, claveLocal, maxLocal, ventanaMs)
                        || estaBloqueado(conn, claveCuenta, maxCuenta, ventanaMs)
                        || estaBloqueado(conn, claveIp, maxIp, ventanaMs);
                conn.commit();
                return bloqueado;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    private boolean estaBloqueado(Connection conn, String clave, int maxIntentos,
            long ventanaMs) throws SQLException {
        if (clave == null || clave.isEmpty()) return false;
        String sql = "SELECT intentos_intento_login, "
                + "TIMESTAMPDIFF(SECOND, ultimo_intento_login, NOW()) "
                + "FROM intento_login WHERE clave_intento_login = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, clave);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return false;
                int intentos = rs.getInt(1);
                long segundos = rs.getLong(2);
                if (rs.wasNull() || segundos < 0) return false;
                if (segundos > ventanaMs / 1000L) return false;
                return intentos >= maxIntentos;
            }
        }
    }

    private void registrarFallo(Connection conn, String clave, long ventanaSeg)
            throws SQLException {
        if (clave == null || clave.isEmpty()) return;
        String sql = "INSERT INTO intento_login "
                + "(clave_intento_login, intentos_intento_login, primer_intento_login, ultimo_intento_login) "
                + "VALUES (?, 1, NOW(), NOW()) "
                + "ON DUPLICATE KEY UPDATE "
                + "intentos_intento_login = IF(TIMESTAMPDIFF(SECOND, ultimo_intento_login, NOW()) > ?, "
                + "  1, intentos_intento_login + 1), "
                + "primer_intento_login = IF(TIMESTAMPDIFF(SECOND, ultimo_intento_login, NOW()) > ?, "
                + "  NOW(), primer_intento_login), "
                + "ultimo_intento_login = NOW()";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, clave);
            ps.setLong(2, ventanaSeg);
            ps.setLong(3, ventanaSeg);
            ps.executeUpdate();
        }
    }

    public void limpiar(String clave) {
        if (clave == null || clave.isEmpty()) return;
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "DELETE FROM intento_login WHERE clave_intento_login = ?")) {
            ps.setString(1, clave);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[IntentoLogin] No se pudo limpiar el intento: " + e.getMessage());
        }
    }

    public void limpiarAntiguos(long antiguedadMs) {
        long antiguedadSeg = Math.max(1L, antiguedadMs / 1000L);
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "DELETE FROM intento_login "
                     + "WHERE TIMESTAMPDIFF(SECOND, ultimo_intento_login, NOW()) > ?")) {
            ps.setLong(1, antiguedadSeg);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[IntentoLogin] No se pudo limpiar intentos antiguos: "
                    + e.getMessage());
        }
    }
}
