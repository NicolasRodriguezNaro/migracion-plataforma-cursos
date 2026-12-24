package proyectasaber.repository.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Utilidades de esquema compartidas por los DAO.
 *
 * Sirve para comprobar si una tabla ya existe antes de ejecutar un
 * CREATE TABLE IF NOT EXISTS. En MySQL, CREATE TABLE IF NOT EXISTS exige el
 * privilegio CREATE aunque la tabla ya exista; en un hosting restringido eso
 * puede desactivar funciones que solo necesitan SELECT/INSERT/UPDATE/DELETE.
 */
final class EsquemaUtil {

    private EsquemaUtil() {
    }

    static boolean existeTabla(Connection conn, String tabla) throws SQLException {
        String sql = "SELECT COUNT(*) FROM information_schema.TABLES "
                + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tabla);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }
}
