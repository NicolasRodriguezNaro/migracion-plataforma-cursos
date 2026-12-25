package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.config.Conexion;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import proyectasaber.domain.Curso;
import proyectasaber.domain.CursoVersion;
import proyectasaber.domain.JsonParser;
import proyectasaber.domain.JsonWriter;
import proyectasaber.domain.SecretosUtil;
import proyectasaber.domain.enums.EstadoCursoVersion;
import proyectasaber.service.ServicioPagosWompi.TransaccionWompi;

/**
 * Reglas de negocio de planes de creadores, compra de cursos con Wompi,
 * metodos de cobro, libro de saldos, liquidaciones mensuales y doble control.
 */
@Service
public class FinanzasService {

    private static final Logger LOG = Logger.getLogger(FinanzasService.class.getName());
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final BigDecimal CIEN = new BigDecimal("100");
    private static final BigDecimal CERO = new BigDecimal("0.00");

    public static class ErrorNegocio extends Exception {
        public ErrorNegocio(String mensaje) { super(mensaje); }
    }

    public static class ErrorPermiso extends Exception {
        public ErrorPermiso(String mensaje) { super(mensaje); }
    }

    public static class ErrorFirma extends Exception {
        public ErrorFirma(String mensaje) { super(mensaje); }
    }

    public static class ErrorTransitorio extends Exception {
        public ErrorTransitorio(String mensaje) { super(mensaje); }
    }

    public static class CheckoutOrden {
        public FinanzasJpaService.Orden orden;
        public String firma;
        public String publicKey;
        public String entorno;
        public long montoCentavos;
        public String descripcion;
    }

    public static class CheckoutSuscripcion {
        public int idSuscripcion;
        public int idPago;
        public String referencia;
        public BigDecimal monto;
        public long montoCentavos;
        public String firma;
        public String publicKey;
        public String entorno;
        public String planCodigo;
        public String planNombre;
        public String periodo;
        public String descripcion;
        public boolean renovacion;
    }

    public static class ResultadoPagoOrden {
        public int idOrden;
        public String referencia;
        public String estado;
        public String transaccion;
        public String metodo;
        public int idInscripcion;
        public boolean yaPagada;
        public List<FinanzasJpaService.OrdenDetalle> detalles = new ArrayList<>();
    }

    public static class ResultadoSuscripcion {
        public int idSuscripcion;
        public int idPago;
        public int idPlan;
        public String planCodigo;
        public String planNombre;
        public String periodo;
        public String estado;
        public String transaccion;
        public String metodo;
        public BigDecimal monto;
        public Date fechaInicio;
        public Date fechaFin;
        public boolean yaActiva;
    }

    private final FinanzasJpaService dao;
    private final RolJpaService rolJpaService;
    private final CursoJpaService cursoJpaService;
    private final CursoVersionService versionService;
    private final ServicioPagosWompi wompi = new ServicioPagosWompi();
    private final ConfiguracionPagosWompiService configuracionPagosWompiService;
    private final UsuarioJpaService usuarioJpaService;

    public FinanzasService(ConfiguracionPagosWompiService configuracionPagosWompiService,
                           CursoJpaService cursoJpaService,
                           CursoVersionService versionService,
                           RolJpaService rolJpaService,
                           UsuarioJpaService usuarioJpaService,
                           FinanzasJpaService finanzasJpaService) {
        this.configuracionPagosWompiService = configuracionPagosWompiService;
        this.cursoJpaService = cursoJpaService;
        this.versionService = versionService;
        this.rolJpaService = rolJpaService;
        this.usuarioJpaService = usuarioJpaService;
        this.dao = finanzasJpaService;
    }

    // ------------------------------------------------------------------
    // Utilidades
    // ------------------------------------------------------------------

    public static String ahoraTexto() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
    }

    private static BigDecimal nvl(BigDecimal v) {
        return v != null ? v : CERO;
    }

    private static BigDecimal escala(BigDecimal v) {
        return nvl(v).setScale(2, RoundingMode.HALF_UP);
    }

    private static long centavos(BigDecimal monto) throws ErrorNegocio {
        try {
            return escala(monto).movePointRight(2).longValueExact();
        } catch (ArithmeticException e) {
            throw new ErrorNegocio("Monto de pago no valido");
        }
    }

    private static Date agregarPeriodo(Date inicio, String periodo) {
        Calendar c = Calendar.getInstance();
        c.setTime(inicio != null ? inicio : new Date());
        if ("ANUAL".equalsIgnoreCase(periodo)) c.add(Calendar.YEAR, 1);
        else c.add(Calendar.MONTH, 1);
        return c.getTime();
    }

    private static Date sumarDias(Date base, int dias) {
        return new Date((base != null ? base : new Date()).getTime() + dias * 24L * 60L * 60L * 1000L);
    }

    private static String ref(String prefijo, int uid, int id) {
        return prefijo + "-" + uid + "-" + id + "-" + System.currentTimeMillis()
                + String.format(Locale.ROOT, "%02d", RANDOM.nextInt(100));
    }

    private static String sha256Hex(String texto) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(texto.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                String h = Integer.toHexString(0xff & b);
                if (h.length() == 1) sb.append('0');
                sb.append(h);
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo calcular SHA-256", e);
        }
    }

    private static String texto(Object v) {
        if (v == null) return "";
        if (v instanceof BigDecimal) return ((BigDecimal) v).stripTrailingZeros().toPlainString();
        if (v instanceof Double || v instanceof Float) {
            return new BigDecimal(v.toString()).stripTrailingZeros().toPlainString();
        }
        return String.valueOf(v);
    }

    private static String fecha(Date d) {
        if (d == null) return null;
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(d);
    }

    private static String fechaDia(java.time.LocalDate d) {
        return d != null ? d.toString() : null;
    }

    private static Map<String, Object> mapa(Object... pares) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i + 1 < pares.length; i += 2) {
            m.put(String.valueOf(pares[i]), pares[i + 1]);
        }
        return m;
    }

    private void recargarWompi() {
        wompi.recargarConfiguracion(configuracionPagosWompiService);
    }

    private void exigirWompiConfigurado() throws ErrorNegocio {
        recargarWompi();
        if (!wompi.estaConfigurado()) {
            throw new ErrorNegocio("Wompi no esta configurado. Completa las credenciales antes de cobrar.");
        }
    }

    // ------------------------------------------------------------------
    // Planes y reglas
    // ------------------------------------------------------------------

    public FinanzasJpaService.PlanCreador planActualDocente(int idDocente) {
        FinanzasJpaService.PlanCreador p = dao.planActivoDocente(idDocente);
        if (p != null && p.activo) return p;
        p = dao.buscarPlanPorCodigo("FREE");
        if (p != null && p.activo) return p;
        List<FinanzasJpaService.PlanCreador> activos = dao.listarPlanes(true);
        return activos.isEmpty() ? null : activos.get(0);
    }

    private FinanzasJpaService.ReglaComision reglaAplicable(Connection conn, FinanzasJpaService.PlanCreador plan,
            String origen) throws SQLException {
        FinanzasJpaService.ReglaComision r = null;
        if (plan != null) r = dao.reglaVigente(conn, plan.idPlan, origen);
        if (r == null) {
            FinanzasJpaService.PlanCreador free = dao.buscarPlanPorCodigo("FREE");
            if (free != null) r = dao.reglaVigente(conn, free.idPlan, origen);
        }
        return r;
    }

    public Map<String, Object> catalogoPlanes(boolean incluirInactivos) {
        List<Map<String, Object>> planes = new ArrayList<>();
        for (FinanzasJpaService.PlanCreador p : dao.listarPlanes(!incluirInactivos)) {
            planes.add(planMap(p));
        }
        return mapa("planes", planes, "soloActivos", !incluirInactivos,
                "nota", "Solo los planes Free y Pro estan activos con recaudo centralizado.");
    }

    private Map<String, Object> planMap(FinanzasJpaService.PlanCreador p) {
        return mapa(
                "id", p.idPlan,
                "codigo", p.codigo,
                "nombre", p.nombre,
                "descripcion", p.descripcion,
                "precioMensual", p.precioMensual,
                "precioAnual", p.precioAnual,
                "recaudo", p.recaudo,
                "activo", p.activo,
                "orden", p.orden,
                "comisionDirecta", p.comisionDirecta,
                "comisionPlataforma", p.comisionPlataforma);
    }

    public Map<String, Object> actualizarPlan(int idPlan, BigDecimal mensual, BigDecimal anual,
            int actorId, String ip) throws ErrorNegocio {
        FinanzasJpaService.PlanCreador p = dao.buscarPlan(idPlan);
        if (p == null) throw new ErrorNegocio("Plan no encontrado");
        if (!p.activo) {
            throw new ErrorNegocio("Solo se pueden modificar planes activos (Free y Pro)");
        }
        BigDecimal m = escala(mensual);
        BigDecimal a = escala(anual);
        if (m.compareTo(BigDecimal.ZERO) < 0 || a.compareTo(BigDecimal.ZERO) < 0
                || m.compareTo(new BigDecimal("10000000")) > 0
                || a.compareTo(new BigDecimal("100000000")) > 0) {
            throw new ErrorNegocio("Precios de plan fuera de rango");
        }
        if ("FREE".equals(p.codigo) && (m.compareTo(BigDecimal.ZERO) != 0 || a.compareTo(BigDecimal.ZERO) != 0)) {
            throw new ErrorNegocio("El plan Free debe permanecer en $0");
        }
        if (!dao.actualizarPlanPrecios(idPlan, m, a)) {
            throw new ErrorNegocio("No se pudo actualizar el plan");
        }
        dao.registrarAuditoria(actorId, "PLAN_ACTUALIZADO", "plan_creador", String.valueOf(idPlan),
                "mensual=" + m + ", anual=" + a, ip);
        return mapa("mensaje", "Plan actualizado", "plan", planMap(dao.buscarPlan(idPlan)));
    }

    public Map<String, Object> actualizarReglaComision(int idRegla, BigDecimal porcentaje,
            int actorId, String ip) throws ErrorNegocio {
        if (porcentaje == null) throw new ErrorNegocio("Porcentaje requerido");
        BigDecimal pct = porcentaje.setScale(2, RoundingMode.HALF_UP);
        if (pct.compareTo(BigDecimal.ZERO) < 0 || pct.compareTo(CIEN) > 0) {
            throw new ErrorNegocio("El porcentaje debe estar entre 0 y 100");
        }
        if (!dao.actualizarReglaComision(idRegla, pct)) {
            throw new ErrorNegocio("Regla no encontrada o pertenece a un plan inactivo");
        }
        dao.registrarAuditoria(actorId, "REGLA_COMISION_ACTUALIZADA", "regla_comision",
                String.valueOf(idRegla), "porcentaje=" + pct, ip);
        return mapa("mensaje", "Regla de comision actualizada");
    }

    /** Lista las reglas vigentes de los planes activos para administracion. */
    public List<Map<String, Object>> listarReglasPlanesActivos() {
        List<Map<String, Object>> lista = new ArrayList<>();
        for (FinanzasJpaService.PlanCreador p : dao.listarPlanes(true)) {
            try (Connection conn = Conexion.getConnection()) {
                for (String origen : new String[]{"DIRECTA", "PLATAFORMA"}) {
                    FinanzasJpaService.ReglaComision r = dao.reglaVigente(conn, p.idPlan, origen);
                    if (r != null) {
                        lista.add(mapa("idRegla", r.idRegla, "idPlan", p.idPlan, "plan", p.nombre,
                                "codigoPlan", p.codigo, "origen", r.origen,
                                "porcentaje", r.porcentaje, "activo", r.activo));
                    }
                }
            } catch (SQLException e) {
                LOG.log(Level.WARNING, "No se pudieron cargar reglas del plan " + p.codigo, e);
            }
        }
        return lista;
    }

    // ------------------------------------------------------------------
    // Compra de cursos
    // ------------------------------------------------------------------

    public CheckoutOrden crearOrden(int idComprador, int idCurso, Integer idVersionSolicitada,
            String codigoRef, String ip) throws ErrorNegocio, SQLException {
        Curso curso = cursoJpaService.buscarPorId(idCurso);
        if (curso == null) throw new ErrorNegocio("Curso no encontrado");
        if (!curso.activoCurso) throw new ErrorNegocio("El curso no esta activo");
        if (curso.precioCurso == null || curso.precioCurso.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ErrorNegocio("Este curso es gratuito; usa la inscripcion normal");
        }
        if (curso.idDocente == idComprador) {
            throw new ErrorNegocio("No puedes comprar tu propio curso");
        }
        if (!rolJpaService.tieneRol(curso.idDocente, "DOCENTE")) {
            throw new ErrorNegocio("El curso no tiene un docente titular valido");
        }

        CursoVersion version = null;
        if (idVersionSolicitada != null && idVersionSolicitada > 0) {
            version = versionService.buscarPorId(idVersionSolicitada);
            if (version == null || version.idCurso != idCurso
                    || version.estadoCursoVersion != EstadoCursoVersion.APROBADO) {
                throw new ErrorNegocio("La version del curso no esta aprobada");
            }
        } else {
            version = versionService.obtenerVersionAprobadaCurso(idCurso);
        }
        if (version == null) throw new ErrorNegocio("El curso no tiene una version aprobada");

        exigirWompiConfigurado();

        FinanzasJpaService.PlanCreador plan = planActualDocente(curso.idDocente);
        FinanzasJpaService.PerfilFinanciero perfil;
        try (Connection conn = Conexion.getConnection()) {
            perfil = dao.obtenerOCrearPerfil(conn, curso.idDocente);
        }
        String origen = "PLATAFORMA";
        if (codigoRef != null && !codigoRef.trim().isEmpty()
                && perfil.codigoDirecto != null && codigoRef.trim().equals(perfil.codigoDirecto)) {
            origen = "DIRECTA";
        }

        BigDecimal base = escala(curso.precioCurso);
        BigDecimal porcentaje = BigDecimal.ZERO;
        Integer idRegla = null;
        try (Connection conn = Conexion.getConnection()) {
            FinanzasJpaService.ReglaComision regla = reglaAplicable(conn, plan, origen);
            if (regla != null) {
                idRegla = regla.idRegla;
                porcentaje = escala(regla.porcentaje);
            } else if (plan != null) {
                porcentaje = escala("DIRECTA".equals(origen) ? plan.comisionDirecta : plan.comisionPlataforma);
            }
        }
        BigDecimal impuestos = CERO;
        BigDecimal costoPasarela = CERO;
        BigDecimal comision = base.multiply(porcentaje).divide(CIEN, 2, RoundingMode.HALF_UP);
        BigDecimal neto = base.subtract(comision).subtract(impuestos).subtract(costoPasarela);
        if (neto.compareTo(BigDecimal.ZERO) < 0) neto = CERO;

        String referencia = ref("ORD", idComprador, idCurso);
        long montoCentavos = centavos(base);
        if (montoCentavos <= 0) throw new ErrorNegocio("Monto de curso no valido");

        int idOrden;
        try (Connection conn = Conexion.getConnection()) {
            Integer existente = dao.inscripcionExistente(conn, idComprador, version.getIdCursoVersion());
            if (existente != null) {
                throw new ErrorNegocio("Ya estas inscrito en este curso");
            }
            boolean auto = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                FinanzasJpaService.Orden orden = new FinanzasJpaService.Orden();
                orden.referencia = referencia;
                orden.idComprador = idComprador;
                orden.total = base;
                orden.estado = "PENDIENTE";
                orden.origen = origen;

                FinanzasJpaService.OrdenDetalle det = new FinanzasJpaService.OrdenDetalle();
                det.idCurso = idCurso;
                det.idCursoVersion = version.getIdCursoVersion();
                det.idDocente = curso.idDocente;
                String titulo = version.tituloCursoVersion != null ? version.tituloCursoVersion : ("Curso " + idCurso);
                det.titulo = titulo.length() > 200 ? titulo.substring(0, 200) : titulo;
                det.precio = base;
                det.origen = origen;
                det.idRegla = idRegla;
                det.porcentaje = porcentaje;
                det.baseCalculo = base;
                det.impuestos = impuestos;
                det.costoPasarela = costoPasarela;
                det.comision = comision;
                det.netoCreador = neto;

                idOrden = dao.crearOrden(conn, orden, det);
                orden.idOrden = idOrden;
                if (ip != null && !ip.trim().isEmpty()) {
                    try (PreparedStatement ps = conn.prepareStatement(
                            "UPDATE orden SET ip_creacion_orden = ? WHERE id_orden = ?")) {
                        ps.setString(1, ip.length() > 45 ? ip.substring(0, 45) : ip);
                        ps.setInt(2, idOrden);
                        ps.executeUpdate();
                    }
                }
                conn.commit();
                CheckoutOrden co = new CheckoutOrden();
                co.orden = orden;
                co.orden.detalles.add(det);
                co.montoCentavos = montoCentavos;
                co.firma = wompi.generarFirma(referencia, (int) montoCentavos);
                co.publicKey = wompi.getPublicKey();
                co.entorno = ServicioPagosWompi.entornoParaPublicKey(wompi.getPublicKey());
                co.descripcion = "Curso: " + det.titulo;
                if (co.firma == null || co.firma.isEmpty()) {
                    throw new ErrorNegocio("No se pudo generar la firma de pago");
                }
                dao.registrarAuditoria(idComprador, "ORDEN_CREADA", "orden", String.valueOf(idOrden),
                        "referencia=" + referencia + ", curso=" + idCurso + ", origen=" + origen
                                + ", total=" + base + ", comision=" + comision, ip);
                return co;
            } catch (SQLException | ErrorNegocio e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(auto);
            }
        }
    }

    public ResultadoPagoOrden confirmarPagoOrden(int idUsuario, String referencia, String transaccionId)
            throws ErrorNegocio, ErrorPermiso, SQLException {
        if (referencia == null || referencia.trim().isEmpty()) {
            throw new ErrorNegocio("Referencia de orden requerida");
        }
        FinanzasJpaService.Orden orden = dao.buscarOrdenPorReferencia(referencia.trim());
        if (orden == null) throw new ErrorNegocio("Orden no encontrada");
        if (orden.idComprador != idUsuario) {
            throw new ErrorPermiso("No autorizado para confirmar esta orden");
        }
        if ("PAGADA".equals(orden.estado)) {
            return resultadoDesdeOrden(orden, true, null, null);
        }
        if (!ServicioPagosWompi.esTransaccionIdValido(transaccionId)) {
            throw new ErrorNegocio("Identificador de transaccion no valido");
        }
        exigirWompiConfigurado();
        TransaccionWompi tx = wompi.consultarTransaccion(transaccionId.trim());
        if (tx == null) {
            throw new ErrorNegocio("No se pudo verificar la transaccion con Wompi");
        }
        if (!"APPROVED".equalsIgnoreCase(tx.status)) {
            throw new ErrorNegocio("La transaccion no fue aprobada (estado: " + tx.status + ")");
        }
        if (tx.reference == null || !tx.reference.equals(orden.referencia)) {
            throw new ErrorNegocio("La transaccion no corresponde a esta orden");
        }
        long esperado = centavos(orden.total);
        if (tx.amountInCents != esperado) {
            throw new ErrorNegocio("El monto de la transaccion no coincide con la orden");
        }
        return procesarPagoOrdenAprobado(orden.referencia, transaccionId.trim(), tx.amountInCents,
                tx.paymentMethodType != null && !tx.paymentMethodType.isEmpty()
                        ? tx.paymentMethodType : "WOMPI");
    }

    public ResultadoPagoOrden procesarPagoOrdenAprobado(String referencia, String transaccionId,
            long amountInCents, String metodo) throws ErrorNegocio, SQLException {
        if (transaccionId == null || transaccionId.trim().isEmpty()) {
            throw new ErrorNegocio("Transaccion requerida");
        }
        String txId = transaccionId.trim();
        Date ahora = new Date();
        try (Connection conn = Conexion.getConnection()) {
            boolean auto = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                FinanzasJpaService.Orden previa = dao.buscarOrdenPorReferencia(referencia);
                if (previa == null) throw new ErrorNegocio("Orden no encontrada");
                FinanzasJpaService.Orden orden = dao.bloquearOrden(conn, previa.idOrden);
                if (orden == null) throw new ErrorNegocio("Orden no encontrada");
                if ("PAGADA".equals(orden.estado)) {
                    conn.commit();
                    return resultadoDesdeOrden(orden, true, txId, metodo);
                }
                if (!"PENDIENTE".equals(orden.estado)) {
                    throw new ErrorNegocio("La orden no esta pendiente de pago");
                }
                long esperado = centavos(orden.total);
                if (amountInCents != esperado) {
                    throw new ErrorNegocio("El monto de la transaccion no coincide con la orden");
                }
                String txExistente = dao.transaccionPagoOrden(conn, orden.idOrden);
                if (txExistente != null && !txExistente.trim().isEmpty() && !txId.equals(txExistente)) {
                    throw new ErrorNegocio("La orden ya tiene otra transaccion registrada");
                }
                if (dao.existeTransaccionOrden(txId) && !txId.equals(txExistente)) {
                    throw new ErrorNegocio("La transaccion ya fue usada en otra orden");
                }

                Integer primeraInscripcion = null;
                for (FinanzasJpaService.OrdenDetalle det : orden.detalles) {
                    Integer idIns = dao.inscripcionExistente(conn, orden.idComprador, det.idCursoVersion);
                    if (idIns == null) {
                        idIns = dao.crearInscripcionCompra(conn, orden.idComprador,
                                det.idCursoVersion, orden.idOrden);
                    }
                    det.idInscripcion = idIns;
                    if (primeraInscripcion == null) primeraInscripcion = idIns;
                    dao.actualizarDetalleInscripcion(conn, det.idDetalle, idIns);

                    FinanzasJpaService.PerfilFinanciero perfil = dao.obtenerOCrearPerfil(conn, det.idDocente);
                    int dias = perfil.diasReserva > 0 ? perfil.diasReserva : 7;
                    Date disponible = sumarDias(ahora, dias);
                    BigDecimal neto = nvl(det.netoCreador);
                    if (neto.compareTo(BigDecimal.ZERO) > 0) {
                        dao.registrarMovimiento(conn, det.idDocente, "VENTA", det.idDetalle, neto,
                                "PENDIENTE", "Venta de curso: " + det.titulo,
                                "VENTA-ORD-" + det.idDetalle, disponible);
                    }
                    dao.fijarAnclaSiNull(conn, det.idDocente, java.time.LocalDate.now());
                }
                dao.aprobarPagoOrden(conn, orden.idOrden, txId,
                        metodo != null && !metodo.trim().isEmpty() ? metodo.trim() : "WOMPI", ahora);
                orden.estado = "PAGADA";
                orden.fechaPago = ahora;
                conn.commit();

                ResultadoPagoOrden res = resultadoDesdeOrden(orden, false, txId, metodo);
                res.idInscripcion = primeraInscripcion != null ? primeraInscripcion : 0;
                dao.registrarAuditoria(orden.idComprador, "ORDEN_PAGADA", "orden",
                        String.valueOf(orden.idOrden),
                        "referencia=" + referencia + ", tx=" + txId + ", monto=" + orden.total
                                + ", metodo=" + metodo, null);
                return res;
            } catch (SQLException | ErrorNegocio e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(auto);
            }
        }
    }

    private ResultadoPagoOrden resultadoDesdeOrden(FinanzasJpaService.Orden orden, boolean yaPagada,
            String tx, String metodo) {
        ResultadoPagoOrden r = new ResultadoPagoOrden();
        r.idOrden = orden.idOrden;
        r.referencia = orden.referencia;
        r.estado = orden.estado;
        r.transaccion = tx;
        r.metodo = metodo;
        r.yaPagada = yaPagada;
        r.detalles = orden.detalles;
        r.idInscripcion = 0;
        if (orden.detalles != null && !orden.detalles.isEmpty()
                && orden.detalles.get(0).idInscripcion != null) {
            r.idInscripcion = orden.detalles.get(0).idInscripcion;
        }
        return r;
    }

    public Map<String, Object> checkoutOrdenMap(CheckoutOrden c) {
        return mapa(
                "ok", true,
                "idOrden", c.orden.idOrden,
                "referencia", c.orden.referencia,
                "monto", c.orden.total,
                "montoCentavos", c.montoCentavos,
                "moneda", "COP",
                "firma", c.firma,
                "publicKey", c.publicKey,
                "entorno", c.entorno,
                "descripcion", c.descripcion,
                "origen", c.orden.origen,
                "estado", c.orden.estado);
    }

    public Map<String, Object> resultadoPagoOrdenMap(ResultadoPagoOrden r) {
        List<Map<String, Object>> dets = new ArrayList<>();
        for (FinanzasJpaService.OrdenDetalle d : r.detalles) {
            dets.add(mapa("idDetalle", d.idDetalle, "idCurso", d.idCurso,
                    "idCursoVersion", d.idCursoVersion, "titulo", d.titulo,
                    "precio", d.precio, "idInscripcion", d.idInscripcion));
        }
        return mapa(
                "mensaje", r.yaPagada ? "La orden ya estaba pagada" : "Pago confirmado exitosamente",
                "idOrden", r.idOrden,
                "referencia", r.referencia,
                "estado", r.estado,
                "transaccion", r.transaccion,
                "metodoPago", r.metodo,
                "idInscripcion", r.idInscripcion,
                "yaPagada", r.yaPagada,
                "detalles", dets);
    }

    public Map<String, Object> ordenMap(FinanzasJpaService.Orden o) {
        if (o == null) return null;
        List<Map<String, Object>> dets = new ArrayList<>();
        if (o.detalles != null) {
            for (FinanzasJpaService.OrdenDetalle d : o.detalles) {
                dets.add(mapa("idDetalle", d.idDetalle, "idCurso", d.idCurso,
                        "idCursoVersion", d.idCursoVersion, "titulo", d.titulo,
                        "precio", d.precio, "origen", d.origen,
                        "porcentajeComision", d.porcentaje, "montoComision", d.comision,
                        "montoNetoCreador", d.netoCreador, "idInscripcion", d.idInscripcion));
            }
        }
        return mapa(
                "idOrden", o.idOrden,
                "referencia", o.referencia,
                "idComprador", o.idComprador,
                "total", o.total,
                "estado", o.estado,
                "origen", o.origen,
                "fechaCreacion", fecha(o.fechaCreacion),
                "fechaPago", fecha(o.fechaPago),
                "detalles", dets);
    }

    public List<Map<String, Object>> misOrdenes(int idUsuario, int limite) {
        List<Map<String, Object>> lista = new ArrayList<>();
        for (FinanzasJpaService.Orden o : dao.listarOrdenesComprador(idUsuario, limite)) {
            lista.add(ordenMap(o));
        }
        return lista;
    }

    // ------------------------------------------------------------------
    // Suscripciones de creadores (plan Pro)
    // ------------------------------------------------------------------

    public CheckoutSuscripcion crearCheckoutSuscripcion(int idUsuario, String codigoPlan,
            String periodo, String ip) throws ErrorNegocio, ErrorPermiso, SQLException {
        if (!rolJpaService.tieneRol(idUsuario, "DOCENTE")) {
            throw new ErrorPermiso("Solo los docentes pueden contratar planes de creador");
        }
        String codigo = codigoPlan == null ? "PRO" : codigoPlan.trim().toUpperCase(Locale.ROOT);
        String per = periodo == null ? "MENSUAL" : periodo.trim().toUpperCase(Locale.ROOT);
        if (!"MENSUAL".equals(per) && !"ANUAL".equals(per)) {
            throw new ErrorNegocio("Periodo no valido (MENSUAL o ANUAL)");
        }
        FinanzasJpaService.PlanCreador plan = dao.buscarPlanPorCodigo(codigo);
        if (plan == null || !plan.activo) {
            throw new ErrorNegocio("Plan no disponible o inactivo");
        }
        if ("FREE".equals(plan.codigo) || plan.precioMensual.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ErrorNegocio("El plan Free se asigna automaticamente y no requiere pago");
        }
        BigDecimal monto = escala("ANUAL".equals(per) ? plan.precioAnual : plan.precioMensual);
        if (monto.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ErrorNegocio("El plan no tiene precio configurado para ese periodo");
        }
        exigirWompiConfigurado();

        // Renovacion: si ya hay un Pro activo, el nuevo periodo inicia al vencer.
        Date ahora = new Date();
        Date inicio = ahora;
        boolean renovacion = false;
        for (FinanzasJpaService.SuscripcionCreador s : dao.listarSuscripcionesUsuario(idUsuario)) {
            if ("ACTIVA".equals(s.estado) && s.fechaFin != null && s.fechaFin.after(ahora)
                    && (s.planCodigo != null && !"FREE".equalsIgnoreCase(s.planCodigo))) {
                if (s.fechaFin.after(inicio)) {
                    inicio = s.fechaFin;
                    renovacion = true;
                }
            }
        }
        Date fin = agregarPeriodo(inicio, per);
        String referencia = ref("SUSB", idUsuario, plan.idPlan);
        long montoCentavos = centavos(monto);
        if (montoCentavos <= 0) throw new ErrorNegocio("Monto de suscripcion no valido");

        dao.cancelarPendientesSuscripcion(idUsuario);

        int idSusc;
        int idPago;
        try (Connection conn = Conexion.getConnection()) {
            boolean auto = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                idSusc = dao.crearSuscripcionPendiente(conn, idUsuario, plan.idPlan, per, inicio, fin);
                idPago = dao.crearPagoSuscripcionPendiente(conn, idSusc, monto, referencia);
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(auto);
            }
        }
        CheckoutSuscripcion c = new CheckoutSuscripcion();
        c.idSuscripcion = idSusc;
        c.idPago = idPago;
        c.referencia = referencia;
        c.monto = monto;
        c.montoCentavos = montoCentavos;
        c.firma = wompi.generarFirma(referencia, (int) montoCentavos);
        c.publicKey = wompi.getPublicKey();
        c.entorno = ServicioPagosWompi.entornoParaPublicKey(wompi.getPublicKey());
        c.planCodigo = plan.codigo;
        c.planNombre = plan.nombre;
        c.periodo = per;
        c.descripcion = "Plan " + plan.nombre + " " + (per.equals("ANUAL") ? "anual" : "mensual") + " - ProyectaSaber";
        c.renovacion = renovacion;
        if (c.firma == null || c.firma.isEmpty()) throw new ErrorNegocio("No se pudo generar la firma de pago");
        dao.registrarAuditoria(idUsuario, "SUSCRIPCION_INICIADA", "pago_suscripcion_creador",
                String.valueOf(idPago), "referencia=" + referencia + ", plan=" + codigo + ", monto=" + monto, ip);
        return c;
    }

    public Map<String, Object> checkoutSuscripcionMap(CheckoutSuscripcion c) {
        return mapa(
                "ok", true,
                "idSuscripcion", c.idSuscripcion,
                "idPago", c.idPago,
                "referencia", c.referencia,
                "monto", c.monto,
                "montoCentavos", c.montoCentavos,
                "moneda", "COP",
                "firma", c.firma,
                "publicKey", c.publicKey,
                "entorno", c.entorno,
                "planCodigo", c.planCodigo,
                "planNombre", c.planNombre,
                "periodo", c.periodo,
                "descripcion", c.descripcion,
                "renovacion", c.renovacion);
    }

    public ResultadoSuscripcion confirmarPagoSuscripcion(int idUsuario, String referencia,
            String transaccionId) throws ErrorNegocio, ErrorPermiso, SQLException {
        if (referencia == null || referencia.trim().isEmpty()) {
            throw new ErrorNegocio("Referencia de suscripcion requerida");
        }
        FinanzasJpaService.PagoSuscripcion pago = dao.buscarPagoSuscripcionPorReferencia(referencia.trim());
        if (pago == null) throw new ErrorNegocio("Pago de suscripcion no encontrado");
        FinanzasJpaService.SuscripcionCreador susc = dao.buscarSuscripcion(pago.idSuscripcion);
        if (susc == null) throw new ErrorNegocio("Suscripcion no encontrada");
        if (susc.idUsuario != idUsuario) {
            throw new ErrorPermiso("No autorizado para confirmar esta suscripcion");
        }
        if ("APROBADO".equals(pago.estado) || "ACTIVA".equals(susc.estado)) {
            return resultadoSuscripcion(susc, pago, true);
        }
        if (!ServicioPagosWompi.esTransaccionIdValido(transaccionId)) {
            throw new ErrorNegocio("Identificador de transaccion no valido");
        }
        exigirWompiConfigurado();
        TransaccionWompi tx = wompi.consultarTransaccion(transaccionId.trim());
        if (tx == null) throw new ErrorNegocio("No se pudo verificar la transaccion con Wompi");
        if (!"APPROVED".equalsIgnoreCase(tx.status)) {
            throw new ErrorNegocio("La transaccion no fue aprobada (estado: " + tx.status + ")");
        }
        return procesarPagoSuscripcionAprobado(referencia.trim(), transaccionId.trim(), tx, idUsuario);
    }

    public ResultadoSuscripcion procesarPagoSuscripcionAprobado(String referencia, String transaccionId,
            TransaccionWompi tx, int idUsuarioEsperado) throws ErrorNegocio, ErrorPermiso, SQLException {
        Date ahora = new Date();
        try (Connection conn = Conexion.getConnection()) {
            boolean auto = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                FinanzasJpaService.PagoSuscripcion pago = dao.buscarPagoSuscripcionPorReferencia(conn, referencia);
                if (pago == null) throw new ErrorNegocio("Pago de suscripcion no encontrado");
                FinanzasJpaService.SuscripcionCreador susc = dao.buscarSuscripcion(conn, pago.idSuscripcion);
                if (susc == null) throw new ErrorNegocio("Suscripcion no encontrada");
                if (idUsuarioEsperado > 0 && susc.idUsuario != idUsuarioEsperado) {
                    throw new ErrorPermiso("No autorizado para confirmar esta suscripcion");
                }
                if ("APROBADO".equals(pago.estado)) {
                    conn.commit();
                    return resultadoSuscripcion(susc, pago, true);
                }
                if ("RECHAZADO".equals(pago.estado) || "ANULADO".equals(pago.estado)) {
                    throw new ErrorNegocio("El pago de la suscripcion no esta disponible");
                }
                if ("CANCELADA".equals(susc.estado)) {
                    throw new ErrorNegocio("La suscripcion fue cancelada");
                }
                if (tx != null) {
                    if (tx.reference != null && !referencia.equals(tx.reference)) {
                        throw new ErrorNegocio("La transaccion no corresponde a esta suscripcion");
                    }
                    long esperado = centavos(pago.monto);
                    if (tx.amountInCents != esperado) {
                        throw new ErrorNegocio("El monto de la transaccion no coincide con la suscripcion");
                    }
                }
                FinanzasJpaService.PlanCreador plan = dao.buscarPlan(susc.idPlan);
                if (plan == null || !plan.activo) {
                    throw new ErrorNegocio("El plan de la suscripcion ya no esta disponible");
                }
                Date inicio = susc.fechaInicio != null ? susc.fechaInicio : ahora;
                Date fin = susc.fechaFin;
                if (fin == null || !fin.after(ahora)) {
                    inicio = ahora;
                    fin = agregarPeriodo(ahora, susc.periodo);
                }
                String metodo = tx != null && tx.paymentMethodType != null && !tx.paymentMethodType.isEmpty()
                        ? tx.paymentMethodType : "WOMPI";
                if (!dao.activarSuscripcion(conn, susc.idSuscripcion, pago.idPago, transaccionId,
                        metodo, ahora, inicio, fin)) {
                    throw new ErrorNegocio("No se pudo activar la suscripcion");
                }
                if (plan.precioMensual.compareTo(BigDecimal.ZERO) > 0
                        || plan.precioAnual.compareTo(BigDecimal.ZERO) > 0) {
                    dao.fijarAnclaSiNull(conn, susc.idUsuario, java.time.LocalDate.now());
                }
                conn.commit();
                susc.estado = "ACTIVA";
                susc.fechaInicio = inicio;
                susc.fechaFin = fin;
                pago.estado = "APROBADO";
                pago.transaccionWompi = transaccionId;
                pago.metodo = metodo;
                pago.fechaPago = ahora;
                ResultadoSuscripcion res = resultadoSuscripcion(susc, pago, false);
                res.planNombre = plan.nombre;
                res.planCodigo = plan.codigo;
                dao.registrarAuditoria(susc.idUsuario, "SUSCRIPCION_ACTIVADA", "suscripcion_creador",
                        String.valueOf(susc.idSuscripcion),
                        "plan=" + plan.codigo + ", periodo=" + susc.periodo + ", monto=" + pago.monto
                                + ", tx=" + transaccionId, null);
                return res;
            } catch (SQLException | ErrorNegocio | ErrorPermiso e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(auto);
            }
        }
    }

    private ResultadoSuscripcion resultadoSuscripcion(FinanzasJpaService.SuscripcionCreador susc,
            FinanzasJpaService.PagoSuscripcion pago, boolean yaActiva) {
        ResultadoSuscripcion r = new ResultadoSuscripcion();
        r.idSuscripcion = susc.idSuscripcion;
        r.idPago = pago.idPago;
        r.idPlan = susc.idPlan;
        r.planCodigo = susc.planCodigo;
        r.planNombre = susc.planNombre;
        r.periodo = susc.periodo;
        r.estado = susc.estado;
        r.transaccion = pago.transaccionWompi;
        r.metodo = pago.metodo;
        r.monto = pago.monto;
        r.fechaInicio = susc.fechaInicio;
        r.fechaFin = susc.fechaFin;
        r.yaActiva = yaActiva;
        return r;
    }

    public Map<String, Object> resultadoSuscripcionMap(ResultadoSuscripcion r) {
        return mapa(
                "mensaje", r.yaActiva ? "La suscripcion ya estaba activa" : "Suscripcion activada correctamente",
                "idSuscripcion", r.idSuscripcion,
                "idPago", r.idPago,
                "idPlan", r.idPlan,
                "planCodigo", r.planCodigo,
                "planNombre", r.planNombre,
                "periodo", r.periodo,
                "estado", r.estado,
                "transaccionWompi", r.transaccion,
                "metodoPago", r.metodo,
                "monto", r.monto,
                "fechaInicio", fecha(r.fechaInicio),
                "fechaFin", fecha(r.fechaFin),
                "yaActiva", r.yaActiva);
    }

    public Map<String, Object> cancelarSuscripcion(int idUsuario, int idSuscripcion)
            throws ErrorNegocio, ErrorPermiso, SQLException {
        try (Connection conn = Conexion.getConnection()) {
            boolean auto = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                FinanzasJpaService.SuscripcionCreador s = dao.buscarSuscripcion(conn, idSuscripcion);
                if (s == null) throw new ErrorNegocio("Suscripcion no encontrada");
                if (s.idUsuario != idUsuario) throw new ErrorPermiso("No autorizado");
                if (!"ACTIVA".equals(s.estado) && !"PENDIENTE".equals(s.estado)) {
                    throw new ErrorNegocio("La suscripcion no se puede cancelar en su estado actual");
                }
                if (!dao.cancelarSuscripcion(conn, idSuscripcion, idUsuario)) {
                    throw new ErrorNegocio("No se pudo cancelar la suscripcion");
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE pago_suscripcion_creador SET estado_pago_creador = 'ANULADO' "
                        + "WHERE id_suscripcion_creador = ? AND estado_pago_creador = 'PENDIENTE'")) {
                    ps.setInt(1, idSuscripcion);
                    ps.executeUpdate();
                }
                conn.commit();
                dao.registrarAuditoria(idUsuario, "SUSCRIPCION_CANCELADA", "suscripcion_creador",
                        String.valueOf(idSuscripcion), "plan=" + s.planCodigo, null);
                return mapa("mensaje", "Suscripcion cancelada");
            } catch (SQLException | ErrorNegocio | ErrorPermiso e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(auto);
            }
        }
    }

    // ------------------------------------------------------------------
    // Metodos de cobro del docente
    // ------------------------------------------------------------------

    private static String validarYNormalizarTipo(String tipo) throws ErrorNegocio {
        String t = tipo == null ? "" : tipo.trim().toUpperCase(Locale.ROOT);
        if (!"CUENTA_BANCARIA".equals(t) && !"NEQUI".equals(t) && !"BRE_B".equals(t)) {
            throw new ErrorNegocio("Tipo de metodo de cobro no valido");
        }
        return t;
    }

    private static String ultimos4(String numero) {
        String limpio = numero == null ? "" : numero.replaceAll("\\s+", "");
        if (limpio.length() <= 4) return limpio;
        return limpio.substring(limpio.length() - 4);
    }

    private void validarDatosMetodo(String tipo, String banco, String tipoCuenta, String numero,
            String titular, String tipoDoc, String documento) throws ErrorNegocio {
        if (titular == null || titular.trim().length() < 2 || titular.trim().length() > 120) {
            throw new ErrorNegocio("El titular es obligatorio (2 a 120 caracteres)");
        }
        if (numero == null || numero.trim().isEmpty()) throw new ErrorNegocio("El numero o llave es obligatorio");
        String num = numero.trim();
        if ("CUENTA_BANCARIA".equals(tipo)) {
            if (banco == null || banco.trim().length() < 2 || banco.trim().length() > 100) {
                throw new ErrorNegocio("El banco es obligatorio para cuenta bancaria");
            }
            if (!"AHORROS".equalsIgnoreCase(tipoCuenta) && !"CORRIENTE".equalsIgnoreCase(tipoCuenta)) {
                throw new ErrorNegocio("Tipo de cuenta no valido (AHORROS o CORRIENTE)");
            }
            if (!num.matches("^\\d{6,20}$")) {
                throw new ErrorNegocio("El numero de cuenta debe tener entre 6 y 20 digitos");
            }
        } else if ("NEQUI".equals(tipo)) {
            if (!num.matches("^\\d{10}$")) {
                throw new ErrorNegocio("El numero Nequi debe tener 10 digitos");
            }
        } else if ("BRE_B".equals(tipo)) {
            if (!num.matches("^[A-Za-z0-9@._+-]{4,50}$")) {
                throw new ErrorNegocio("La llave Bre-B no tiene un formato valido");
            }
        }
        if (documento != null && !documento.trim().isEmpty()) {
            if (!documento.trim().matches("^[A-Za-z0-9-]{4,20}$")) {
                throw new ErrorNegocio("Documento del titular no valido");
            }
            if (tipoDoc != null && !tipoDoc.trim().isEmpty()
                    && !tipoDoc.trim().matches("^[A-Za-z]{2,10}$")) {
                throw new ErrorNegocio("Tipo de documento no valido");
            }
        }
    }

    public Map<String, Object> crearMetodo(int idUsuario, String tipo, String banco, String tipoCuenta,
            String numero, String titular, String tipoDoc, String documento, boolean predeterminado,
            String ip) throws ErrorNegocio {
        String t = validarYNormalizarTipo(tipo);
        validarDatosMetodo(t, banco, tipoCuenta, numero, titular, tipoDoc, documento);
        try {
            FinanzasJpaService.MetodoPago m = new FinanzasJpaService.MetodoPago();
            m.idUsuario = idUsuario;
            m.tipo = t;
            m.banco = "CUENTA_BANCARIA".equals(t) ? banco.trim() : null;
            m.tipoCuenta = "CUENTA_BANCARIA".equals(t) ? tipoCuenta.trim().toUpperCase(Locale.ROOT) : null;
            String num = numero.trim();
            m.numeroCifrado = SecretosUtil.cifrar(num);
            m.titularCifrado = SecretosUtil.cifrar(titular.trim());
            m.tipoDocumento = documento != null && !documento.trim().isEmpty()
                    ? (tipoDoc != null ? tipoDoc.trim().toUpperCase(Locale.ROOT) : null) : null;
            m.documentoCifrado = documento != null && !documento.trim().isEmpty()
                    ? SecretosUtil.cifrar(documento.trim()) : null;
            m.ultimos4 = ultimos4(num);
            m.predeterminado = predeterminado;
            int id;
            try (Connection conn = Conexion.getConnection()) {
                id = dao.crearMetodo(conn, m);
            }
            if (predeterminado) dao.predeterminarMetodo(id, idUsuario);
            dao.registrarAuditoria(idUsuario, "METODO_COBRO_CREADO", "metodo_pago_creador",
                    String.valueOf(id), "tipo=" + t + ", ultimos4=" + m.ultimos4, ip);
            return mapa("mensaje", "Metodo de cobro registrado. Queda pendiente de verificacion.",
                    "id", id, "metodo", metodoVistaMap(dao.buscarMetodo(id)));
        } catch (SQLException e) {
            throw new ErrorNegocio("No se pudo registrar el metodo de cobro");
        } catch (IllegalStateException e) {
            throw new ErrorNegocio("No se pudo cifrar la informacion del metodo de cobro");
        }
    }

    public Map<String, Object> actualizarMetodo(int idUsuario, int id, String tipo, String banco,
            String tipoCuenta, String numero, String titular, String tipoDoc, String documento,
            boolean predeterminado, String ip) throws ErrorNegocio, ErrorPermiso {
        FinanzasJpaService.MetodoPago actual = dao.buscarMetodo(id);
        if (actual == null) throw new ErrorNegocio("Metodo de cobro no encontrado");
        if (actual.idUsuario != idUsuario) throw new ErrorPermiso("No autorizado");
        String t = validarYNormalizarTipo(tipo);
        String num = numero;
        if (num == null || num.trim().isEmpty()) {
            // Si no se reenvia el numero, se conserva el cifrado actual.
            num = SecretosUtil.descifrar(actual.numeroCifrado);
        }
        String tit = (titular == null || titular.trim().isEmpty())
                ? SecretosUtil.descifrar(actual.titularCifrado) : titular.trim();
        String doc = documento;
        if (doc == null || doc.trim().isEmpty()) {
            doc = actual.documentoCifrado != null ? SecretosUtil.descifrar(actual.documentoCifrado) : null;
        }
        validarDatosMetodo(t, banco, tipoCuenta, num, tit, tipoDoc, doc);
        try {
            String numCif = SecretosUtil.cifrar(num.trim());
            String titCif = SecretosUtil.cifrar(tit);
            String docCif = doc != null && !doc.trim().isEmpty() ? SecretosUtil.cifrar(doc.trim()) : null;
            String tipoDocumento = docCif != null
                    ? (tipoDoc != null && !tipoDoc.trim().isEmpty() ? tipoDoc.trim().toUpperCase(Locale.ROOT)
                    : actual.tipoDocumento) : null;
            boolean ok = dao.actualizarMetodo(id, idUsuario, t,
                    "CUENTA_BANCARIA".equals(t) ? banco.trim() : null,
                    "CUENTA_BANCARIA".equals(t) ? tipoCuenta.trim().toUpperCase(Locale.ROOT) : null,
                    numCif, titCif, tipoDocumento, docCif, ultimos4(num.trim()), predeterminado);
            if (!ok) throw new ErrorNegocio("No se pudo actualizar el metodo de cobro");
            if (predeterminado) dao.predeterminarMetodo(id, idUsuario);
            dao.registrarAuditoria(idUsuario, "METODO_COBRO_ACTUALIZADO", "metodo_pago_creador",
                    String.valueOf(id), "tipo=" + t, ip);
            return mapa("mensaje", "Metodo actualizado. Queda pendiente de verificacion.",
                    "metodo", metodoVistaMap(dao.buscarMetodo(id)));
        } catch (IllegalStateException e) {
            throw new ErrorNegocio("No se pudo cifrar la informacion del metodo de cobro");
        }
    }

    public Map<String, Object> eliminarMetodo(int idUsuario, int id, String ip)
            throws ErrorNegocio, ErrorPermiso {
        FinanzasJpaService.MetodoPago m = dao.buscarMetodo(id);
        if (m == null) throw new ErrorNegocio("Metodo de cobro no encontrado");
        if (m.idUsuario != idUsuario) throw new ErrorPermiso("No autorizado");
        if (!dao.eliminarMetodo(id, idUsuario)) throw new ErrorNegocio("No se pudo eliminar el metodo");
        dao.registrarAuditoria(idUsuario, "METODO_COBRO_ELIMINADO", "metodo_pago_creador",
                String.valueOf(id), "tipo=" + m.tipo, ip);
        return mapa("mensaje", "Metodo eliminado");
    }

    public Map<String, Object> predeterminarMetodo(int idUsuario, int id) throws ErrorNegocio, ErrorPermiso {
        FinanzasJpaService.MetodoPago m = dao.buscarMetodo(id);
        if (m == null) throw new ErrorNegocio("Metodo de cobro no encontrado");
        if (m.idUsuario != idUsuario) throw new ErrorPermiso("No autorizado");
        if (!dao.predeterminarMetodo(id, idUsuario)) {
            throw new ErrorNegocio("No se pudo marcar como predeterminado");
        }
        return mapa("mensaje", "Metodo predeterminado actualizado");
    }

    public List<Map<String, Object>> listarMetodosUsuario(int idUsuario) {
        List<Map<String, Object>> lista = new ArrayList<>();
        for (FinanzasJpaService.MetodoPago m : dao.listarMetodos(idUsuario)) {
            lista.add(metodoVistaMap(m));
        }
        return lista;
    }

    public List<Map<String, Object>> listarMetodosPendientesVerificacion() {
        List<Map<String, Object>> lista = new ArrayList<>();
        for (FinanzasJpaService.MetodoPagoConCreador mc : dao.listarMetodosPendientesVerificacion()) {
            Map<String, Object> m = metodoVistaMap(mc.metodo);
            m.put("idUsuario", mc.metodo.idUsuario);
            m.put("creadorNombre", mc.creadorNombre);
            m.put("creadorEmail", mc.creadorEmail);
            lista.add(m);
        }
        return lista;
    }

    public Map<String, Object> verificarMetodo(int idMetodo, boolean verificado, String motivo,
            int actorId, String ip) throws ErrorNegocio {
        FinanzasJpaService.MetodoPago m = dao.buscarMetodo(idMetodo);
        if (m == null) throw new ErrorNegocio("Metodo de cobro no encontrado");
        if (!verificado && (motivo == null || motivo.trim().isEmpty())) {
            throw new ErrorNegocio("Indica el motivo del rechazo");
        }
        if (!dao.verificarMetodo(idMetodo, verificado, verificado ? null : motivo.trim())) {
            throw new ErrorNegocio("No se pudo actualizar la verificacion del metodo");
        }
        dao.registrarAuditoria(actorId, verificado ? "METODO_COBRO_VERIFICADO" : "METODO_COBRO_RECHAZADO",
                "metodo_pago_creador", String.valueOf(idMetodo),
                "creador=" + m.idUsuario + ", tipo=" + m.tipo + ", motivo=" + (motivo != null ? motivo : ""), ip);
        return mapa("mensaje", verificado ? "Metodo verificado" : "Metodo rechazado");
    }

    private Map<String, Object> metodoVistaMap(FinanzasJpaService.MetodoPago m) {
        String resumen;
        if ("CUENTA_BANCARIA".equals(m.tipo)) {
            resumen = (m.banco != null ? m.banco : "Cuenta bancaria")
                    + (m.tipoCuenta != null ? " " + m.tipoCuenta : "")
                    + " ****" + (m.ultimos4 != null ? m.ultimos4 : "");
        } else if ("NEQUI".equals(m.tipo)) {
            resumen = "Nequi ****" + (m.ultimos4 != null ? m.ultimos4 : "");
        } else {
            resumen = "Bre-B ****" + (m.ultimos4 != null ? m.ultimos4 : "");
        }
        return mapa(
                "id", m.idMetodo,
                "tipo", m.tipo,
                "banco", m.banco,
                "tipoCuenta", m.tipoCuenta,
                "ultimos4", m.ultimos4,
                "resumen", resumen,
                "estado", m.estado,
                "predeterminado", m.predeterminado,
                "motivoRechazo", m.motivoRechazo);
    }

    private String resumenMetodo(FinanzasJpaService.MetodoPago m) {
        if (m == null) return null;
        if ("CUENTA_BANCARIA".equals(m.tipo)) {
            return (m.banco != null ? m.banco : "Cuenta bancaria")
                    + (m.tipoCuenta != null ? " " + m.tipoCuenta : "") + " ****" + m.ultimos4;
        }
        if ("NEQUI".equals(m.tipo)) return "Nequi ****" + m.ultimos4;
        return "Bre-B ****" + m.ultimos4;
    }

    // ------------------------------------------------------------------
    // Libro de saldos, liquidaciones y doble control
    // ------------------------------------------------------------------

    public Map<String, Object> panelDocente(int idUsuario) {
        Map<String, Object> out = new LinkedHashMap<>();
        FinanzasJpaService.PlanCreador plan = planActualDocente(idUsuario);
        out.put("planActual", plan != null ? planMap(plan) : null);
        List<Map<String, Object>> planes = new ArrayList<>();
        for (FinanzasJpaService.PlanCreador p : dao.listarPlanes(true)) planes.add(planMap(p));
        out.put("planes", planes);

        FinanzasJpaService.PerfilFinanciero perfil;
        try (Connection conn = Conexion.getConnection()) {
            perfil = dao.obtenerOCrearPerfil(conn, idUsuario);
        } catch (SQLException e) {
            perfil = dao.buscarPerfil(idUsuario);
        }
        if (perfil != null) {
            out.put("perfil", mapa(
                    "codigoDirecto", perfil.codigoDirecto,
                    "fechaAncla", fechaDia(perfil.fechaAncla),
                    "ultimoCorte", fechaDia(perfil.ultimoCorte),
                    "proximoCorte", fechaDia(perfil.proximoCorte),
                    "diasReserva", perfil.diasReserva,
                    "minimoPago", perfil.minimoPago,
                    "pagoAutomatico", perfil.pagoAutomatico));
        } else {
            out.put("perfil", null);
        }
        out.put("saldos", mapa(
                "pendiente", nvl(dao.saldoPorEstado(idUsuario, "PENDIENTE")),
                "disponible", nvl(dao.saldoPorEstado(idUsuario, "DISPONIBLE")),
                "enLiquidacion", nvl(dao.saldoEnLiquidacion(idUsuario)),
                "pagado", nvl(dao.saldoTotalPorEstado(idUsuario, "PAGADO"))));

        List<Map<String, Object>> subs = new ArrayList<>();
        for (FinanzasJpaService.SuscripcionCreador s : dao.listarSuscripcionesUsuario(idUsuario)) {
            subs.add(suscripcionMap(s));
        }
        out.put("suscripciones", subs);

        List<Map<String, Object>> movs = new ArrayList<>();
        for (FinanzasJpaService.Movimiento m : dao.listarMovimientos(idUsuario, 60)) {
            movs.add(movimientoMap(m));
        }
        out.put("movimientos", movs);

        List<Map<String, Object>> liqs = new ArrayList<>();
        for (FinanzasJpaService.Liquidacion l : dao.listarLiquidaciones(idUsuario)) {
            liqs.add(liquidacionMap(l));
        }
        out.put("liquidaciones", liqs);
        out.put("metodos", listarMetodosUsuario(idUsuario));
        out.put("pagosTerceros", mapa("activo", false, "modo", "MANUAL",
                "mensaje", "Los pagos a docentes se registran manualmente con doble control hasta habilitar Wompi Pagos a terceros."));
        return out;
    }

    private Map<String, Object> suscripcionMap(FinanzasJpaService.SuscripcionCreador s) {
        return mapa(
                "id", s.idSuscripcion,
                "idPlan", s.idPlan,
                "planCodigo", s.planCodigo,
                "planNombre", s.planNombre,
                "periodo", s.periodo,
                "fechaInicio", fecha(s.fechaInicio),
                "fechaFin", fecha(s.fechaFin),
                "estado", s.estado,
                "renovacionAutomatica", s.renovacionAutomatica,
                "recordatorioEnviado", s.recordatorioEnviado);
    }

    private Map<String, Object> movimientoMap(FinanzasJpaService.Movimiento m) {
        return mapa(
                "id", m.idMovimiento,
                "idUsuario", m.idUsuario,
                "tipo", m.tipo,
                "idDetalle", m.idDetalle,
                "idLiquidacion", m.idLiquidacion,
                "monto", m.monto,
                "estado", m.estado,
                "descripcion", m.descripcion,
                "fechaCreacion", fecha(m.fechaCreacion),
                "fechaDisponible", fecha(m.fechaDisponible));
    }

    public Map<String, Object> liquidacionMap(FinanzasJpaService.Liquidacion l) {
        return mapa(
                "idLiquidacion", l.idLiquidacion,
                "idUsuario", l.idUsuario,
                "nombreCreador", l.nombreCreador,
                "emailCreador", l.emailCreador,
                "periodoInicio", fechaDia(l.periodoInicio),
                "periodoFin", fechaDia(l.periodoFin),
                "fechaCorte", fechaDia(l.fechaCorte),
                "montoBruto", l.bruto,
                "montoComisiones", l.comisiones,
                "retenciones", l.retenciones,
                "ajustes", l.ajustes,
                "montoNeto", l.neto,
                "estado", l.estado,
                "idPreparadoPor", l.idPreparadoPor,
                "idAprobadoPor", l.idAprobadoPor,
                "idPagadoPor", l.idPagadoPor,
                "idMetodo", l.idMetodo,
                "metodoResumen", l.metodoResumen,
                "fechaCreacion", fecha(l.fechaCreacion),
                "fechaAprobacion", fecha(l.fechaAprobacion),
                "fechaPago", fecha(l.fechaPago),
                "referenciaPago", l.referenciaPago,
                "comprobanteUrl", l.comprobante,
                "observacion", l.observacion);
    }

    public Map<String, Object> listarLiquidaciones(Integer idUsuario) {
        List<Map<String, Object>> lista = new ArrayList<>();
        for (FinanzasJpaService.Liquidacion l : dao.listarLiquidaciones(idUsuario)) {
            lista.add(liquidacionMap(l));
        }
        return mapa("liquidaciones", lista);
    }

    public Map<String, Object> liquidacionDetalle(int id) throws ErrorNegocio {
        FinanzasJpaService.Liquidacion l = dao.buscarLiquidacion(id);
        if (l == null) throw new ErrorNegocio("Liquidacion no encontrada");
        return mapa("liquidacion", liquidacionMap(l));
    }

    public Map<String, Object> panelFinanzas() {
        Map<String, Object> out = new LinkedHashMap<>();
        List<Map<String, Object>> creadores = new ArrayList<>();
        for (FinanzasJpaService.CreadorResumen c : dao.listarCreadoresResumen()) {
            creadores.add(mapa(
                    "idUsuario", c.idUsuario,
                    "nombre", c.nombre,
                    "email", c.email,
                    "activo", c.activo,
                    "planCodigo", c.planCodigo,
                    "planNombre", c.planNombre,
                    "codigoDirecto", c.codigoDirecto,
                    "fechaAncla", fechaDia(c.fechaAncla),
                    "ultimoCorte", fechaDia(c.ultimoCorte),
                    "proximoCorte", fechaDia(c.proximoCorte),
                    "saldoPendiente", c.saldoPendiente,
                    "saldoDisponible", c.saldoDisponible,
                    "saldoEnLiquidacion", c.saldoEnLiquidacion,
                    "saldoPagado", c.saldoPagado,
                    "metodosVerificados", c.metodosVerificados));
        }
        out.put("creadores", creadores);
        out.put("liquidaciones", listarLiquidaciones(null).get("liquidaciones"));
        out.put("metodosPendientes", listarMetodosPendientesVerificacion());
        out.put("reglas", listarReglasPlanesActivos());
        out.put("planes", catalogoPlanes(true).get("planes"));
        out.put("pagosTerceros", configPagosTercerosVista());
        return out;
    }

    public FinanzasJpaService.Liquidacion prepararLiquidacion(int idCreador, Integer actorId, String ip)
            throws ErrorNegocio, SQLException {
        FinanzasJpaService.PerfilFinanciero perfil = dao.buscarPerfil(idCreador);
        if (perfil == null) throw new ErrorNegocio("El creador no tiene perfil financiero");
        java.time.LocalDate hoy = java.time.LocalDate.now();
        if (perfil.proximoCorte != null && perfil.proximoCorte.isAfter(hoy)) {
            throw new ErrorNegocio("El proximo corte del creador es " + perfil.proximoCorte
                    + "; aun no corresponde preparar la liquidacion");
        }
        FinanzasJpaService.Liquidacion l = crearLiquidacionSiCumple(idCreador, actorId, ip, hoy);
        if (l == null) {
            throw new ErrorNegocio("No hay saldo disponible suficiente para liquidar (minimo "
                    + (perfil.minimoPago != null ? perfil.minimoPago : "50000.00") + ")");
        }
        return l;
    }

    private FinanzasJpaService.Liquidacion crearLiquidacionSiCumple(int idCreador, Integer actorId,
            String ip, java.time.LocalDate hoy) throws ErrorNegocio, SQLException {
        FinanzasJpaService.PerfilFinanciero perfil = dao.buscarPerfil(idCreador);
        if (perfil == null) return null;
        BigDecimal disponible = nvl(dao.saldoPorEstado(idCreador, "DISPONIBLE"));
        BigDecimal minimo = nvl(perfil.minimoPago);
        if (disponible.compareTo(BigDecimal.ZERO) <= 0 || disponible.compareTo(minimo) < 0) {
            return null;
        }
        Date desde = null;
        if (perfil.ultimoCorte != null) {
            // El periodo liquida desde el dia siguiente al corte anterior.
            desde = java.sql.Date.valueOf(perfil.ultimoCorte.plusDays(1));
        } else if (perfil.fechaAncla != null) {
            desde = java.sql.Date.valueOf(perfil.fechaAncla);
        }
        java.time.LocalDate finPeriodo = perfil.proximoCorte != null ? perfil.proximoCorte : hoy;
        java.time.LocalDate inicioPeriodo = desde != null
                ? new java.sql.Date(desde.getTime()).toLocalDate()
                : (perfil.fechaAncla != null ? perfil.fechaAncla : hoy);
        if (inicioPeriodo.isAfter(finPeriodo)) inicioPeriodo = finPeriodo;

        try (Connection conn = Conexion.getConnection()) {
            boolean auto = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                List<FinanzasJpaService.Movimiento> movs = dao.movimientosDisponiblesParaLiquidar(conn, idCreador);
                if (movs.isEmpty()) {
                    conn.rollback();
                    return null;
                }
                BigDecimal neto = BigDecimal.ZERO;
                BigDecimal bruto = BigDecimal.ZERO;
                BigDecimal comisiones = BigDecimal.ZERO;
                BigDecimal retenciones = BigDecimal.ZERO;
                List<Long> ids = new ArrayList<>();
                for (FinanzasJpaService.Movimiento m : movs) {
                    ids.add(m.idMovimiento);
                    BigDecimal monto = nvl(m.monto);
                    neto = neto.add(monto);
                    if ("VENTA".equals(m.tipo) && m.idDetalle != null) {
                        bruto = bruto.add(nvl(m.precioDetalle));
                        comisiones = comisiones.add(nvl(m.comisionDetalle));
                        retenciones = retenciones.add(nvl(m.otrosCostosDetalle));
                    } else if (monto.compareTo(BigDecimal.ZERO) > 0) {
                        bruto = bruto.add(monto);
                    } else {
                        retenciones = retenciones.add(monto.abs());
                    }
                }
                if (neto.compareTo(minimo) < 0) {
                    conn.rollback();
                    return null;
                }
                FinanzasJpaService.Liquidacion l = new FinanzasJpaService.Liquidacion();
                l.idUsuario = idCreador;
                l.periodoInicio = inicioPeriodo;
                l.periodoFin = finPeriodo;
                l.fechaCorte = hoy;
                l.bruto = escala(bruto);
                l.comisiones = escala(comisiones);
                l.retenciones = escala(retenciones);
                l.ajustes = CERO;
                l.neto = escala(neto);
                l.estado = "PREPARADA";
                l.idPreparadoPor = actorId;
                FinanzasJpaService.MetodoPago metodo = dao.metodoPredeterminadoVerificado(conn, idCreador);
                Integer idMetodo = metodo != null ? metodo.idMetodo : null;
                String resumen = resumenMetodo(metodo);
                int id = dao.crearLiquidacion(conn, l, ids, resumen, idMetodo);
                l.idLiquidacion = id;
                l.idMetodo = idMetodo;
                l.metodoResumen = resumen;
                java.time.LocalDate proximo = (perfil.proximoCorte != null ? perfil.proximoCorte : hoy).plusMonths(1);
                dao.actualizarCorte(conn, idCreador, finPeriodo, proximo);
                conn.commit();
                dao.registrarAuditoria(actorId, "LIQUIDACION_PREPARADA", "liquidacion", String.valueOf(id),
                        "creador=" + idCreador + ", neto=" + l.neto + ", movimientos=" + ids.size(), ip);
                return dao.buscarLiquidacion(id);
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(auto);
            }
        }
    }

    public Map<String, Object> aprobarLiquidacion(int idLiquidacion, int actorId, String ip)
            throws ErrorNegocio, SQLException {
        FinanzasJpaService.Liquidacion l = dao.buscarLiquidacion(idLiquidacion);
        if (l == null) throw new ErrorNegocio("Liquidacion no encontrada");
        if (!"PREPARADA".equals(l.estado)) {
            throw new ErrorNegocio("La liquidacion debe estar PREPARADA para aprobar");
        }
        if (l.idPreparadoPor != null && l.idPreparadoPor == actorId) {
            throw new ErrorNegocio("Doble control: quien prepara la liquidacion no puede aprobarla");
        }
        try (Connection conn = Conexion.getConnection()) {
            boolean auto = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                if (!dao.aprobarLiquidacion(conn, idLiquidacion, actorId)) {
                    throw new ErrorNegocio("No se pudo aprobar la liquidacion (control de segregacion)");
                }
                conn.commit();
            } catch (SQLException | ErrorNegocio e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(auto);
            }
        }
        dao.registrarAuditoria(actorId, "LIQUIDACION_APROBADA", "liquidacion",
                String.valueOf(idLiquidacion), "neto=" + l.neto + ", creador=" + l.idUsuario, ip);
        return liquidacionDetalle(idLiquidacion);
    }

    public Map<String, Object> rechazarLiquidacion(int idLiquidacion, int actorId, String motivo,
            String ip) throws ErrorNegocio, SQLException {
        if (motivo == null || motivo.trim().isEmpty()) {
            throw new ErrorNegocio("Indica el motivo del rechazo");
        }
        FinanzasJpaService.Liquidacion l = dao.buscarLiquidacion(idLiquidacion);
        if (l == null) throw new ErrorNegocio("Liquidacion no encontrada");
        if (!"PREPARADA".equals(l.estado)) {
            throw new ErrorNegocio("La liquidacion debe estar PREPARADA para rechazar");
        }
        if (l.idPreparadoPor != null && l.idPreparadoPor == actorId) {
            throw new ErrorNegocio("Doble control: quien prepara la liquidacion no puede rechazarla");
        }
        try (Connection conn = Conexion.getConnection()) {
            boolean auto = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                if (!dao.rechazarLiquidacion(conn, idLiquidacion, actorId, motivo.trim())) {
                    throw new ErrorNegocio("No se pudo rechazar la liquidacion");
                }
                conn.commit();
            } catch (SQLException | ErrorNegocio e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(auto);
            }
        }
        dao.registrarAuditoria(actorId, "LIQUIDACION_RECHAZADA", "liquidacion",
                String.valueOf(idLiquidacion), "motivo=" + motivo + ", creador=" + l.idUsuario, ip);
        return liquidacionDetalle(idLiquidacion);
    }

    public Map<String, Object> registrarPagoLiquidacion(int idLiquidacion, int actorId,
            String referenciaPago, String comprobanteUrl, String observacion, String ip)
            throws ErrorNegocio, SQLException {
        if (referenciaPago == null || referenciaPago.trim().isEmpty()) {
            throw new ErrorNegocio("La referencia del pago es obligatoria");
        }
        FinanzasJpaService.Liquidacion l = dao.buscarLiquidacion(idLiquidacion);
        if (l == null) throw new ErrorNegocio("Liquidacion no encontrada");
        if (!"APROBADA".equals(l.estado)) {
            throw new ErrorNegocio("Solo se puede registrar pago de una liquidacion APROBADA");
        }
        if (l.idAprobadoPor != null && l.idAprobadoPor == actorId) {
            throw new ErrorNegocio("Doble control: quien aprueba la liquidacion no puede registrar el pago");
        }
        try (Connection conn = Conexion.getConnection()) {
            boolean auto = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                FinanzasJpaService.MetodoPago metodo = dao.metodoPredeterminadoVerificado(conn, l.idUsuario);
                if (metodo == null) {
                    throw new ErrorNegocio("El creador no tiene un metodo de cobro verificado");
                }
                String resumen = resumenMetodo(metodo);
                dao.sincronizarMetodoLiquidacion(conn, idLiquidacion, metodo.idMetodo, resumen);
                if (!dao.registrarPagoLiquidacion(conn, idLiquidacion, actorId,
                        referenciaPago.trim(),
                        comprobanteUrl != null ? comprobanteUrl.trim() : null,
                        observacion != null ? observacion.trim() : null)) {
                    throw new ErrorNegocio("No se pudo registrar el pago de la liquidacion");
                }
                conn.commit();
            } catch (SQLException | ErrorNegocio e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(auto);
            }
        }
        dao.registrarAuditoria(actorId, "LIQUIDACION_PAGADA", "liquidacion",
                String.valueOf(idLiquidacion),
                "referencia=" + referenciaPago + ", neto=" + l.neto + ", creador=" + l.idUsuario
                        + ", modo=MANUAL", ip);
        return liquidacionDetalle(idLiquidacion);
    }

    /** Busca una liquidacion por id para consumo interno/pruebas. */
    public FinanzasJpaService.Liquidacion buscarLiquidacion(int idLiquidacion) {
        return dao.buscarLiquidacion(idLiquidacion);
    }

    // ------------------------------------------------------------------
    // Mantenimiento automatico (vencimientos, reservas, cortes, recordatorios)
    // ------------------------------------------------------------------

    public Map<String, Object> ejecutarMantenimiento() {
        Map<String, Object> res = new LinkedHashMap<>();
        int vencidas = dao.expirarSuscripcionesVencidas();
        res.put("suscripcionesVencidas", vencidas);
        int liberados = dao.liberarMovimientosPendientes();
        res.put("movimientosLiberados", liberados);

        int liqsCreadas = 0;
        int cortesSinMinimo = 0;
        java.time.LocalDate hoy = java.time.LocalDate.now();
        for (FinanzasJpaService.PerfilFinanciero p : dao.perfilesConCorteVencido(hoy)) {
            int guard = 0;
            FinanzasJpaService.PerfilFinanciero actual = dao.buscarPerfil(p.idUsuario);
            while (actual != null && actual.proximoCorte != null
                    && !actual.proximoCorte.isAfter(hoy) && guard++ < 24) {
                try {
                    FinanzasJpaService.Liquidacion l = crearLiquidacionSiCumple(p.idUsuario, null, null, hoy);
                    if (l != null) {
                        liqsCreadas++;
                    } else {
                        cortesSinMinimo++;
                        // Sin saldo suficiente o ya preparada: avanzar el calendario mensual.
                        java.time.LocalDate fin = actual.proximoCorte;
                        java.time.LocalDate prox = fin.plusMonths(1);
                        try (Connection conn = Conexion.getConnection()) {
                            dao.actualizarCorte(conn, p.idUsuario, fin, prox);
                        } catch (SQLException e) {
                            LOG.log(Level.WARNING, "No se pudo avanzar corte de " + p.idUsuario, e);
                            break;
                        }
                    }
                } catch (ErrorNegocio | SQLException e) {
                    LOG.log(Level.WARNING, "No se pudo preparar liquidacion para " + p.idUsuario + ": " + e.getMessage());
                    break;
                }
                actual = dao.buscarPerfil(p.idUsuario);
            }
        }
        res.put("liquidacionesCreadas", liqsCreadas);
        res.put("cortesSinMinimo", cortesSinMinimo);

        int recordatorios = 0;
        for (FinanzasJpaService.SuscripcionCreador s : dao.suscripcionesPorVencer(5)) {
            try {
                proyectasaber.domain.Usuario u = usuarioJpaService.buscarPorId(s.idUsuario);
                boolean enviado = false;
                if (u != null && u.emailUsuario != null) {
                    String nombre = u.nombreUsuario != null ? u.nombreUsuario : "docente";
                    String texto = "Hola " + nombre + ",\n\nTu plan " + s.planNombre
                            + " de ProyectaSaber vence el " + fecha(s.fechaFin)
                            + ". Para mantener los beneficios del plan Pro, realiza la renovacion desde tu panel de finanzas.\n";
                    String html = "<p>Hola " + proyectasaber.domain.JsonUtil.escape(nombre) + ",</p>"
                            + "<p>Tu plan <strong>" + proyectasaber.domain.JsonUtil.escape(s.planNombre)
                            + "</strong> vence el <strong>" + fecha(s.fechaFin) + "</strong>.</p>"
                            + "<p>Renueva desde tu panel de finanzas para mantener los beneficios del plan Pro.</p>";
                    CorreoService.ResultadoEnvio r = CorreoService.enviar(u.emailUsuario,
                            "Tu plan " + s.planNombre + " esta por vencer - ProyectaSaber", texto, html);
                    enviado = r.ok;
                    if (!r.ok) {
                        LOG.warning("No se pudo enviar recordatorio de suscripcion a " + s.idUsuario
                                + ": " + r.detalle);
                    }
                }
                if (enviado) dao.marcarRecordatorioEnviado(s.idSuscripcion);
                if (enviado) recordatorios++;
            } catch (Exception e) {
                LOG.log(Level.WARNING, "Error enviando recordatorio de suscripcion", e);
            }
        }
        res.put("recordatoriosEnviados", recordatorios);
        return res;
    }

    // ------------------------------------------------------------------
    // Configuracion Wompi Pagos a terceros (preparada, inactiva)
    // ------------------------------------------------------------------

    public Map<String, Object> configPagosTercerosVista() {
        boolean activo = dao.pagosTercerosActivos();
        Map<String, Object> m = new LinkedHashMap<>();
        String ambiente = "sandbox";
        String userPrincipal = null;
        boolean hasKey = false;
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT ambiente_pagos_terceros, user_principal_id, api_key_cifrada "
                     + "FROM configuracion_pagos_terceros WHERE id_configuracion_pagos_terceros = 1");
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                ambiente = rs.getString(1);
                userPrincipal = rs.getString(2);
                String key = rs.getString(3);
                hasKey = key != null && !key.trim().isEmpty();
            }
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "No se pudo leer configuracion de pagos a terceros", e);
        }
        m.put("activo", activo && false); // El pago automatico a terceros no esta habilitado.
        m.put("modo", "MANUAL");
        m.put("ambiente", ambiente != null ? ambiente : "sandbox");
        m.put("userPrincipalId", userPrincipal);
        m.put("hasApiKey", hasKey);
        m.put("mensaje", "Wompi Pagos a terceros aun no esta activo. Las liquidaciones se pagan manualmente con doble control.");
        return m;
    }

    public Map<String, Object> guardarConfigPagosTerceros(String ambiente, String userPrincipalId,
            String apiKey, int actorId, String ip) throws ErrorNegocio {
        String amb = ambiente == null ? "sandbox" : ambiente.trim().toLowerCase(Locale.ROOT);
        if (!"sandbox".equals(amb) && !"produccion".equals(amb) && !"production".equals(amb)) {
            throw new ErrorNegocio("Ambiente no valido (sandbox o produccion)");
        }
        if (amb.equals("production")) amb = "produccion";
        if (userPrincipalId != null && userPrincipalId.length() > 100) {
            throw new ErrorNegocio("user_principal_id demasiado largo");
        }
        String keyCifrada = null;
        if (apiKey != null && !apiKey.trim().isEmpty()) {
            try {
                keyCifrada = SecretosUtil.cifrar(apiKey.trim());
            } catch (IllegalStateException e) {
                throw new ErrorNegocio("No se pudo cifrar la API key");
            }
        }
        if (!dao.guardarConfigPagosTerceros(false, amb, keyCifrada,
                userPrincipalId != null ? userPrincipalId.trim() : null)) {
            throw new ErrorNegocio("No se pudo guardar la configuracion");
        }
        dao.registrarAuditoria(actorId, "CONFIG_PAGOS_TERCEROS_ACTUALIZADA",
                "configuracion_pagos_terceros", "1", "ambiente=" + amb + ", activo=false", ip);
        Map<String, Object> out = configPagosTercerosVista();
        out.put("mensaje", "Configuracion preparada. El pago automatico permanece inactivo hasta completar la activacion con Wompi.");
        return out;
    }

    // ------------------------------------------------------------------
    // Webhook Wompi
    // ------------------------------------------------------------------

    public Map<String, Object> procesarWebhookWompi(String cuerpo)
            throws ErrorFirma, ErrorNegocio, ErrorTransitorio {
        Map<String, Object> root;
        try {
            root = JsonParser.parseObjeto(cuerpo);
        } catch (Exception e) {
            throw new ErrorNegocio("Payload JSON no valido");
        }
        recargarWompi();
        if (wompi.eventsSecret == null || wompi.eventsSecret.trim().isEmpty()) {
            throw new ErrorFirma("Secreto de eventos Wompi no configurado");
        }
        String event = texto(root.get("event"));
        Object dataObj = root.get("data");
        if (!(dataObj instanceof Map)) throw new ErrorNegocio("Evento sin data");
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) dataObj;
        Object txObj = data.get("transaction");
        if (!(txObj instanceof Map)) throw new ErrorNegocio("Evento sin transaccion");
        @SuppressWarnings("unchecked")
        Map<String, Object> txMap = (Map<String, Object>) txObj;

        Object sigObj = root.get("signature");
        if (!(sigObj instanceof Map)) throw new ErrorFirma("Evento sin firma");
        @SuppressWarnings("unchecked")
        Map<String, Object> sig = (Map<String, Object>) sigObj;
        Object propsObj = sig.get("properties");
        if (!(propsObj instanceof List)) throw new ErrorFirma("Firma sin propiedades");
        @SuppressWarnings("unchecked")
        List<Object> props = (List<Object>) propsObj;
        String checksumRecibido = texto(sig.get("checksum"));
        if (checksumRecibido.isEmpty()) throw new ErrorFirma("Checksum vacio");
        StringBuilder concat = new StringBuilder();
        for (Object propObj : props) {
            String prop = texto(propObj);
            Object valor = valorRuta(data, prop);
            if (valor == null) throw new ErrorFirma("Propiedad de firma ausente: " + prop);
            concat.append(texto(valor));
        }
        Object timestampObj = root.get("timestamp");
        if (timestampObj == null) throw new ErrorFirma("Timestamp ausente");
        concat.append(texto(timestampObj));
        concat.append(wompi.eventsSecret);
        String esperado = sha256Hex(concat.toString());
        if (!esperado.equalsIgnoreCase(checksumRecibido)) {
            throw new ErrorFirma("Checksum Wompi no valido");
        }

        String txId = texto(txMap.get("id"));
        String estadoEvento = texto(txMap.get("status"));
        String referencia = texto(txMap.get("reference"));
        long montoCentavos = 0;
        Object montoObj = txMap.get("amount_in_cents");
        if (montoObj instanceof Number) montoCentavos = ((Number) montoObj).longValue();
        else if (montoObj != null) {
            try { montoCentavos = Long.parseLong(texto(montoObj)); } catch (Exception e) { montoCentavos = 0; }
        }
        if (txId.isEmpty() || !ServicioPagosWompi.esTransaccionIdValido(txId)) {
            throw new ErrorNegocio("Identificador de transaccion Wompi no valido");
        }
        String clave = sha256Hex(txId + "|" + event + "|" + texto(timestampObj) + "|" + estadoEvento);
        String ambiente = ServicioPagosWompi.entornoParaPublicKey(wompi.getPublicKey());
        FinanzasJpaService.EventoWompi evento;
        try {
            evento = dao.registrarEvento(clave, event, ambiente, txId, referencia,
                    estadoEvento, montoCentavos, checksumRecibido);
        } catch (SQLException e) {
            throw new ErrorTransitorio("No se pudo registrar el evento Wompi");
        }
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("recibido", true);
        if (evento.procesado) {
            resp.put("duplicado", true);
            resp.put("mensaje", "Evento ya procesado");
            return resp;
        }

        // Consulta autoritativa con la llave privada (nunca se confia solo en el payload).
        TransaccionWompi tx;
        try {
            tx = wompi.consultarTransaccion(txId);
        } catch (Exception e) {
            tx = null;
        }
        if (tx == null) {
            dao.marcarEventoProcesado(evento.idEvento, false, "No se pudo consultar la transaccion");
            throw new ErrorTransitorio("No se pudo consultar la transaccion en Wompi");
        }
        String estado = tx.status != null ? tx.status.toUpperCase(Locale.ROOT) : "";
        String ref = tx.reference != null ? tx.reference : referencia;
        try {
            if (ref != null && ref.startsWith("ORD-")) {
                FinanzasJpaService.Orden orden = dao.buscarOrdenPorReferencia(ref);
                if (orden == null) {
                    dao.marcarEventoProcesado(evento.idEvento, true, "Orden no encontrada");
                    resp.put("mensaje", "Orden no encontrada; evento ignorado");
                    return resp;
                }
                if ("APPROVED".equals(estado)) {
                    if (tx.amountInCents != centavos(orden.total)) {
                        dao.marcarEventoProcesado(evento.idEvento, true, "Monto no coincide con la orden");
                        resp.put("mensaje", "Monto no coincide; evento no aplicado");
                        return resp;
                    }
                    ResultadoPagoOrden r = procesarPagoOrdenAprobado(ref, txId, tx.amountInCents,
                            tx.paymentMethodType != null && !tx.paymentMethodType.isEmpty()
                                    ? tx.paymentMethodType : "WOMPI");
                    dao.marcarEventoProcesado(evento.idEvento, true, null);
                    resp.put("idOrden", r.idOrden);
                    resp.put("estado", r.estado);
                    resp.put("mensaje", "Orden pagada");
                } else if ("DECLINED".equals(estado) || "VOIDED".equals(estado) || "ERROR".equals(estado)) {
                    if ("PENDIENTE".equals(orden.estado)) {
                        dao.marcarOrdenRechazada(orden.idOrden, estado, txId, tx.paymentMethodType);
                    }
                    dao.marcarEventoProcesado(evento.idEvento, true, "Transaccion " + estado);
                    resp.put("mensaje", "Transaccion no aprobada");
                } else {
                    dao.marcarEventoProcesado(evento.idEvento, true, "Estado " + estado);
                    resp.put("mensaje", "Estado no final; sin cambios");
                }
            } else if (ref != null && ref.startsWith("SUSB-")) {
                FinanzasJpaService.PagoSuscripcion pago = dao.buscarPagoSuscripcionPorReferencia(ref);
                if (pago == null) {
                    dao.marcarEventoProcesado(evento.idEvento, true, "Pago de suscripcion no encontrado");
                    resp.put("mensaje", "Pago no encontrado; evento ignorado");
                    return resp;
                }
                FinanzasJpaService.SuscripcionCreador susc = dao.buscarSuscripcion(pago.idSuscripcion);
                if (susc == null) {
                    dao.marcarEventoProcesado(evento.idEvento, true, "Suscripcion no encontrada");
                    resp.put("mensaje", "Suscripcion no encontrada; evento ignorado");
                    return resp;
                }
                if ("APPROVED".equals(estado)) {
                    if (tx.amountInCents != centavos(pago.monto)) {
                        dao.marcarEventoProcesado(evento.idEvento, true, "Monto no coincide con la suscripcion");
                        resp.put("mensaje", "Monto no coincide; evento no aplicado");
                        return resp;
                    }
                    ResultadoSuscripcion r = procesarPagoSuscripcionAprobado(ref, txId, tx, 0);
                    dao.marcarEventoProcesado(evento.idEvento, true, null);
                    resp.put("idSuscripcion", r.idSuscripcion);
                    resp.put("estado", r.estado);
                    resp.put("mensaje", "Suscripcion activada");
                } else if ("DECLINED".equals(estado) || "VOIDED".equals(estado) || "ERROR".equals(estado)) {
                    try (Connection conn = Conexion.getConnection()) {
                        dao.marcarPagoSuscripcionRechazado(conn, pago.idPago, txId,
                                tx.paymentMethodType, "RECHAZADO");
                        dao.cancelarSuscripcionPendiente(conn, susc.idSuscripcion);
                    }
                    dao.marcarEventoProcesado(evento.idEvento, true, "Transaccion " + estado);
                    resp.put("mensaje", "Transaccion no aprobada");
                } else {
                    dao.marcarEventoProcesado(evento.idEvento, true, "Estado " + estado);
                    resp.put("mensaje", "Estado no final; sin cambios");
                }
            } else {
                // Referencias legadas (SUB-...) o ajenas: el flujo de su confirmacion
                // sigue en PagoWompiServlet; aqui solo se acusa recibo.
                dao.marcarEventoProcesado(evento.idEvento, true, "Referencia no gestionada por finanzas");
                resp.put("mensaje", "Evento recibido; referencia no gestionada");
            }
        } catch (ErrorNegocio e) {
            dao.marcarEventoProcesado(evento.idEvento, true, e.getMessage());
            LOG.log(Level.WARNING, "Evento Wompi con error de negocio: " + e.getMessage());
            resp.put("mensaje", "Evento recibido con observacion");
        } catch (ErrorPermiso e) {
            dao.marcarEventoProcesado(evento.idEvento, true, e.getMessage());
            resp.put("mensaje", "Evento recibido con observacion");
        } catch (SQLException e) {
            // Falla transitoria de BD: dejar el evento sin procesar para que
            // Wompi reintente y el reintento sea idempotente.
            dao.marcarEventoProcesado(evento.idEvento, false, "Error de base de datos");
            LOG.log(Level.WARNING, "Evento Wompi con error SQL", e);
            throw new ErrorTransitorio("No se pudo procesar el evento");
        }
        return resp;
    }

    private static Object valorRuta(Map<String, Object> base, String ruta) {
        if (ruta == null || ruta.isEmpty()) return null;
        Object actual = base;
        for (String parte : ruta.split("\\.")) {
            if (!(actual instanceof Map)) return null;
            actual = ((Map<?, ?>) actual).get(parte);
        }
        return actual;
    }

    // ------------------------------------------------------------------
    // Utilidades de vista para administracion
    // ------------------------------------------------------------------

    public Map<String, Object> panelAdministracionPlanes() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("planes", catalogoPlanes(true).get("planes"));
        out.put("reglas", listarReglasPlanesActivos());
        out.put("pagosTerceros", configPagosTercerosVista());
        return out;
    }

    public Map<String, Object> jsonMap(Object o) {
        if (o instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<String, Object> m = (Map<String, Object>) o;
            return m;
        }
        return mapa("valor", o);
    }

    public String toJson(Object o) {
        return JsonWriter.toJson(o);
    }
}
