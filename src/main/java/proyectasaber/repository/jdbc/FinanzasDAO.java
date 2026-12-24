package proyectasaber.repository.jdbc;

import proyectasaber.config.Conexion;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;
import proyectasaber.util.LogUtil;

/**
 * Acceso a datos de planes de creadores, suscripciones, ordenes de cursos,
 * metodos de cobro, libro de saldos y liquidaciones.
 */
public class FinanzasDAO {

    private static final Logger LOG = Logger.getLogger(FinanzasDAO.class.getName());
    private static final SecureRandom RANDOM = new SecureRandom();

    public static class PlanCreador {
        public int idPlan;
        public String codigo;
        public String nombre;
        public String descripcion;
        public BigDecimal precioMensual = BigDecimal.ZERO;
        public BigDecimal precioAnual = BigDecimal.ZERO;
        public String recaudo = "PLATAFORMA";
        public boolean activo;
        public int orden;
        public BigDecimal comisionDirecta = BigDecimal.ZERO;
        public BigDecimal comisionPlataforma = BigDecimal.ZERO;
    }

    public static class ReglaComision {
        public int idRegla;
        public int idPlan;
        public String origen;
        public BigDecimal porcentaje = BigDecimal.ZERO;
        public Timestamp vigenteDesde;
        public Timestamp vigenteHasta;
        public boolean activo;
    }

    public static class PerfilFinanciero {
        public int idUsuario;
        public String codigoDirecto;
        public LocalDate fechaAncla;
        public LocalDate ultimoCorte;
        public LocalDate proximoCorte;
        public int diasReserva = 7;
        public BigDecimal minimoPago = new BigDecimal("50000.00");
        public boolean pagoAutomatico;
    }

    public static class SuscripcionCreador {
        public int idSuscripcion;
        public int idUsuario;
        public int idPlan;
        public String planCodigo;
        public String planNombre;
        public String periodo;
        public java.util.Date fechaInicio;
        public java.util.Date fechaFin;
        public String estado;
        public boolean renovacionAutomatica;
        public boolean recordatorioEnviado;
    }

    public static class PagoSuscripcion {
        public int idPago;
        public int idSuscripcion;
        public BigDecimal monto = BigDecimal.ZERO;
        public String moneda = "COP";
        public String estado;
        public String referencia;
        public String transaccionWompi;
        public String metodo;
        public java.util.Date fechaPago;
    }

    public static class MetodoPago {
        public int idMetodo;
        public int idUsuario;
        public String tipo;
        public String banco;
        public String tipoCuenta;
        public String numeroCifrado;
        public String titularCifrado;
        public String tipoDocumento;
        public String documentoCifrado;
        public String ultimos4;
        public String estado;
        public boolean predeterminado;
        public String motivoRechazo;
    }

    public static class Orden {
        public int idOrden;
        public String referencia;
        public int idComprador;
        public BigDecimal total = BigDecimal.ZERO;
        public String estado;
        public String origen = "PLATAFORMA";
        public java.util.Date fechaCreacion;
        public java.util.Date fechaPago;
        public List<OrdenDetalle> detalles = new ArrayList<>();
    }

    public static class OrdenDetalle {
        public int idDetalle;
        public int idOrden;
        public int idCurso;
        public int idCursoVersion;
        public int idDocente;
        public String titulo;
        public BigDecimal precio = BigDecimal.ZERO;
        public String origen = "PLATAFORMA";
        public Integer idRegla;
        public BigDecimal porcentaje = BigDecimal.ZERO;
        public BigDecimal baseCalculo = BigDecimal.ZERO;
        public BigDecimal impuestos = BigDecimal.ZERO;
        public BigDecimal costoPasarela = BigDecimal.ZERO;
        public BigDecimal comision = BigDecimal.ZERO;
        public BigDecimal netoCreador = BigDecimal.ZERO;
        public Integer idInscripcion;
        public BigDecimal precioDetalle = BigDecimal.ZERO;
        public BigDecimal comisionDetalle = BigDecimal.ZERO;
        public BigDecimal otrosCostosDetalle = BigDecimal.ZERO;
    }

    public static class Movimiento {
        public long idMovimiento;
        public int idUsuario;
        public String tipo;
        public Integer idDetalle;
        public Integer idLiquidacion;
        public BigDecimal monto = BigDecimal.ZERO;
        public String estado;
        public String descripcion;
        public java.util.Date fechaCreacion;
        public java.util.Date fechaDisponible;
        public BigDecimal precioDetalle = BigDecimal.ZERO;
        public BigDecimal comisionDetalle = BigDecimal.ZERO;
        public BigDecimal otrosCostosDetalle = BigDecimal.ZERO;
    }

    public static class Liquidacion {
        public int idLiquidacion;
        public int idUsuario;
        public String nombreCreador;
        public String emailCreador;
        public LocalDate periodoInicio;
        public LocalDate periodoFin;
        public LocalDate fechaCorte;
        public BigDecimal bruto = BigDecimal.ZERO;
        public BigDecimal comisiones = BigDecimal.ZERO;
        public BigDecimal retenciones = BigDecimal.ZERO;
        public BigDecimal ajustes = BigDecimal.ZERO;
        public BigDecimal neto = BigDecimal.ZERO;
        public String estado;
        public Integer idPreparadoPor;
        public Integer idAprobadoPor;
        public Integer idPagadoPor;
        public Integer idMetodo;
        public String metodoResumen;
        public java.util.Date fechaCreacion;
        public java.util.Date fechaAprobacion;
        public java.util.Date fechaPago;
        public String referenciaPago;
        public String comprobante;
        public String observacion;
    }

    public String transaccionPagoOrden(Connection conn, int idOrden) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT transaccion_wompi_orden FROM pago_orden WHERE id_orden = ?")) {
            ps.setInt(1, idOrden);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    public boolean cancelarSuscripcionPendiente(Connection conn, int idSuscripcion) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE suscripcion_creador SET estado_suscripcion_creador = 'CANCELADA' "
                + "WHERE id_suscripcion_creador = ? AND estado_suscripcion_creador = 'PENDIENTE'")) {
            ps.setInt(1, idSuscripcion);
            return ps.executeUpdate() > 0;
        }
    }

    public List<MetodoPagoConCreador> listarMetodosPendientesVerificacion() {
        List<MetodoPagoConCreador> lista = new ArrayList<>();
        String sql = "SELECT mp.id_metodo_pago_creador, mp.id_usuario_creador, mp.tipo_metodo_creador, "
                + "mp.banco_metodo_creador, mp.tipo_cuenta_metodo_creador, mp.numero_cuenta_cifrado, "
                + "mp.titular_cifrado, mp.tipo_documento_titular, mp.documento_titular_cifrado, "
                + "mp.ultimos4_metodo_creador, mp.estado_metodo_creador, mp.predeterminado_metodo_creador, "
                + "mp.motivo_rechazo_metodo, u.nombre_usuario, u.email_usuario "
                + "FROM metodo_pago_creador mp JOIN usuario u ON u.id_usuario = mp.id_usuario_creador "
                + "WHERE mp.estado_metodo_creador = 'PENDIENTE' "
                + "ORDER BY mp.id_metodo_pago_creador";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                MetodoPagoConCreador m = new MetodoPagoConCreador();
                m.metodo = mapearMetodo(rs);
                m.creadorNombre = rs.getString("nombre_usuario");
                m.creadorEmail = rs.getString("email_usuario");
                lista.add(m);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.listarMetodosPendientesVerificacion", e);
        }
        return lista;
    }

    public static class MetodoPagoConCreador {
        public MetodoPago metodo;
        public String creadorNombre;
        public String creadorEmail;
    }

    public boolean existeMetodo(int id) {
        return buscarMetodo(id) != null;
    }

    public boolean existePagoSuscripcionAprobadoConTransaccion(String transaccion) {
        String sql = "SELECT 1 FROM pago_suscripcion_creador WHERE transaccion_wompi_creador = ? LIMIT 1";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, transaccion);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            return false;
        }
    }

    public static class EventoWompi {
        public long idEvento;
        public String clave;
        public boolean procesado;
        public String error;
    }

    // ---------------- Planes y reglas ----------------

    public List<PlanCreador> listarPlanes(boolean soloActivos) {
        List<PlanCreador> lista = new ArrayList<>();
        String sql = "SELECT id_plan_creador, codigo_plan_creador, nombre_plan_creador, "
                + "descripcion_plan_creador, precio_mensual_plan_creador, precio_anual_plan_creador, "
                + "recaudo_plan_creador, activo_plan_creador, orden_plan_creador FROM plan_creador "
                + (soloActivos ? "WHERE activo_plan_creador = 1 " : "")
                + "ORDER BY orden_plan_creador, id_plan_creador";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                PlanCreador p = mapearPlan(rs);
                cargarReglasPlan(conn, p);
                lista.add(p);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.listarPlanes", e);
        }
        return lista;
    }

    public PlanCreador buscarPlan(int idPlan) {
        String sql = "SELECT id_plan_creador, codigo_plan_creador, nombre_plan_creador, "
                + "descripcion_plan_creador, precio_mensual_plan_creador, precio_anual_plan_creador, "
                + "recaudo_plan_creador, activo_plan_creador, orden_plan_creador FROM plan_creador "
                + "WHERE id_plan_creador = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPlan);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    PlanCreador p = mapearPlan(rs);
                    cargarReglasPlan(conn, p);
                    return p;
                }
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.buscarPlan", e);
        }
        return null;
    }

    public PlanCreador buscarPlanPorCodigo(String codigo) {
        String sql = "SELECT id_plan_creador FROM plan_creador WHERE codigo_plan_creador = ? LIMIT 1";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, codigo);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return buscarPlan(rs.getInt(1));
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.buscarPlanPorCodigo", e);
        }
        return null;
    }

    public PlanCreador planActivoDocente(int idDocente) {
        String sql = "SELECT p.id_plan_creador FROM suscripcion_creador s "
                + "JOIN plan_creador p ON p.id_plan_creador = s.id_plan_creador "
                + "WHERE s.id_usuario_creador = ? AND s.estado_suscripcion_creador = 'ACTIVA' "
                + "AND s.fecha_inicio_suscripcion_creador <= NOW() "
                + "AND s.fecha_fin_suscripcion_creador > NOW() AND p.activo_plan_creador = 1 "
                + "ORDER BY s.fecha_fin_suscripcion_creador DESC LIMIT 1";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idDocente);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return buscarPlan(rs.getInt(1));
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.planActivoDocente", e);
        }
        return null;
    }

    private void cargarReglasPlan(Connection conn, PlanCreador p) {
        String sql = "SELECT origen_venta_regla, porcentaje_comision FROM regla_comision "
                + "WHERE id_plan_creador = ? AND activo_regla = 1 "
                + "AND vigente_desde_regla <= NOW() "
                + "AND (vigente_hasta_regla IS NULL OR vigente_hasta_regla >= NOW()) "
                + "ORDER BY vigente_desde_regla DESC, id_regla_comision DESC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, p.idPlan);
            try (ResultSet rs = ps.executeQuery()) {
                boolean directa = false, plataforma = false;
                while (rs.next()) {
                    String origen = rs.getString(1);
                    BigDecimal pct = rs.getBigDecimal(2);
                    if ("DIRECTA".equals(origen) && !directa) {
                        p.comisionDirecta = pct != null ? pct : BigDecimal.ZERO;
                        directa = true;
                    } else if ("PLATAFORMA".equals(origen) && !plataforma) {
                        p.comisionPlataforma = pct != null ? pct : BigDecimal.ZERO;
                        plataforma = true;
                    }
                }
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.cargarReglasPlan", e);
        }
    }

    private PlanCreador mapearPlan(ResultSet rs) throws SQLException {
        PlanCreador p = new PlanCreador();
        p.idPlan = rs.getInt("id_plan_creador");
        p.codigo = rs.getString("codigo_plan_creador");
        p.nombre = rs.getString("nombre_plan_creador");
        p.descripcion = rs.getString("descripcion_plan_creador");
        p.precioMensual = rs.getBigDecimal("precio_mensual_plan_creador");
        p.precioAnual = rs.getBigDecimal("precio_anual_plan_creador");
        p.recaudo = rs.getString("recaudo_plan_creador");
        p.activo = rs.getBoolean("activo_plan_creador");
        p.orden = rs.getInt("orden_plan_creador");
        return p;
    }

    public ReglaComision reglaVigente(Connection conn, int idPlan, String origen) throws SQLException {
        String sql = "SELECT id_regla_comision, id_plan_creador, origen_venta_regla, "
                + "porcentaje_comision, vigente_desde_regla, vigente_hasta_regla, activo_regla "
                + "FROM regla_comision WHERE id_plan_creador = ? AND origen_venta_regla = ? "
                + "AND activo_regla = 1 AND vigente_desde_regla <= NOW() "
                + "AND (vigente_hasta_regla IS NULL OR vigente_hasta_regla >= NOW()) "
                + "ORDER BY vigente_desde_regla DESC, id_regla_comision DESC LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPlan);
            ps.setString(2, origen);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    ReglaComision r = new ReglaComision();
                    r.idRegla = rs.getInt("id_regla_comision");
                    r.idPlan = rs.getInt("id_plan_creador");
                    r.origen = rs.getString("origen_venta_regla");
                    r.porcentaje = rs.getBigDecimal("porcentaje_comision");
                    r.vigenteDesde = rs.getTimestamp("vigente_desde_regla");
                    r.vigenteHasta = rs.getTimestamp("vigente_hasta_regla");
                    r.activo = rs.getBoolean("activo_regla");
                    return r;
                }
            }
        }
        return null;
    }

    // ---------------- Perfil financiero ----------------

    public PerfilFinanciero buscarPerfil(int idUsuario) {
        try (Connection conn = Conexion.getConnection()) {
            return buscarPerfil(conn, idUsuario);
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.buscarPerfil", e);
            return null;
        }
    }

    public PerfilFinanciero buscarPerfil(Connection conn, int idUsuario) throws SQLException {
        String sql = "SELECT id_usuario_creador, codigo_directo_creador, fecha_ancla_creador, "
                + "ultimo_corte_creador, proximo_corte_creador, dias_reserva_creador, "
                + "minimo_pago_creador, pago_automatico_creador FROM perfil_financiero_creador "
                + "WHERE id_usuario_creador = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapearPerfil(rs);
            }
        }
        return null;
    }

    public PerfilFinanciero obtenerOCrearPerfil(Connection conn, int idUsuario) throws SQLException {
        PerfilFinanciero p = buscarPerfil(conn, idUsuario);
        if (p != null) return p;
        for (int intento = 0; intento < 8; intento++) {
            String codigo = generarCodigoDirecto();
            String sql = "INSERT IGNORE INTO perfil_financiero_creador "
                    + "(id_usuario_creador, codigo_directo_creador) VALUES (?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, idUsuario);
                ps.setString(2, codigo);
                ps.executeUpdate();
            }
            p = buscarPerfil(conn, idUsuario);
            if (p != null) return p;
        }
        throw new SQLException("No se pudo crear el perfil financiero");
    }

    private PerfilFinanciero mapearPerfil(ResultSet rs) throws SQLException {
        PerfilFinanciero p = new PerfilFinanciero();
        p.idUsuario = rs.getInt("id_usuario_creador");
        p.codigoDirecto = rs.getString("codigo_directo_creador");
        Date fa = rs.getDate("fecha_ancla_creador");
        Date uc = rs.getDate("ultimo_corte_creador");
        Date pc = rs.getDate("proximo_corte_creador");
        p.fechaAncla = fa != null ? fa.toLocalDate() : null;
        p.ultimoCorte = uc != null ? uc.toLocalDate() : null;
        p.proximoCorte = pc != null ? pc.toLocalDate() : null;
        p.diasReserva = rs.getInt("dias_reserva_creador");
        p.minimoPago = rs.getBigDecimal("minimo_pago_creador");
        p.pagoAutomatico = rs.getBoolean("pago_automatico_creador");
        return p;
    }

    public boolean codigoDirectoPertenece(int idUsuario, String codigo) {
        if (codigo == null || codigo.trim().isEmpty()) return false;
        String sql = "SELECT 1 FROM perfil_financiero_creador WHERE id_usuario_creador = ? "
                + "AND codigo_directo_creador = ? LIMIT 1";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUsuario);
            ps.setString(2, codigo.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.codigoDirectoPertenece", e);
            return false;
        }
    }

    public void fijarAnclaSiNull(Connection conn, int idUsuario, LocalDate fecha) throws SQLException {
        PerfilFinanciero p = obtenerOCrearPerfil(conn, idUsuario);
        if (p.fechaAncla == null || p.ultimoCorte == null || p.proximoCorte == null) {
            LocalDate f = fecha != null ? fecha : LocalDate.now();
            LocalDate prox = f.plusMonths(1);
            String sql = "UPDATE perfil_financiero_creador SET fecha_ancla_creador = COALESCE(fecha_ancla_creador, ?), "
                    + "ultimo_corte_creador = COALESCE(ultimo_corte_creador, ?), "
                    + "proximo_corte_creador = COALESCE(proximo_corte_creador, ?) "
                    + "WHERE id_usuario_creador = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setDate(1, Date.valueOf(f));
                ps.setDate(2, Date.valueOf(f));
                ps.setDate(3, Date.valueOf(prox));
                ps.setInt(4, idUsuario);
                ps.executeUpdate();
            }
        }
    }

    public void actualizarCorte(Connection conn, int idUsuario, LocalDate ultimo, LocalDate proximo)
            throws SQLException {
        String sql = "UPDATE perfil_financiero_creador SET ultimo_corte_creador = ?, "
                + "proximo_corte_creador = ? WHERE id_usuario_creador = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(ultimo));
            ps.setDate(2, Date.valueOf(proximo));
            ps.setInt(3, idUsuario);
            ps.executeUpdate();
        }
    }

    public List<PerfilFinanciero> perfilesConCorteVencido(LocalDate hoy) {
        List<PerfilFinanciero> lista = new ArrayList<>();
        String sql = "SELECT id_usuario_creador, codigo_directo_creador, fecha_ancla_creador, "
                + "ultimo_corte_creador, proximo_corte_creador, dias_reserva_creador, "
                + "minimo_pago_creador, pago_automatico_creador FROM perfil_financiero_creador "
                + "WHERE proximo_corte_creador IS NOT NULL AND proximo_corte_creador <= ? "
                + "ORDER BY proximo_corte_creador, id_usuario_creador";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(hoy));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapearPerfil(rs));
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.perfilesConCorteVencido", e);
        }
        return lista;
    }

    // ---------------- Suscripciones de creadores ----------------

    public SuscripcionCreador buscarSuscripcion(int id) {
        String sql = "SELECT s.id_suscripcion_creador, s.id_usuario_creador, s.id_plan_creador, "
                + "s.periodo_suscripcion_creador, s.fecha_inicio_suscripcion_creador, "
                + "s.fecha_fin_suscripcion_creador, s.estado_suscripcion_creador, "
                + "s.renovacion_automatica_creador, s.recordatorio_enviado_creador, "
                + "p.codigo_plan_creador, p.nombre_plan_creador "
                + "FROM suscripcion_creador s JOIN plan_creador p ON p.id_plan_creador = s.id_plan_creador "
                + "WHERE s.id_suscripcion_creador = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapearSuscripcion(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.buscarSuscripcion", e);
        }
        return null;
    }

    public List<SuscripcionCreador> listarSuscripcionesUsuario(int idUsuario) {
        List<SuscripcionCreador> lista = new ArrayList<>();
        String sql = "SELECT s.id_suscripcion_creador, s.id_usuario_creador, s.id_plan_creador, "
                + "s.periodo_suscripcion_creador, s.fecha_inicio_suscripcion_creador, "
                + "s.fecha_fin_suscripcion_creador, s.estado_suscripcion_creador, "
                + "s.renovacion_automatica_creador, s.recordatorio_enviado_creador, "
                + "p.codigo_plan_creador, p.nombre_plan_creador "
                + "FROM suscripcion_creador s JOIN plan_creador p ON p.id_plan_creador = s.id_plan_creador "
                + "WHERE s.id_usuario_creador = ? ORDER BY s.id_suscripcion_creador DESC";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapearSuscripcion(rs));
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.listarSuscripcionesUsuario", e);
        }
        return lista;
    }

    private SuscripcionCreador mapearSuscripcion(ResultSet rs) throws SQLException {
        SuscripcionCreador s = new SuscripcionCreador();
        s.idSuscripcion = rs.getInt("id_suscripcion_creador");
        s.idUsuario = rs.getInt("id_usuario_creador");
        s.idPlan = rs.getInt("id_plan_creador");
        s.periodo = rs.getString("periodo_suscripcion_creador");
        s.fechaInicio = rs.getTimestamp("fecha_inicio_suscripcion_creador");
        s.fechaFin = rs.getTimestamp("fecha_fin_suscripcion_creador");
        s.estado = rs.getString("estado_suscripcion_creador");
        s.renovacionAutomatica = rs.getBoolean("renovacion_automatica_creador");
        s.recordatorioEnviado = rs.getBoolean("recordatorio_enviado_creador");
        s.planCodigo = rs.getString("codigo_plan_creador");
        s.planNombre = rs.getString("nombre_plan_creador");
        return s;
    }

    public int crearSuscripcionPendiente(Connection conn, int idUsuario, int idPlan,
            String periodo, java.util.Date inicio, java.util.Date fin) throws SQLException {
        String sql = "INSERT INTO suscripcion_creador (id_usuario_creador, id_plan_creador, "
                + "periodo_suscripcion_creador, fecha_inicio_suscripcion_creador, "
                + "fecha_fin_suscripcion_creador, estado_suscripcion_creador) "
                + "VALUES (?, ?, ?, ?, ?, 'PENDIENTE')";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, idUsuario);
            ps.setInt(2, idPlan);
            ps.setString(3, periodo);
            ps.setTimestamp(4, new Timestamp(inicio.getTime()));
            ps.setTimestamp(5, new Timestamp(fin.getTime()));
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        throw new SQLException("No se pudo crear la suscripcion");
    }

    public int crearPagoSuscripcionPendiente(Connection conn, int idSuscripcion, BigDecimal monto,
            String referencia) throws SQLException {
        String sql = "INSERT INTO pago_suscripcion_creador (id_suscripcion_creador, "
                + "monto_pago_creador, estado_pago_creador, referencia_pago_creador) "
                + "VALUES (?, ?, 'PENDIENTE', ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, idSuscripcion);
            ps.setBigDecimal(2, monto);
            ps.setString(3, referencia);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        throw new SQLException("No se pudo crear el pago de suscripcion");
    }

    public PagoSuscripcion buscarPagoSuscripcion(int idPago) {
        String sql = "SELECT id_pago_suscripcion_creador, id_suscripcion_creador, monto_pago_creador, "
                + "moneda_pago_creador, estado_pago_creador, referencia_pago_creador, "
                + "transaccion_wompi_creador, metodo_pago_creador_wompi, fecha_pago_creador "
                + "FROM pago_suscripcion_creador WHERE id_pago_suscripcion_creador = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPago);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapearPagoSuscripcion(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.buscarPagoSuscripcion", e);
        }
        return null;
    }

    public PagoSuscripcion buscarPagoSuscripcionPorReferencia(String referencia) {
        String sql = "SELECT id_pago_suscripcion_creador, id_suscripcion_creador, monto_pago_creador, "
                + "moneda_pago_creador, estado_pago_creador, referencia_pago_creador, "
                + "transaccion_wompi_creador, metodo_pago_creador_wompi, fecha_pago_creador "
                + "FROM pago_suscripcion_creador WHERE referencia_pago_creador = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, referencia);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapearPagoSuscripcion(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.buscarPagoSuscripcionPorReferencia", e);
        }
        return null;
    }

    public PagoSuscripcion buscarPagoSuscripcionPorReferencia(Connection conn, String referencia)
            throws SQLException {
        String sql = "SELECT id_pago_suscripcion_creador, id_suscripcion_creador, monto_pago_creador, "
                + "moneda_pago_creador, estado_pago_creador, referencia_pago_creador, "
                + "transaccion_wompi_creador, metodo_pago_creador_wompi, fecha_pago_creador "
                + "FROM pago_suscripcion_creador WHERE referencia_pago_creador = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, referencia);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapearPagoSuscripcion(rs);
            }
        }
        return null;
    }

    public PagoSuscripcion buscarPagoSuscripcion(Connection conn, int idPago) throws SQLException {
        String sql = "SELECT id_pago_suscripcion_creador, id_suscripcion_creador, monto_pago_creador, "
                + "moneda_pago_creador, estado_pago_creador, referencia_pago_creador, "
                + "transaccion_wompi_creador, metodo_pago_creador_wompi, fecha_pago_creador "
                + "FROM pago_suscripcion_creador WHERE id_pago_suscripcion_creador = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPago);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapearPagoSuscripcion(rs);
            }
        }
        return null;
    }

    public SuscripcionCreador buscarSuscripcion(Connection conn, int id) throws SQLException {
        String sql = "SELECT s.id_suscripcion_creador, s.id_usuario_creador, s.id_plan_creador, "
                + "s.periodo_suscripcion_creador, s.fecha_inicio_suscripcion_creador, "
                + "s.fecha_fin_suscripcion_creador, s.estado_suscripcion_creador, "
                + "s.renovacion_automatica_creador, s.recordatorio_enviado_creador, "
                + "p.codigo_plan_creador, p.nombre_plan_creador "
                + "FROM suscripcion_creador s JOIN plan_creador p ON p.id_plan_creador = s.id_plan_creador "
                + "WHERE s.id_suscripcion_creador = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapearSuscripcion(rs);
            }
        }
        return null;
    }

    public boolean marcarPagoSuscripcionRechazado(Connection conn, int idPago, String transaccion,
            String metodo, String estadoFinal) throws SQLException {
        String sql = "UPDATE pago_suscripcion_creador SET estado_pago_creador = ?, "
                + "transaccion_wompi_creador = COALESCE(?, transaccion_wompi_creador), "
                + "metodo_pago_creador_wompi = COALESCE(?, metodo_pago_creador_wompi), "
                + "fecha_pago_creador = NOW() "
                + "WHERE id_pago_suscripcion_creador = ? AND estado_pago_creador = 'PENDIENTE'";
        String estado = "RECHAZADO".equals(estadoFinal) ? "RECHAZADO" : "ANULADO";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, estado);
            ps.setString(2, transaccion);
            ps.setString(3, metodo);
            ps.setInt(4, idPago);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean cancelarPendientesSuscripcion(int idUsuario) {
        try (Connection conn = Conexion.getConnection()) {
            boolean auto = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE pago_suscripcion_creador p JOIN suscripcion_creador s "
                        + "ON s.id_suscripcion_creador = p.id_suscripcion_creador "
                        + "SET p.estado_pago_creador = 'ANULADO' "
                        + "WHERE s.id_usuario_creador = ? AND s.estado_suscripcion_creador = 'PENDIENTE' "
                        + "AND p.estado_pago_creador = 'PENDIENTE'")) {
                    ps.setInt(1, idUsuario);
                    ps.executeUpdate();
                }
                boolean ok;
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE suscripcion_creador SET estado_suscripcion_creador = 'CANCELADA' "
                        + "WHERE id_usuario_creador = ? AND estado_suscripcion_creador = 'PENDIENTE'")) {
                    ps.setInt(1, idUsuario);
                    ok = ps.executeUpdate() > 0;
                }
                conn.commit();
                return ok;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(auto);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.cancelarPendientesSuscripcion", e);
            return false;
        }
    }

    private PagoSuscripcion mapearPagoSuscripcion(ResultSet rs) throws SQLException {
        PagoSuscripcion p = new PagoSuscripcion();
        p.idPago = rs.getInt("id_pago_suscripcion_creador");
        p.idSuscripcion = rs.getInt("id_suscripcion_creador");
        p.monto = rs.getBigDecimal("monto_pago_creador");
        p.moneda = rs.getString("moneda_pago_creador");
        p.estado = rs.getString("estado_pago_creador");
        p.referencia = rs.getString("referencia_pago_creador");
        p.transaccionWompi = rs.getString("transaccion_wompi_creador");
        p.metodo = rs.getString("metodo_pago_creador_wompi");
        p.fechaPago = rs.getTimestamp("fecha_pago_creador");
        return p;
    }

    public boolean activarSuscripcion(Connection conn, int idSuscripcion, int idPago,
            String transaccion, String metodo, java.util.Date pago, java.util.Date inicio,
            java.util.Date fin) throws SQLException {
        String sqlPago = "UPDATE pago_suscripcion_creador SET estado_pago_creador = 'APROBADO', "
                + "transaccion_wompi_creador = ?, metodo_pago_creador_wompi = ?, fecha_pago_creador = ? "
                + "WHERE id_pago_suscripcion_creador = ?";
        try (PreparedStatement ps = conn.prepareStatement(sqlPago)) {
            ps.setString(1, transaccion);
            ps.setString(2, metodo);
            ps.setTimestamp(3, new Timestamp(pago.getTime()));
            ps.setInt(4, idPago);
            ps.executeUpdate();
        }
        String sqlSusc = "UPDATE suscripcion_creador SET estado_suscripcion_creador = 'ACTIVA', "
                + "fecha_inicio_suscripcion_creador = ?, fecha_fin_suscripcion_creador = ?, "
                + "recordatorio_enviado_creador = 0 WHERE id_suscripcion_creador = ?";
        try (PreparedStatement ps = conn.prepareStatement(sqlSusc)) {
            ps.setTimestamp(1, new Timestamp(inicio.getTime()));
            ps.setTimestamp(2, new Timestamp(fin.getTime()));
            ps.setInt(3, idSuscripcion);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean vencerOtrasSuscripciones(Connection conn, int idUsuario, int idSuscripcionNueva,
            java.util.Date fechaCorte) throws SQLException {
        String sql = "UPDATE suscripcion_creador SET estado_suscripcion_creador = 'VENCIDA' "
                + "WHERE id_usuario_creador = ? AND id_suscripcion_creador <> ? "
                + "AND estado_suscripcion_creador = 'ACTIVA' AND fecha_fin_suscripcion_creador > ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUsuario);
            ps.setInt(2, idSuscripcionNueva);
            ps.setTimestamp(3, new Timestamp(fechaCorte.getTime()));
            return ps.executeUpdate() > 0;
        }
    }

    public boolean cancelarSuscripcion(Connection conn, int idSuscripcion, int idUsuario)
            throws SQLException {
        String sql = "UPDATE suscripcion_creador SET estado_suscripcion_creador = 'CANCELADA' "
                + "WHERE id_suscripcion_creador = ? AND id_usuario_creador = ? "
                + "AND estado_suscripcion_creador IN ('ACTIVA','PENDIENTE')";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idSuscripcion);
            ps.setInt(2, idUsuario);
            return ps.executeUpdate() > 0;
        }
    }

    public int expirarSuscripcionesVencidas() {
        String sql = "UPDATE suscripcion_creador SET estado_suscripcion_creador = 'VENCIDA' "
                + "WHERE estado_suscripcion_creador = 'ACTIVA' AND fecha_fin_suscripcion_creador <= NOW()";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            return ps.executeUpdate();
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.expirarSuscripcionesVencidas", e);
            return 0;
        }
    }

    public List<SuscripcionCreador> suscripcionesPorVencer(int dias) {
        List<SuscripcionCreador> lista = new ArrayList<>();
        String sql = "SELECT s.id_suscripcion_creador, s.id_usuario_creador, s.id_plan_creador, "
                + "s.periodo_suscripcion_creador, s.fecha_inicio_suscripcion_creador, "
                + "s.fecha_fin_suscripcion_creador, s.estado_suscripcion_creador, "
                + "s.renovacion_automatica_creador, s.recordatorio_enviado_creador, "
                + "p.codigo_plan_creador, p.nombre_plan_creador "
                + "FROM suscripcion_creador s JOIN plan_creador p ON p.id_plan_creador = s.id_plan_creador "
                + "WHERE s.estado_suscripcion_creador = 'ACTIVA' AND s.recordatorio_enviado_creador = 0 "
                + "AND s.fecha_fin_suscripcion_creador > NOW() "
                + "AND s.fecha_fin_suscripcion_creador <= DATE_ADD(NOW(), INTERVAL ? DAY)";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, dias);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapearSuscripcion(rs));
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.suscripcionesPorVencer", e);
        }
        return lista;
    }

    public void marcarRecordatorioEnviado(int idSuscripcion) {
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "UPDATE suscripcion_creador SET recordatorio_enviado_creador = 1 "
                     + "WHERE id_suscripcion_creador = ?")) {
            ps.setInt(1, idSuscripcion);
            ps.executeUpdate();
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.marcarRecordatorioEnviado", e);
        }
    }

    // ---------------- Ordenes ----------------

    public int crearOrden(Connection conn, Orden o, OrdenDetalle d) throws SQLException {
        String sql = "INSERT INTO orden (referencia_orden, id_usuario_comprador, moneda_orden, "
                + "total_orden, estado_orden, origen_venta_orden, ip_creacion_orden) "
                + "VALUES (?, ?, ?, ?, 'PENDIENTE', ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, o.referencia);
            ps.setInt(2, o.idComprador);
            ps.setString(3, o.total != null ? "COP" : "COP");
            ps.setBigDecimal(4, o.total);
            ps.setString(5, o.origen);
            ps.setString(6, null);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (!rs.next()) throw new SQLException("Sin id de orden");
                o.idOrden = rs.getInt(1);
            }
        }
        String sqlDet = "INSERT INTO orden_detalle (id_orden, id_curso, id_curso_version, "
                + "id_docente_titular, titulo_snapshot, precio_unitario, origen_venta_detalle, "
                + "id_regla_comision, porcentaje_comision, base_calculo, impuestos_monto, "
                + "costo_pasarela_monto, monto_comision, monto_neto_creador) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sqlDet, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, o.idOrden);
            ps.setInt(2, d.idCurso);
            ps.setInt(3, d.idCursoVersion);
            ps.setInt(4, d.idDocente);
            ps.setString(5, d.titulo);
            ps.setBigDecimal(6, d.precio);
            ps.setString(7, d.origen);
            if (d.idRegla != null) ps.setInt(8, d.idRegla); else ps.setNull(8, Types.INTEGER);
            ps.setBigDecimal(9, d.porcentaje);
            ps.setBigDecimal(10, d.baseCalculo);
            ps.setBigDecimal(11, d.impuestos);
            ps.setBigDecimal(12, d.costoPasarela);
            ps.setBigDecimal(13, d.comision);
            ps.setBigDecimal(14, d.netoCreador);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (!rs.next()) throw new SQLException("Sin id de detalle de orden");
                d.idDetalle = rs.getInt(1);
                d.idOrden = o.idOrden;
            }
        }
        o.detalles.add(d);
        String sqlPago = "INSERT INTO pago_orden (id_orden, referencia_pago_orden, "
                + "monto_pago_orden, estado_pago_orden) VALUES (?, ?, ?, 'PENDIENTE')";
        try (PreparedStatement ps = conn.prepareStatement(sqlPago)) {
            ps.setInt(1, o.idOrden);
            ps.setString(2, o.referencia);
            ps.setBigDecimal(3, o.total);
            ps.executeUpdate();
        }
        return o.idOrden;
    }

    public Orden buscarOrden(int idOrden) {
        String sql = "SELECT id_orden, referencia_orden, id_usuario_comprador, total_orden, "
                + "estado_orden, origen_venta_orden, fecha_creacion_orden, fecha_pago_orden "
                + "FROM orden WHERE id_orden = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idOrden);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Orden o = mapearOrden(rs);
                    o.detalles = buscarDetallesOrden(conn, idOrden);
                    return o;
                }
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.buscarOrden", e);
        }
        return null;
    }

    public Orden buscarOrdenPorReferencia(String referencia) {
        String sql = "SELECT id_orden FROM orden WHERE referencia_orden = ? LIMIT 1";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, referencia);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return buscarOrden(rs.getInt(1));
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.buscarOrdenPorReferencia", e);
        }
        return null;
    }

    private Orden mapearOrden(ResultSet rs) throws SQLException {
        Orden o = new Orden();
        o.idOrden = rs.getInt("id_orden");
        o.referencia = rs.getString("referencia_orden");
        o.idComprador = rs.getInt("id_usuario_comprador");
        o.total = rs.getBigDecimal("total_orden");
        o.estado = rs.getString("estado_orden");
        o.origen = rs.getString("origen_venta_orden");
        o.fechaCreacion = rs.getTimestamp("fecha_creacion_orden");
        o.fechaPago = rs.getTimestamp("fecha_pago_orden");
        return o;
    }

    private List<OrdenDetalle> buscarDetallesOrden(Connection conn, int idOrden) throws SQLException {
        List<OrdenDetalle> lista = new ArrayList<>();
        String sql = "SELECT id_orden_detalle, id_orden, id_curso, id_curso_version, "
                + "id_docente_titular, titulo_snapshot, precio_unitario, origen_venta_detalle, "
                + "id_regla_comision, porcentaje_comision, base_calculo, impuestos_monto, "
                + "costo_pasarela_monto, monto_comision, monto_neto_creador, id_inscripcion "
                + "FROM orden_detalle WHERE id_orden = ? ORDER BY id_orden_detalle";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idOrden);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    OrdenDetalle d = new OrdenDetalle();
                    d.idDetalle = rs.getInt("id_orden_detalle");
                    d.idOrden = rs.getInt("id_orden");
                    d.idCurso = rs.getInt("id_curso");
                    d.idCursoVersion = rs.getInt("id_curso_version");
                    d.idDocente = rs.getInt("id_docente_titular");
                    d.titulo = rs.getString("titulo_snapshot");
                    d.precio = rs.getBigDecimal("precio_unitario");
                    d.origen = rs.getString("origen_venta_detalle");
                    int ir = rs.getInt("id_regla_comision");
                    d.idRegla = rs.wasNull() ? null : ir;
                    d.porcentaje = rs.getBigDecimal("porcentaje_comision");
                    d.baseCalculo = rs.getBigDecimal("base_calculo");
                    d.impuestos = rs.getBigDecimal("impuestos_monto");
                    d.costoPasarela = rs.getBigDecimal("costo_pasarela_monto");
                    d.comision = rs.getBigDecimal("monto_comision");
                    d.netoCreador = rs.getBigDecimal("monto_neto_creador");
                    int ii = rs.getInt("id_inscripcion");
                    d.idInscripcion = rs.wasNull() ? null : ii;
                    lista.add(d);
                }
            }
        }
        return lista;
    }

    public Orden bloquearOrden(Connection conn, int idOrden) throws SQLException {
        String sql = "SELECT id_orden, referencia_orden, id_usuario_comprador, total_orden, "
                + "estado_orden, origen_venta_orden, fecha_creacion_orden, fecha_pago_orden "
                + "FROM orden WHERE id_orden = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idOrden);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Orden o = mapearOrden(rs);
                    o.detalles = buscarDetallesOrden(conn, idOrden);
                    return o;
                }
            }
        }
        return null;
    }

    public Integer inscripcionExistente(Connection conn, int idAprendiz, int idVersion) throws SQLException {
        String sql = "SELECT id_inscripcion FROM inscripcion WHERE id_aprendiz = ? AND id_curso_version = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idAprendiz);
            ps.setInt(2, idVersion);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        return null;
    }

    public int crearInscripcionCompra(Connection conn, int idAprendiz, int idVersion, int idOrden)
            throws SQLException {
        String sql = "INSERT INTO inscripcion (fecha_inscripcion, estado_inscripcion, "
                + "progreso_porcentaje_inscripcion, temas_completados_inscripcion, id_aprendiz, "
                + "id_curso_version, id_orden, origen_inscripcion) "
                + "VALUES (NOW(), 'EN_CURSO', 0.00, 0, ?, ?, ?, 'COMPRA')";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, idAprendiz);
            ps.setInt(2, idVersion);
            ps.setInt(3, idOrden);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        throw new SQLException("No se pudo crear la inscripcion");
    }

    public void actualizarDetalleInscripcion(Connection conn, int idDetalle, int idInscripcion)
            throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE orden_detalle SET id_inscripcion = ? WHERE id_orden_detalle = ?")) {
            ps.setInt(1, idInscripcion);
            ps.setInt(2, idDetalle);
            ps.executeUpdate();
        }
    }

    public void aprobarPagoOrden(Connection conn, int idOrden, String transaccion, String metodo,
            java.util.Date fechaPago) throws SQLException {
        String sql = "UPDATE pago_orden SET estado_pago_orden = 'APROBADO', "
                + "transaccion_wompi_orden = ?, metodo_pago_orden = ?, fecha_pago_orden = ? "
                + "WHERE id_orden = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, transaccion);
            ps.setString(2, metodo);
            ps.setTimestamp(3, new Timestamp(fechaPago.getTime()));
            ps.setInt(4, idOrden);
            ps.executeUpdate();
        }
        String sqlOrden = "UPDATE orden SET estado_orden = 'PAGADA', fecha_pago_orden = ? "
                + "WHERE id_orden = ? AND estado_orden <> 'PAGADA'";
        try (PreparedStatement ps = conn.prepareStatement(sqlOrden)) {
            ps.setTimestamp(1, new Timestamp(fechaPago.getTime()));
            ps.setInt(2, idOrden);
            ps.executeUpdate();
        }
    }

    public boolean marcarOrdenRechazada(int idOrden, String estadoWompi, String transaccion,
            String metodo) {
        boolean anulada = "VOIDED".equalsIgnoreCase(estadoWompi) || "ANULADO".equalsIgnoreCase(estadoWompi);
        String estadoPago = anulada ? "ANULADO" : "RECHAZADO";
        String estadoOrden = anulada ? "CANCELADA" : "RECHAZADA";
        try (Connection conn = Conexion.getConnection()) {
            boolean auto = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE pago_orden SET estado_pago_orden = ?, transaccion_wompi_orden = ?, "
                        + "metodo_pago_orden = ?, fecha_pago_orden = NOW() "
                        + "WHERE id_orden = ? AND estado_pago_orden = 'PENDIENTE'")) {
                    ps.setString(1, estadoPago);
                    ps.setString(2, transaccion);
                    ps.setString(3, metodo);
                    ps.setInt(4, idOrden);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE orden SET estado_orden = ? WHERE id_orden = ? AND estado_orden = 'PENDIENTE'")) {
                    ps.setString(1, estadoOrden);
                    ps.setInt(2, idOrden);
                    ps.executeUpdate();
                }
                conn.commit();
                return true;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(auto);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.marcarOrdenRechazada", e);
            return false;
        }
    }

    public List<Orden> listarOrdenesComprador(int idComprador, int limite) {
        List<Orden> lista = new ArrayList<>();
        String sql = "SELECT id_orden, referencia_orden, id_usuario_comprador, total_orden, "
                + "estado_orden, origen_venta_orden, fecha_creacion_orden, fecha_pago_orden "
                + "FROM orden WHERE id_usuario_comprador = ? ORDER BY id_orden DESC LIMIT ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idComprador);
            ps.setInt(2, limite);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Orden o = mapearOrden(rs);
                    o.detalles = buscarDetallesOrden(conn, o.idOrden);
                    lista.add(o);
                }
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.listarOrdenesComprador", e);
        }
        return lista;
    }

    public boolean existeTransaccionOrden(String transaccion) {
        String sql = "SELECT 1 FROM pago_orden WHERE transaccion_wompi_orden = ? LIMIT 1";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, transaccion);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.existeTransaccionOrden", e);
            return false;
        }
    }

    // ---------------- Movimientos y liquidaciones ----------------

    public void registrarMovimiento(Connection conn, int idUsuario, String tipo,
            Integer idDetalle, BigDecimal monto, String estado, String descripcion,
            String claveIdempotencia, java.util.Date fechaDisponible) throws SQLException {
        String sql = "INSERT IGNORE INTO movimiento_creador (id_usuario_creador, "
                + "tipo_movimiento_creador, id_orden_detalle, monto_movimiento_creador, "
                + "estado_movimiento_creador, descripcion_movimiento_creador, "
                + "clave_idempotencia_movimiento, fecha_disponible_movimiento) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUsuario);
            ps.setString(2, tipo);
            if (idDetalle != null) ps.setInt(3, idDetalle); else ps.setNull(3, Types.INTEGER);
            ps.setBigDecimal(4, monto);
            ps.setString(5, estado);
            ps.setString(6, descripcion);
            ps.setString(7, claveIdempotencia);
            if (fechaDisponible != null) ps.setTimestamp(8, new Timestamp(fechaDisponible.getTime()));
            else ps.setNull(8, Types.TIMESTAMP);
            ps.executeUpdate();
        }
    }

    public int liberarMovimientosPendientes() {
        String sql = "UPDATE movimiento_creador SET estado_movimiento_creador = 'DISPONIBLE' "
                + "WHERE estado_movimiento_creador = 'PENDIENTE' "
                + "AND (fecha_disponible_movimiento IS NULL OR fecha_disponible_movimiento <= NOW())";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            return ps.executeUpdate();
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.liberarMovimientosPendientes", e);
            return 0;
        }
    }

    public BigDecimal saldoPorEstado(int idUsuario, String estado) {
        String sql = "SELECT COALESCE(SUM(monto_movimiento_creador), 0) FROM movimiento_creador "
                + "WHERE id_usuario_creador = ? AND estado_movimiento_creador = ? "
                + "AND id_liquidacion IS NULL";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUsuario);
            ps.setString(2, estado);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getBigDecimal(1);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.saldoPorEstado", e);
        }
        return BigDecimal.ZERO;
    }

    public BigDecimal saldoTotalPorEstado(int idUsuario, String estado) {
        String sql = "SELECT COALESCE(SUM(monto_movimiento_creador), 0) FROM movimiento_creador "
                + "WHERE id_usuario_creador = ? AND estado_movimiento_creador = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUsuario);
            ps.setString(2, estado);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getBigDecimal(1);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.saldoTotalPorEstado", e);
        }
        return BigDecimal.ZERO;
    }

    public List<Movimiento> listarMovimientos(int idUsuario, int limite) {
        List<Movimiento> lista = new ArrayList<>();
        String sql = "SELECT id_movimiento_creador, id_usuario_creador, tipo_movimiento_creador, "
                + "id_orden_detalle, id_liquidacion, monto_movimiento_creador, "
                + "estado_movimiento_creador, descripcion_movimiento_creador, "
                + "fecha_creacion_movimiento, fecha_disponible_movimiento FROM movimiento_creador "
                + "WHERE id_usuario_creador = ? ORDER BY id_movimiento_creador DESC LIMIT ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUsuario);
            ps.setInt(2, limite);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Movimiento m = new Movimiento();
                    m.idMovimiento = rs.getLong("id_movimiento_creador");
                    m.idUsuario = rs.getInt("id_usuario_creador");
                    m.tipo = rs.getString("tipo_movimiento_creador");
                    int idDet = rs.getInt("id_orden_detalle");
                    m.idDetalle = rs.wasNull() ? null : idDet;
                    int idLiq = rs.getInt("id_liquidacion");
                    m.idLiquidacion = rs.wasNull() ? null : idLiq;
                    m.monto = rs.getBigDecimal("monto_movimiento_creador");
                    m.estado = rs.getString("estado_movimiento_creador");
                    m.descripcion = rs.getString("descripcion_movimiento_creador");
                    m.fechaCreacion = rs.getTimestamp("fecha_creacion_movimiento");
                    m.fechaDisponible = rs.getTimestamp("fecha_disponible_movimiento");
                    lista.add(m);
                }
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.listarMovimientos", e);
        }
        return lista;
    }

    public List<Movimiento> movimientosDisponiblesParaLiquidar(Connection conn, int idUsuario)
            throws SQLException {
        List<Movimiento> lista = new ArrayList<>();
        String sql = "SELECT m.id_movimiento_creador, m.monto_movimiento_creador, "
                + "m.tipo_movimiento_creador, m.id_orden_detalle, "
                + "d.precio_unitario, d.monto_comision, "
                + "(d.impuestos_monto + d.costo_pasarela_monto) AS otros_costos "
                + "FROM movimiento_creador m "
                + "LEFT JOIN orden_detalle d ON d.id_orden_detalle = m.id_orden_detalle "
                + "WHERE m.id_usuario_creador = ? AND m.estado_movimiento_creador = 'DISPONIBLE' "
                + "AND m.id_liquidacion IS NULL ORDER BY m.id_movimiento_creador FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Movimiento m = new Movimiento();
                    m.idMovimiento = rs.getLong(1);
                    m.monto = rs.getBigDecimal(2);
                    m.tipo = rs.getString(3);
                    int idDet = rs.getInt(4);
                    m.idDetalle = rs.wasNull() ? null : idDet;
                    m.precioDetalle = rs.getBigDecimal(5);
                    m.comisionDetalle = rs.getBigDecimal(6);
                    m.otrosCostosDetalle = rs.getBigDecimal(7);
                    lista.add(m);
                }
            }
        }
        return lista;
    }

    public int crearLiquidacion(Connection conn, Liquidacion l, List<Long> idsMovimientos,
            String metodoResumen, Integer idMetodo) throws SQLException {
        String sql = "INSERT INTO liquidacion (id_usuario_creador, periodo_inicio_liquidacion, "
                + "periodo_fin_liquidacion, fecha_corte_liquidacion, monto_bruto_liquidacion, "
                + "monto_comisiones_liquidacion, retenciones_liquidacion, ajustes_liquidacion, "
                + "monto_neto_liquidacion, estado_liquidacion, id_preparado_por, "
                + "id_metodo_pago_creador, metodo_pago_resumen) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'PREPARADA', ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, l.idUsuario);
            ps.setDate(2, Date.valueOf(l.periodoInicio));
            ps.setDate(3, Date.valueOf(l.periodoFin));
            ps.setDate(4, Date.valueOf(l.fechaCorte));
            ps.setBigDecimal(5, l.bruto);
            ps.setBigDecimal(6, l.comisiones);
            ps.setBigDecimal(7, l.retenciones);
            ps.setBigDecimal(8, l.ajustes);
            ps.setBigDecimal(9, l.neto);
            if (l.idPreparadoPor != null) ps.setInt(10, l.idPreparadoPor); else ps.setNull(10, Types.INTEGER);
            if (idMetodo != null) ps.setInt(11, idMetodo); else ps.setNull(11, Types.INTEGER);
            ps.setString(12, metodoResumen);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (!rs.next()) throw new SQLException("Sin id de liquidacion");
                l.idLiquidacion = rs.getInt(1);
            }
        }
        String sqlMov = "UPDATE movimiento_creador SET id_liquidacion = ?, "
                + "estado_movimiento_creador = 'EN_LIQUIDACION' "
                + "WHERE id_movimiento_creador = ? AND id_liquidacion IS NULL "
                + "AND estado_movimiento_creador = 'DISPONIBLE'";
        try (PreparedStatement ps = conn.prepareStatement(sqlMov)) {
            for (Long id : idsMovimientos) {
                ps.setInt(1, l.idLiquidacion);
                ps.setLong(2, id);
                ps.executeUpdate();
            }
        }
        return l.idLiquidacion;
    }

    public Liquidacion buscarLiquidacion(int id) {
        String sql = "SELECT l.*, u.nombre_usuario, u.email_usuario FROM liquidacion l "
                + "JOIN usuario u ON u.id_usuario = l.id_usuario_creador WHERE l.id_liquidacion = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapearLiquidacion(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.buscarLiquidacion", e);
        }
        return null;
    }

    public List<Liquidacion> listarLiquidaciones(Integer idUsuario) {
        List<Liquidacion> lista = new ArrayList<>();
        String sql = "SELECT l.*, u.nombre_usuario, u.email_usuario FROM liquidacion l "
                + "JOIN usuario u ON u.id_usuario = l.id_usuario_creador "
                + (idUsuario != null ? "WHERE l.id_usuario_creador = ? " : "")
                + "ORDER BY l.fecha_corte_liquidacion DESC, l.id_liquidacion DESC";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (idUsuario != null) ps.setInt(1, idUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapearLiquidacion(rs));
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.listarLiquidaciones", e);
        }
        return lista;
    }

    private Liquidacion mapearLiquidacion(ResultSet rs) throws SQLException {
        Liquidacion l = new Liquidacion();
        l.idLiquidacion = rs.getInt("id_liquidacion");
        l.idUsuario = rs.getInt("id_usuario_creador");
        l.nombreCreador = rs.getString("nombre_usuario");
        l.emailCreador = rs.getString("email_usuario");
        l.periodoInicio = rs.getDate("periodo_inicio_liquidacion").toLocalDate();
        l.periodoFin = rs.getDate("periodo_fin_liquidacion").toLocalDate();
        l.fechaCorte = rs.getDate("fecha_corte_liquidacion").toLocalDate();
        l.bruto = rs.getBigDecimal("monto_bruto_liquidacion");
        l.comisiones = rs.getBigDecimal("monto_comisiones_liquidacion");
        l.retenciones = rs.getBigDecimal("retenciones_liquidacion");
        l.ajustes = rs.getBigDecimal("ajustes_liquidacion");
        l.neto = rs.getBigDecimal("monto_neto_liquidacion");
        l.estado = rs.getString("estado_liquidacion");
        int v;
        v = rs.getInt("id_preparado_por"); l.idPreparadoPor = rs.wasNull() ? null : v;
        v = rs.getInt("id_aprobado_por"); l.idAprobadoPor = rs.wasNull() ? null : v;
        v = rs.getInt("id_pagado_por"); l.idPagadoPor = rs.wasNull() ? null : v;
        v = rs.getInt("id_metodo_pago_creador"); l.idMetodo = rs.wasNull() ? null : v;
        l.metodoResumen = rs.getString("metodo_pago_resumen");
        l.fechaCreacion = rs.getTimestamp("fecha_creacion_liquidacion");
        l.fechaAprobacion = rs.getTimestamp("fecha_aprobacion_liquidacion");
        l.fechaPago = rs.getTimestamp("fecha_pago_liquidacion");
        l.referenciaPago = rs.getString("referencia_pago_liquidacion");
        l.comprobante = rs.getString("comprobante_url_liquidacion");
        l.observacion = rs.getString("observacion_liquidacion");
        return l;
    }

    public boolean aprobarLiquidacion(Connection conn, int idLiquidacion, int idAprobador)
            throws SQLException {
        String sql = "UPDATE liquidacion SET estado_liquidacion = 'APROBADA', "
                + "id_aprobado_por = ?, fecha_aprobacion_liquidacion = NOW() "
                + "WHERE id_liquidacion = ? AND estado_liquidacion = 'PREPARADA' "
                + "AND (id_preparado_por IS NULL OR id_preparado_por <> ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idAprobador);
            ps.setInt(2, idLiquidacion);
            ps.setInt(3, idAprobador);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean sincronizarMetodoLiquidacion(Connection conn, int idLiquidacion, int idMetodo,
            String resumen) throws SQLException {
        String sql = "UPDATE liquidacion SET id_metodo_pago_creador = ?, metodo_pago_resumen = ? "
                + "WHERE id_liquidacion = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idMetodo);
            ps.setString(2, resumen);
            ps.setInt(3, idLiquidacion);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean registrarPagoLiquidacion(Connection conn, int idLiquidacion, int idPagadoPor,
            String referencia, String comprobante, String observacion) throws SQLException {
        String sql = "UPDATE liquidacion SET estado_liquidacion = 'PAGADA', id_pagado_por = ?, "
                + "fecha_pago_liquidacion = NOW(), referencia_pago_liquidacion = ?, "
                + "comprobante_url_liquidacion = ?, observacion_liquidacion = ? "
                + "WHERE id_liquidacion = ? AND estado_liquidacion = 'APROBADA' "
                + "AND (id_aprobado_por IS NULL OR id_aprobado_por <> ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPagadoPor);
            ps.setString(2, referencia != null ? referencia.trim() : "");
            ps.setString(3, comprobante);
            ps.setString(4, observacion);
            ps.setInt(5, idLiquidacion);
            ps.setInt(6, idPagadoPor);
            int n = ps.executeUpdate();
            if (n <= 0) return false;
        }
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE movimiento_creador SET estado_movimiento_creador = 'PAGADO' "
                + "WHERE id_liquidacion = ? AND estado_movimiento_creador = 'EN_LIQUIDACION'")) {
            ps.setInt(1, idLiquidacion);
            ps.executeUpdate();
        }
        return true;
    }

    public boolean rechazarLiquidacion(Connection conn, int idLiquidacion, int idAprobador,
            String motivo) throws SQLException {
        String sql = "UPDATE liquidacion SET estado_liquidacion = 'RECHAZADA', "
                + "id_aprobado_por = ?, fecha_aprobacion_liquidacion = NOW(), "
                + "observacion_liquidacion = ? WHERE id_liquidacion = ? "
                + "AND estado_liquidacion = 'PREPARADA' "
                + "AND (id_preparado_por IS NULL OR id_preparado_por <> ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idAprobador);
            ps.setString(2, motivo);
            ps.setInt(3, idLiquidacion);
            ps.setInt(4, idAprobador);
            if (ps.executeUpdate() <= 0) return false;
        }
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE movimiento_creador SET estado_movimiento_creador = 'DISPONIBLE', "
                + "id_liquidacion = NULL WHERE id_liquidacion = ? "
                + "AND estado_movimiento_creador = 'EN_LIQUIDACION'")) {
            ps.setInt(1, idLiquidacion);
            ps.executeUpdate();
        }
        return true;
    }

    // ---------------- Metodos de pago del creador ----------------

    public List<MetodoPago> listarMetodos(int idUsuario) {
        List<MetodoPago> lista = new ArrayList<>();
        String sql = "SELECT id_metodo_pago_creador, id_usuario_creador, tipo_metodo_creador, "
                + "banco_metodo_creador, tipo_cuenta_metodo_creador, numero_cuenta_cifrado, "
                + "titular_cifrado, tipo_documento_titular, documento_titular_cifrado, "
                + "ultimos4_metodo_creador, estado_metodo_creador, predeterminado_metodo_creador, "
                + "motivo_rechazo_metodo FROM metodo_pago_creador WHERE id_usuario_creador = ? "
                + "ORDER BY predeterminado_metodo_creador DESC, id_metodo_pago_creador DESC";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapearMetodo(rs));
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.listarMetodos", e);
        }
        return lista;
    }

    public MetodoPago buscarMetodo(int id) {
        String sql = "SELECT id_metodo_pago_creador, id_usuario_creador, tipo_metodo_creador, "
                + "banco_metodo_creador, tipo_cuenta_metodo_creador, numero_cuenta_cifrado, "
                + "titular_cifrado, tipo_documento_titular, documento_titular_cifrado, "
                + "ultimos4_metodo_creador, estado_metodo_creador, predeterminado_metodo_creador, "
                + "motivo_rechazo_metodo FROM metodo_pago_creador WHERE id_metodo_pago_creador = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapearMetodo(rs);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.buscarMetodo", e);
        }
        return null;
    }

    private MetodoPago mapearMetodo(ResultSet rs) throws SQLException {
        MetodoPago m = new MetodoPago();
        m.idMetodo = rs.getInt("id_metodo_pago_creador");
        m.idUsuario = rs.getInt("id_usuario_creador");
        m.tipo = rs.getString("tipo_metodo_creador");
        m.banco = rs.getString("banco_metodo_creador");
        m.tipoCuenta = rs.getString("tipo_cuenta_metodo_creador");
        m.numeroCifrado = rs.getString("numero_cuenta_cifrado");
        m.titularCifrado = rs.getString("titular_cifrado");
        m.tipoDocumento = rs.getString("tipo_documento_titular");
        m.documentoCifrado = rs.getString("documento_titular_cifrado");
        m.ultimos4 = rs.getString("ultimos4_metodo_creador");
        m.estado = rs.getString("estado_metodo_creador");
        m.predeterminado = rs.getBoolean("predeterminado_metodo_creador");
        m.motivoRechazo = rs.getString("motivo_rechazo_metodo");
        return m;
    }

    public int crearMetodo(Connection conn, MetodoPago m) throws SQLException {
        String sql = "INSERT INTO metodo_pago_creador (id_usuario_creador, tipo_metodo_creador, "
                + "banco_metodo_creador, tipo_cuenta_metodo_creador, numero_cuenta_cifrado, "
                + "titular_cifrado, tipo_documento_titular, documento_titular_cifrado, "
                + "ultimos4_metodo_creador, estado_metodo_creador, predeterminado_metodo_creador) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'PENDIENTE', ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, m.idUsuario);
            ps.setString(2, m.tipo);
            ps.setString(3, m.banco);
            ps.setString(4, m.tipoCuenta);
            ps.setString(5, m.numeroCifrado);
            ps.setString(6, m.titularCifrado);
            ps.setString(7, m.tipoDocumento);
            ps.setString(8, m.documentoCifrado);
            ps.setString(9, m.ultimos4);
            ps.setBoolean(10, m.predeterminado);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    m.idMetodo = rs.getInt(1);
                    return m.idMetodo;
                }
            }
        }
        throw new SQLException("No se pudo crear el metodo de pago");
    }

    public boolean actualizarMetodo(int id, int idUsuario, String tipo, String banco,
            String tipoCuenta, String numeroCifrado, String titularCifrado, String tipoDoc,
            String documentoCifrado, String ultimos4, boolean predeterminado) {
        String sql = "UPDATE metodo_pago_creador SET tipo_metodo_creador = ?, "
                + "banco_metodo_creador = ?, tipo_cuenta_metodo_creador = ?, "
                + "numero_cuenta_cifrado = ?, titular_cifrado = ?, tipo_documento_titular = ?, "
                + "documento_titular_cifrado = ?, ultimos4_metodo_creador = ?, "
                + "predeterminado_metodo_creador = ?, estado_metodo_creador = 'PENDIENTE', "
                + "motivo_rechazo_metodo = NULL WHERE id_metodo_pago_creador = ? "
                + "AND id_usuario_creador = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tipo);
            ps.setString(2, banco);
            ps.setString(3, tipoCuenta);
            ps.setString(4, numeroCifrado);
            ps.setString(5, titularCifrado);
            ps.setString(6, tipoDoc);
            ps.setString(7, documentoCifrado);
            ps.setString(8, ultimos4);
            ps.setBoolean(9, predeterminado);
            ps.setInt(10, id);
            ps.setInt(11, idUsuario);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.actualizarMetodo", e);
            return false;
        }
    }

    public boolean eliminarMetodo(int id, int idUsuario) {
        String sql = "DELETE FROM metodo_pago_creador WHERE id_metodo_pago_creador = ? "
                + "AND id_usuario_creador = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.setInt(2, idUsuario);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.eliminarMetodo", e);
            return false;
        }
    }

    public boolean predeterminarMetodo(int id, int idUsuario) {
        try (Connection conn = Conexion.getConnection()) {
            boolean auto = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE metodo_pago_creador SET predeterminado_metodo_creador = 0 "
                        + "WHERE id_usuario_creador = ?")) {
                    ps.setInt(1, idUsuario);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE metodo_pago_creador SET predeterminado_metodo_creador = 1 "
                        + "WHERE id_metodo_pago_creador = ? AND id_usuario_creador = ?")) {
                    ps.setInt(1, id);
                    ps.setInt(2, idUsuario);
                    boolean ok = ps.executeUpdate() > 0;
                    conn.commit();
                    return ok;
                }
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(auto);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.predeterminarMetodo", e);
            return false;
        }
    }

    public boolean verificarMetodo(int id, boolean verificado, String motivo) {
        String sql = "UPDATE metodo_pago_creador SET estado_metodo_creador = ?, "
                + "motivo_rechazo_metodo = ? WHERE id_metodo_pago_creador = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, verificado ? "VERIFICADO" : "RECHAZADO");
            ps.setString(2, verificado ? null : motivo);
            ps.setInt(3, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.verificarMetodo", e);
            return false;
        }
    }

    public MetodoPago metodoPredeterminadoVerificado(Connection conn, int idUsuario)
            throws SQLException {
        String sql = "SELECT id_metodo_pago_creador, id_usuario_creador, tipo_metodo_creador, "
                + "banco_metodo_creador, tipo_cuenta_metodo_creador, numero_cuenta_cifrado, "
                + "titular_cifrado, tipo_documento_titular, documento_titular_cifrado, "
                + "ultimos4_metodo_creador, estado_metodo_creador, predeterminado_metodo_creador, "
                + "motivo_rechazo_metodo FROM metodo_pago_creador "
                + "WHERE id_usuario_creador = ? AND estado_metodo_creador = 'VERIFICADO' "
                + "ORDER BY predeterminado_metodo_creador DESC, id_metodo_pago_creador DESC LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapearMetodo(rs);
            }
        }
        return null;
    }

    public List<String> advertenciasInicio() {
        List<String> avisos = new ArrayList<>();
        String sql = "SELECT "
                + "(SELECT COUNT(*) FROM usuario u LEFT JOIN docente d ON d.id_docente=u.id_usuario "
                + " WHERE u.rol_usuario='DOCENTE' AND (d.id_docente IS NULL OR d.aprobado_docente=0)) AS docentes_sin_perfil, "
                + "(SELECT COUNT(*) FROM usuario_rol ur JOIN rol r ON r.id_rol=ur.id_rol "
                + " WHERE r.codigo_rol='ADMINISTRADOR' AND ur.activo_usuario_rol=1) AS admins_rbac";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                if (rs.getInt("admins_rbac") == 0) {
                    avisos.add("No hay administradores activos en usuario_rol");
                }
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.advertenciasInicio", e);
        }
        return avisos;
    }

    // ---------------- Administracion de planes y reglas ----------------

    public boolean actualizarPlanPrecios(int idPlan, BigDecimal mensual, BigDecimal anual) {
        String sql = "UPDATE plan_creador SET precio_mensual_plan_creador = ?, "
                + "precio_anual_plan_creador = ? WHERE id_plan_creador = ? AND activo_plan_creador = 1";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, mensual);
            ps.setBigDecimal(2, anual);
            ps.setInt(3, idPlan);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.actualizarPlanPrecios", e);
            return false;
        }
    }

    public boolean actualizarReglaComision(int idRegla, BigDecimal porcentaje) {
        String sql = "UPDATE regla_comision r JOIN plan_creador p ON p.id_plan_creador = r.id_plan_creador "
                + "SET r.porcentaje_comision = ? "
                + "WHERE r.id_regla_comision = ? AND r.activo_regla = 1 AND p.activo_plan_creador = 1";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, porcentaje);
            ps.setInt(2, idRegla);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.actualizarReglaComision", e);
            return false;
        }
    }

    // ---------------- Creadores (panel financiero) ----------------

    public static class CreadorResumen {
        public int idUsuario;
        public String nombre;
        public String email;
        public boolean activo;
        public String planCodigo = "FREE";
        public String planNombre = "Free";
        public String codigoDirecto;
        public LocalDate proximoCorte;
        public LocalDate ultimoCorte;
        public LocalDate fechaAncla;
        public BigDecimal saldoPendiente = BigDecimal.ZERO;
        public BigDecimal saldoDisponible = BigDecimal.ZERO;
        public BigDecimal saldoEnLiquidacion = BigDecimal.ZERO;
        public BigDecimal saldoPagado = BigDecimal.ZERO;
        public int metodosVerificados;
    }

    public List<CreadorResumen> listarCreadoresResumen() {
        List<CreadorResumen> lista = new ArrayList<>();
        String sql = "SELECT DISTINCT u.id_usuario, u.nombre_usuario, u.email_usuario, u.activo_usuario, "
                + "pf.codigo_directo_creador, pf.fecha_ancla_creador, pf.ultimo_corte_creador, pf.proximo_corte_creador, "
                + "(SELECT p.codigo_plan_creador FROM suscripcion_creador s JOIN plan_creador p ON p.id_plan_creador=s.id_plan_creador "
                + " WHERE s.id_usuario_creador=u.id_usuario AND s.estado_suscripcion_creador='ACTIVA' "
                + " AND s.fecha_inicio_suscripcion_creador<=NOW() AND s.fecha_fin_suscripcion_creador>NOW() "
                + " AND p.activo_plan_creador=1 ORDER BY s.fecha_fin_suscripcion_creador DESC LIMIT 1) AS plan_codigo, "
                + "(SELECT p.nombre_plan_creador FROM suscripcion_creador s JOIN plan_creador p ON p.id_plan_creador=s.id_plan_creador "
                + " WHERE s.id_usuario_creador=u.id_usuario AND s.estado_suscripcion_creador='ACTIVA' "
                + " AND s.fecha_inicio_suscripcion_creador<=NOW() AND s.fecha_fin_suscripcion_creador>NOW() "
                + " AND p.activo_plan_creador=1 ORDER BY s.fecha_fin_suscripcion_creador DESC LIMIT 1) AS plan_nombre, "
                + "(SELECT COALESCE(SUM(m.monto_movimiento_creador),0) FROM movimiento_creador m "
                + " WHERE m.id_usuario_creador=u.id_usuario AND m.estado_movimiento_creador='DISPONIBLE' AND m.id_liquidacion IS NULL) AS disponible, "
                + "(SELECT COALESCE(SUM(m.monto_movimiento_creador),0) FROM movimiento_creador m "
                + " WHERE m.id_usuario_creador=u.id_usuario AND m.estado_movimiento_creador='PENDIENTE') AS pendiente, "
                + "(SELECT COALESCE(SUM(m.monto_movimiento_creador),0) FROM movimiento_creador m "
                + " WHERE m.id_usuario_creador=u.id_usuario AND m.estado_movimiento_creador IN ('EN_LIQUIDACION','PAGADO')) AS liquidado, "
                + "(SELECT COALESCE(SUM(m.monto_movimiento_creador),0) FROM movimiento_creador m "
                + " WHERE m.id_usuario_creador=u.id_usuario AND m.estado_movimiento_creador='PAGADO') AS pagado, "
                + "(SELECT COUNT(*) FROM metodo_pago_creador mp WHERE mp.id_usuario_creador=u.id_usuario AND mp.estado_metodo_creador='VERIFICADO') AS metodos "
                + "FROM usuario u "
                + "LEFT JOIN perfil_financiero_creador pf ON pf.id_usuario_creador=u.id_usuario "
                + "WHERE u.rol_usuario='DOCENTE' OR EXISTS (SELECT 1 FROM usuario_rol ur2 "
                + " JOIN rol r2 ON r2.id_rol=ur2.id_rol WHERE ur2.id_usuario=u.id_usuario "
                + " AND ur2.activo_usuario_rol=1 AND r2.activo_rol=1 AND r2.codigo_rol='DOCENTE') "
                + "ORDER BY u.id_usuario";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                CreadorResumen c = new CreadorResumen();
                c.idUsuario = rs.getInt("id_usuario");
                c.nombre = rs.getString("nombre_usuario");
                c.email = rs.getString("email_usuario");
                c.activo = rs.getBoolean("activo_usuario");
                String codigo = rs.getString("plan_codigo");
                String nombre = rs.getString("plan_nombre");
                c.planCodigo = codigo != null ? codigo : "FREE";
                c.planNombre = nombre != null ? nombre : "Free";
                c.codigoDirecto = rs.getString("codigo_directo_creador");
                Date fa = rs.getDate("fecha_ancla_creador");
                Date uc = rs.getDate("ultimo_corte_creador");
                Date pc = rs.getDate("proximo_corte_creador");
                c.fechaAncla = fa != null ? fa.toLocalDate() : null;
                c.ultimoCorte = uc != null ? uc.toLocalDate() : null;
                c.proximoCorte = pc != null ? pc.toLocalDate() : null;
                c.saldoPendiente = nvl(rs.getBigDecimal("pendiente"));
                c.saldoDisponible = nvl(rs.getBigDecimal("disponible"));
                c.saldoEnLiquidacion = nvl(rs.getBigDecimal("liquidado"));
                c.saldoPagado = nvl(rs.getBigDecimal("pagado"));
                c.metodosVerificados = rs.getInt("metodos");
                lista.add(c);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.listarCreadoresResumen", e);
        }
        return lista;
    }

    private static BigDecimal nvl(BigDecimal b) {
        return b != null ? b : BigDecimal.ZERO;
    }

    public BigDecimal saldoEnLiquidacion(int idUsuario) {
        String sql = "SELECT COALESCE(SUM(monto_movimiento_creador),0) FROM movimiento_creador "
                + "WHERE id_usuario_creador = ? AND id_liquidacion IS NOT NULL "
                + "AND estado_movimiento_creador IN ('EN_LIQUIDACION','PAGADO')";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return nvl(rs.getBigDecimal(1));
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.saldoEnLiquidacion", e);
        }
        return BigDecimal.ZERO;
    }

    // ---------------- Auditoria ----------------

    public void registrarAuditoria(Integer actorId, String accion, String entidad, String idEntidad,
            String detalle, String ip) {
        String sql = "INSERT INTO auditoria_evento (id_usuario_actor, accion_auditoria, "
                + "entidad_auditoria, id_entidad_auditoria, detalle_auditoria, ip_auditoria) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (actorId != null && actorId > 0) ps.setInt(1, actorId); else ps.setNull(1, Types.INTEGER);
            ps.setString(2, accion);
            ps.setString(3, entidad);
            ps.setString(4, idEntidad);
            ps.setString(5, detalle != null && detalle.length() > 4000 ? detalle.substring(0, 4000) : detalle);
            ps.setString(6, ip);
            ps.executeUpdate();
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.registrarAuditoria", e);
        }
    }

    // ---------------- Eventos Wompi y configuracion pagos terceros ----------------

    public EventoWompi registrarEvento(String clave, String tipo, String ambiente,
            String idTransaccion, String referencia, String estado, long montoCentavos,
            String checksum) throws SQLException {
        EventoWompi e = new EventoWompi();
        e.clave = clave;
        try (Connection conn = Conexion.getConnection()) {
            String sql = "INSERT INTO evento_wompi (clave_evento, tipo_evento, ambiente_evento, "
                    + "id_transaccion_evento, referencia_evento, estado_transaccion_evento, "
                    + "monto_centavos_evento, checksum_evento, procesado_evento) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 0) "
                    + "ON DUPLICATE KEY UPDATE id_evento_wompi = LAST_INSERT_ID(id_evento_wompi)";
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, clave);
                ps.setString(2, tipo);
                ps.setString(3, ambiente);
                ps.setString(4, idTransaccion);
                ps.setString(5, referencia);
                ps.setString(6, estado);
                ps.setLong(7, montoCentavos);
                ps.setString(8, checksum);
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) e.idEvento = rs.getLong(1);
                }
            }
            String sel = "SELECT procesado_evento, error_evento FROM evento_wompi WHERE id_evento_wompi = ?";
            try (PreparedStatement ps = conn.prepareStatement(sel)) {
                ps.setLong(1, e.idEvento);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        e.procesado = rs.getBoolean(1);
                        e.error = rs.getString(2);
                    }
                }
            }
        }
        return e;
    }

    public void marcarEventoProcesado(long idEvento, boolean ok, String error) {
        String sql = "UPDATE evento_wompi SET procesado_evento = ?, error_evento = ?, "
                + "fecha_procesado_evento = NOW() WHERE id_evento_wompi = ?";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, ok);
            ps.setString(2, error);
            ps.setLong(3, idEvento);
            ps.executeUpdate();
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.marcarEventoProcesado", e);
        }
    }

    public boolean pagosTercerosActivos() {
        String sql = "SELECT activo_pagos_terceros FROM configuracion_pagos_terceros "
                + "WHERE id_configuracion_pagos_terceros = 1";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() && rs.getBoolean(1);
        } catch (SQLException e) {
            return false;
        }
    }

    public boolean guardarConfigPagosTerceros(boolean activo, String ambiente, String apiKeyCifrada,
            String userPrincipalId) {
        String sql = "INSERT INTO configuracion_pagos_terceros (id_configuracion_pagos_terceros, "
                + "activo_pagos_terceros, ambiente_pagos_terceros, api_key_cifrada, user_principal_id) "
                + "VALUES (1, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE activo_pagos_terceros = VALUES(activo_pagos_terceros), "
                + "ambiente_pagos_terceros = VALUES(ambiente_pagos_terceros), "
                + "api_key_cifrada = COALESCE(VALUES(api_key_cifrada), api_key_cifrada), "
                + "user_principal_id = VALUES(user_principal_id)";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, activo);
            ps.setString(2, ambiente);
            ps.setString(3, apiKeyCifrada);
            ps.setString(4, userPrincipalId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            LogUtil.error(LOG, "FinanzasDAO.guardarConfigPagosTerceros", e);
            return false;
        }
    }

    private static String generarCodigoDirecto() {
        final String abc = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";
        StringBuilder sb = new StringBuilder(10);
        for (int i = 0; i < 10; i++) sb.append(abc.charAt(RANDOM.nextInt(abc.length())));
        return sb.toString();
    }
}
