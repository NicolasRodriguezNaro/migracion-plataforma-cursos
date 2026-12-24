package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import proyectasaber.domain.SecretosUtil;
import proyectasaber.service.ServicioPagosWompi;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

public class ServicioPagosWompiDAO {

    private static final Logger LOG = Logger.getLogger(ServicioPagosWompiDAO.class.getName());

    private static final String CAMPOS = "id_servicio_pagos_wompi, proveedor_servicio_pagos_wompi, "
            + "url_base_servicio_pagos_wompi, public_key_servicio_pagos_wompi, "
            + "private_key_cifrada_servicio_pagos_wompi, integrity_secret_cifrado_servicio_pagos_wompi, "
            + "events_secret_cifrado_servicio_pagos_wompi, activo_servicio_pagos_wompi";

    public ServicioPagosWompi buscar() {
        String sql = "SELECT " + CAMPOS + " FROM servicio_pagos_wompi ORDER BY id_servicio_pagos_wompi LIMIT 1";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return mapear(rs);
        } catch (SQLException e) {
            LogUtil.error(LOG, "ServicioPagosWompiDAO.buscar", e);
        }
        return null;
    }

    public ServicioPagosWompi buscarPorId(int idServicioPagosWompi) {
        String sql = "SELECT " + CAMPOS + " FROM servicio_pagos_wompi WHERE id_servicio_pagos_wompi = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idServicioPagosWompi);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapear(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "ServicioPagosWompiDAO.buscarPorId", e);
        }
        return null;
    }

    public List<ServicioPagosWompi> listarTodos() {
        List<ServicioPagosWompi> lista = new ArrayList<>();
        String sql = "SELECT " + CAMPOS + " FROM servicio_pagos_wompi";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapear(rs));
        } catch (SQLException e) {
            LogUtil.error(LOG, "ServicioPagosWompiDAO.listarTodos", e);
        }
        return lista;
    }

    public boolean guardar(ServicioPagosWompi s) {
        if (s == null) return false;
        if (s.getIdServicioPagosWompi() > 0) {
            return actualizarServicioPagosWompi(s);
        }
        ServicioPagosWompi existente = buscar();
        if (existente != null) {
            s.setIdServicioPagosWompi(existente.getIdServicioPagosWompi());
            return actualizarServicioPagosWompi(s);
        }
        return crearServicioPagosWompi(s);
    }

    public boolean crearServicioPagosWompi(ServicioPagosWompi s) {
        String sql = "INSERT INTO servicio_pagos_wompi (proveedor_servicio_pagos_wompi, "
                + "url_base_servicio_pagos_wompi, public_key_servicio_pagos_wompi, "
                + "private_key_cifrada_servicio_pagos_wompi, integrity_secret_cifrado_servicio_pagos_wompi, "
                + "events_secret_cifrado_servicio_pagos_wompi, activo_servicio_pagos_wompi) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, s.proveedorServicioPagosWompi);
            ps.setString(2, s.urlBaseServicioPagosWompi);
            ps.setString(3, cifrar(s.publicKey));
            ps.setString(4, cifrar(s.privateKey));
            ps.setString(5, cifrar(s.integritySecret));
            ps.setString(6, cifrar(s.eventsSecret));
            ps.setBoolean(7, s.activo);
            int filas = ps.executeUpdate();
            if (filas > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) s.setIdServicioPagosWompi(keys.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "ServicioPagosWompiDAO.crearServicioPagosWompi", e);
        }
        return false;
    }

    public boolean actualizarServicioPagosWompi(ServicioPagosWompi s) {
        String sql = "UPDATE servicio_pagos_wompi SET proveedor_servicio_pagos_wompi = ?, "
                + "url_base_servicio_pagos_wompi = ?, public_key_servicio_pagos_wompi = ?, "
                + "private_key_cifrada_servicio_pagos_wompi = ?, integrity_secret_cifrado_servicio_pagos_wompi = ?, "
                + "events_secret_cifrado_servicio_pagos_wompi = ?, activo_servicio_pagos_wompi = ? "
                + "WHERE id_servicio_pagos_wompi = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, s.proveedorServicioPagosWompi);
            ps.setString(2, s.urlBaseServicioPagosWompi);
            ps.setString(3, cifrar(s.publicKey));
            ps.setString(4, cifrar(s.privateKey));
            ps.setString(5, cifrar(s.integritySecret));
            ps.setString(6, cifrar(s.eventsSecret));
            ps.setBoolean(7, s.activo);
            ps.setInt(8, s.getIdServicioPagosWompi());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "ServicioPagosWompiDAO.actualizarServicioPagosWompi", e);
        }
        return false;
    }

    public boolean eliminarServicioPagosWompi(int idServicioPagosWompi) {
        String sql = "DELETE FROM servicio_pagos_wompi WHERE id_servicio_pagos_wompi = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idServicioPagosWompi);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "ServicioPagosWompiDAO.eliminarServicioPagosWompi", e);
        }
        return false;
    }

    private ServicioPagosWompi mapear(ResultSet rs) throws SQLException {
        ServicioPagosWompi s = ServicioPagosWompi.vacio();
        s.setIdServicioPagosWompi(rs.getInt("id_servicio_pagos_wompi"));
        s.proveedorServicioPagosWompi = rs.getString("proveedor_servicio_pagos_wompi");
        s.urlBaseServicioPagosWompi = rs.getString("url_base_servicio_pagos_wompi");
        s.publicKey = descifrar(rs.getString("public_key_servicio_pagos_wompi"));
        s.privateKey = descifrar(rs.getString("private_key_cifrada_servicio_pagos_wompi"));
        s.integritySecret = descifrar(rs.getString("integrity_secret_cifrado_servicio_pagos_wompi"));
        s.eventsSecret = descifrar(rs.getString("events_secret_cifrado_servicio_pagos_wompi"));
        s.activo = rs.getBoolean("activo_servicio_pagos_wompi");
        return s;
    }

    private String cifrar(String valor) {
        if (valor == null || valor.trim().isEmpty()) return null;
        return SecretosUtil.cifrar(valor.trim());
    }

    private String descifrar(String valor) {
        if (valor == null || valor.isEmpty()) return "";
        return SecretosUtil.descifrar(valor);
    }
}
