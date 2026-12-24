package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.*;

/**
 * Indicadores globales del sistema para el resumen del administrador (CU-048).
 * Solo lectura; si la base falla devuelve ceros.
 */
public class ResumenGlobalDAO {

    public static class Resumen {
        public int usuarios;
        public int cursosActivos;
        public int inscripciones;
        public int certificados;
    }

    public Resumen obtener() {
        Resumen r = new Resumen();
        try (Connection conn = Conexion.getConnection()) {
            r.usuarios = contar(conn, "SELECT COUNT(*) FROM usuario");
            r.cursosActivos = contar(conn, "SELECT COUNT(*) FROM curso WHERE activo_curso = 1");
            r.inscripciones = contar(conn, "SELECT COUNT(*) FROM inscripcion");
            r.certificados = contar(conn, "SELECT COUNT(*) FROM certificado");
        } catch (Exception e) {
            System.err.println("Error en resumen global: " + e.getMessage());
        }
        return r;
    }

    private int contar(Connection conn, String sql) {
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (Exception e) {
            System.err.println("Error contando en resumen global: " + e.getMessage());
        }
        return 0;
    }
}
