package proyectasaber.service;

import proyectasaber.config.Conexion;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import proyectasaber.domain.SecretosUtil;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

/**
 * JAVA-002: migra secretos heredados en texto plano a AES-GCM.
 * Revisa las tablas de configuracion y cifra los valores que no
 * tengan el prefijo enc:v1:. Solo cuenta filas, nunca registra valores.
 */
public final class SecretosMigracion {

    private static final Logger LOG = Logger.getLogger(SecretosMigracion.class.getName());

    private SecretosMigracion() {
    }

    public static class Resultado {
        public int ia;
        public int wompiPrivada;
        public int wompiIntegridad;
        public int wompiEventos;
        public int total() { return ia + wompiPrivada + wompiIntegridad + wompiEventos; }
    }

    public static Resultado migrar() throws Exception {
        Resultado r = new Resultado();
        try (Connection conn = Conexion.getConnection()) {
            conn.setAutoCommit(false);
            try {
                r.ia = migrarColumna(conn, "configuracion_sistema",
                        "id_configuracion_sistema", "api_key_ia_configuracion_sistema");
                r.wompiPrivada = migrarColumna(conn, "servicio_pagos_wompi",
                        "id_servicio_pagos_wompi", "private_key_cifrada_servicio_pagos_wompi");
                r.wompiIntegridad = migrarColumna(conn, "servicio_pagos_wompi",
                        "id_servicio_pagos_wompi", "integrity_secret_cifrado_servicio_pagos_wompi");
                r.wompiEventos = migrarColumna(conn, "servicio_pagos_wompi",
                        "id_servicio_pagos_wompi", "events_secret_cifrado_servicio_pagos_wompi");
                conn.commit();
            } catch (Exception e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
        return r;
    }

    public static int contarPendientes() {
        int total = 0;
        try (Connection conn = Conexion.getConnection()) {
            total += contar(conn, "configuracion_sistema", "api_key_ia_configuracion_sistema");
            total += contar(conn, "servicio_pagos_wompi", "private_key_cifrada_servicio_pagos_wompi");
            total += contar(conn, "servicio_pagos_wompi", "integrity_secret_cifrado_servicio_pagos_wompi");
            total += contar(conn, "servicio_pagos_wompi", "events_secret_cifrado_servicio_pagos_wompi");
        } catch (Exception e) {
            LogUtil.error(LOG, "SecretosMigracion.contarPendientes", e);
        }
        return total;
    }

    private static int contar(Connection conn, String tabla, String columna) throws Exception {
        String sql = "SELECT " + columna + " FROM " + tabla
                + " WHERE " + columna + " IS NOT NULL AND " + columna + " <> ''";
        int n = 0;
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String v = rs.getString(1);
                if (v != null && !v.isEmpty() && !SecretosUtil.esCifrado(v)) n++;
            }
        }
        return n;
    }

    private static int migrarColumna(Connection conn, String tabla, String pk, String columna) throws Exception {
        String sql = "SELECT " + pk + ", " + columna + " FROM " + tabla
                + " WHERE " + columna + " IS NOT NULL AND " + columna + " <> ''";
        int migrados = 0;
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int id = rs.getInt(1);
                String valor = rs.getString(2);
                if (valor == null || valor.isEmpty() || SecretosUtil.esCifrado(valor)) continue;
                String cifrado = SecretosUtil.cifrar(valor);
                try (PreparedStatement up = conn.prepareStatement(
                        "UPDATE " + tabla + " SET " + columna + " = ? WHERE " + pk + " = ?")) {
                    up.setString(1, cifrado);
                    up.setInt(2, id);
                    if (up.executeUpdate() > 0) migrados++;
                }
            }
        }
        return migrados;
    }
}
