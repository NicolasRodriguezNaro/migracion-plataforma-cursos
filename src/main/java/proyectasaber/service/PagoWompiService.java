package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.config.Conexion;
import proyectasaber.domain.Factura;
import proyectasaber.domain.FacturaPdfGenerator;
import proyectasaber.domain.Pago;
import proyectasaber.domain.PlanSuscripcion;
import proyectasaber.domain.Suscripcion;
import proyectasaber.domain.Usuario;
import proyectasaber.domain.enums.EstadoPago;
import proyectasaber.domain.enums.EstadoSuscripcion;
import proyectasaber.domain.enums.Rol;
import proyectasaber.util.LogUtil;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.List;
import java.util.logging.Logger;

/**
 * Pagos de suscripciones con Wompi (portado de PagoWompiServlet):
 * firma de integridad, verificacion de transacciones, factura (JSON y PDF) y
 * confirmacion de pago creando suscripcion + pago + factura en una transaccion.
 */
@Service
public class PagoWompiService {

    private static final Logger LOG = Logger.getLogger(PagoWompiService.class.getName());

    private final ServicioPagosWompi servicioWompi = new ServicioPagosWompi();
    private final SuscripcionJpaService suscripcionJpaService;
    private final PagoJpaService pagoJpaService;
    private final PlanSuscripcionService planSuscripcionService;
    private final ConfiguracionPagosWompiService configuracionPagosWompiService;
    private final UsuarioJpaService usuarioJpaService;
    private final FacturaJpaService facturaJpaService;

    public PagoWompiService(PlanSuscripcionService planSuscripcionService,
                            ConfiguracionPagosWompiService configuracionPagosWompiService,
                            UsuarioJpaService usuarioJpaService,
                            SuscripcionJpaService suscripcionJpaService,
                            PagoJpaService pagoJpaService,
                            FacturaJpaService facturaJpaService) {
        this.planSuscripcionService = planSuscripcionService;
        this.configuracionPagosWompiService = configuracionPagosWompiService;
        this.usuarioJpaService = usuarioJpaService;
        this.suscripcionJpaService = suscripcionJpaService;
        this.pagoJpaService = pagoJpaService;
        this.facturaJpaService = facturaJpaService;
    }

    /** Resultado JSON: estado HTTP + cuerpo. */
    public record Resultado(int status, String json) {
    }

    /** Resultado de generar la factura en PDF. */
    public record ResultadoPdf(int status, String errorJson, String nombreArchivo, byte[] pdf) {
    }

    public void recargarConfiguracion() {
        servicioWompi.recargarConfiguracion(configuracionPagosWompiService);
    }

    public boolean estaConfigurado() {
        return servicioWompi.estaConfigurado();
    }

    // ---------- GET ----------

    public Resultado firma(String ref, String amountParam, String descripcion) {
        if (!estaConfigurado()) {
            return new Resultado(200, "{\"error\":\"Wompi no esta configurado\"}");
        }
        int amountInCents = Integer.parseInt(amountParam);
        if (ref == null || ref.isEmpty()) {
            return new Resultado(200, "{\"error\":\"referencia requerida\"}");
        }
        if (amountInCents <= 0 || !ServicioPagosWompi.esReferenciaValida(ref)) {
            return new Resultado(400, "{\"error\":\"Referencia o monto de pago no valido\"}");
        }
        return new Resultado(200, servicioWompi.crearPreferenciaServicioPagosWompi(ref, amountInCents, descripcion));
    }

    public Resultado verificar(String transaccionId, Integer uid) {
        if (!estaConfigurado()) {
            return new Resultado(200, "{\"error\":\"Wompi no esta configurado\"}");
        }
        if (uid == null) {
            return new Resultado(401, "{\"error\":\"Sesion no valida\"}");
        }
        if (transaccionId == null || transaccionId.trim().isEmpty()) {
            return new Resultado(200, "{\"error\":\"Transaccion requerida\"}");
        }
        transaccionId = transaccionId.trim();
        if (!ServicioPagosWompi.esTransaccionIdValido(transaccionId)) {
            return new Resultado(400, "{\"error\":\"Identificador de transaccion no valido\"}");
        }
        ServicioPagosWompi.TransaccionWompi tx = servicioWompi.consultarTransaccion(transaccionId);
        if (tx == null) {
            return new Resultado(200, "{\"error\":\"No se pudo consultar la transaccion\"}");
        }
        if (!transaccionDelUsuario(tx, uid)) {
            return new Resultado(403, "{\"error\":\"No autorizado\"}");
        }
        return new Resultado(200, "{\"id\":\"" + escapeJson(tx.id)
                + "\",\"status\":\"" + escapeJson(tx.status)
                + "\",\"amountInCents\":" + tx.amountInCents
                + ",\"reference\":\"" + escapeJson(tx.reference)
                + "\",\"aprobado\":" + ("APPROVED".equalsIgnoreCase(tx.status)) + "}");
    }

    public Resultado facturaJson(int idPago, Integer sesionId, boolean admin) {
        Factura f = facturaJpaService.buscarPorPago(idPago);
        if (f == null) {
            return new Resultado(200, "{\"error\":\"Factura no encontrada\"}");
        }
        Pago p = pagoJpaService.buscarPorId(f.idPago);
        Suscripcion s = p != null ? suscripcionJpaService.buscarPorId(p.idSuscripcion) : null;
        if (!esFacturaPropia(s, sesionId, admin)) {
            return new Resultado(403, "{\"error\":\"No autorizado\"}");
        }
        PlanSuscripcion plan = s != null ? planSuscripcionService.buscarPorId(s.idPlanSuscripcion) : null;
        Usuario u = s != null ? usuarioJpaService.buscarPorId(s.idUsuarioConSuscripcion) : null;
        String json = "{\"idFactura\":" + f.getIdFactura()
            + ",\"numeroFactura\":\"" + escapeJson(f.numeroFactura) + "\""
            + ",\"referenciaWompi\":\"" + escapeJson(f.referenciaWompiFactura) + "\""
            + ",\"fecha\":\"" + (f.fechaEmisionFactura != null ? f.fechaEmisionFactura.toString() : "") + "\""
            + ",\"montoTotal\":" + f.montoTotalFactura
            + ",\"estado\":\"" + escapeJson(f.estadoFactura) + "\""
            + ",\"montoSuscripcion\":" + (p != null && p.montoPago != null ? p.montoPago : 0)
            + ",\"metodoPago\":\"" + escapeJson(p != null ? p.metodoPago : "WOMPI") + "\""
            + ",\"plan\":\"" + escapeJson(plan != null ? plan.nombrePlanSuscripcion : "") + "\""
            + ",\"cliente\":\"" + escapeJson(u != null ? u.nombreUsuario : "") + "\""
            + ",\"email\":\"" + escapeJson(u != null ? u.emailUsuario : "") + "\"}";
        return new Resultado(200, json);
    }

    public ResultadoPdf facturaPdf(int idPago, Integer sesionId, boolean admin) {
        Factura f = facturaJpaService.buscarPorPago(idPago);
        if (f == null) {
            return new ResultadoPdf(200, "{\"error\":\"Factura no encontrada\"}", null, null);
        }
        Pago p = pagoJpaService.buscarPorId(f.idPago);
        Suscripcion s = p != null ? suscripcionJpaService.buscarPorId(p.idSuscripcion) : null;
        if (!esFacturaPropia(s, sesionId, admin)) {
            return new ResultadoPdf(403, "{\"error\":\"No autorizado\"}", null, null);
        }
        PlanSuscripcion plan = s != null ? planSuscripcionService.buscarPorId(s.idPlanSuscripcion) : null;
        Usuario u = s != null ? usuarioJpaService.buscarPorId(s.idUsuarioConSuscripcion) : null;

        byte[] pdf = FacturaPdfGenerator.generarFactura(
                f.numeroFactura,
                f.fechaEmisionFactura,
                u != null ? u.nombreUsuario : "",
                u != null ? u.emailUsuario : "",
                plan != null ? plan.nombrePlanSuscripcion : "",
                f.montoTotalFactura,
                p != null ? p.metodoPago : "WOMPI",
                f.referenciaWompiFactura,
                f.estadoFactura);
        return new ResultadoPdf(200, null, f.numeroFactura + ".pdf", pdf);
    }

    // ---------- POST: confirmar pago ----------

    public Resultado confirmarPago(Integer usuarioId, int planId, String transaccionId, String baseUrl) {
        if (!estaConfigurado()) {
            return new Resultado(200, "{\"error\":\"Wompi no esta configurado\"}");
        }
        // El usuario SIEMPRE es el de la sesion; nunca el enviado por el cliente.
        if (usuarioId == null) {
            return new Resultado(401, "{\"error\":\"Sesion no valida\"}");
        }
        if (transaccionId == null || transaccionId.isEmpty()) {
            return new Resultado(200, "{\"error\":\"Transaccion requerida\"}");
        }
        transaccionId = transaccionId.trim();
        if (!ServicioPagosWompi.esTransaccionIdValido(transaccionId)) {
            return new Resultado(400, "{\"error\":\"Identificador de transaccion no valido\"}");
        }

        Usuario u = usuarioJpaService.buscarPorId(usuarioId);
        if (u == null) {
            return new Resultado(200, "{\"error\":\"Usuario no encontrado\"}");
        }
        if (u.rolUsuario == Rol.ADMINISTRADOR) {
            return new Resultado(200, "{\"error\":\"El administrador no puede tener suscripciones\"}");
        }

        PlanSuscripcion plan = planSuscripcionService.buscarPorId(planId);
        if (plan == null || !plan.activoPlanSuscripcion) {
            return new Resultado(200, "{\"error\":\"Plan no encontrado o inactivo\"}");
        }
        if (plan.rolAplicablePlanSuscripcion == Rol.DOCENTE) {
            return new Resultado(200, "{\"error\":\"Los planes legacy de docentes no estan disponibles; usa Finanzas y Plan\"}");
        }
        if (plan.rolAplicablePlanSuscripcion == null || u.rolUsuario != plan.rolAplicablePlanSuscripcion) {
            return new Resultado(200, "{\"error\":\"El plan no aplica a tu rol\"}");
        }

        // Guarda anti-duplicado: si ya tiene una suscripcion activa de este plan, no crear otra.
        Suscripcion activa = suscripcionJpaService.buscarActivaPorUsuarioYPlan(usuarioId, planId);
        if (activa != null) {
            List<Pago> pagosPrevios = pagoJpaService.buscarPorSuscripcion(activa.getIdSuscripcion());
            Pago ultimo = null;
            for (Pago pg : pagosPrevios) {
                if (ultimo == null || pg.getIdPago() > ultimo.getIdPago()) ultimo = pg;
            }
            if (ultimo == null) {
                ultimo = new Pago();
                ultimo.montoPago = plan.precioMensualPlanSuscripcion;
                ultimo.metodoPago = "WOMPI";
                ultimo.idSuscripcion = activa.getIdSuscripcion();
            }
            Factura fActiva = ultimo.getIdPago() > 0 ? facturaJpaService.buscarPorPago(ultimo.getIdPago()) : null;
            return new Resultado(200, respuestaPago("Ya tienes este plan activo", ultimo, fActiva, plan));
        }

        // Idempotencia: si ya se registro un pago con esa transaccion, devolverlo.
        Pago existente = pagoJpaService.buscarPorReferenciaWompi(transaccionId);
        if (existente != null) {
            Suscripcion sExistente = suscripcionJpaService.buscarPorId(existente.idSuscripcion);
            if (sExistente == null
                    || sExistente.idUsuarioConSuscripcion != usuarioId
                    || sExistente.idPlanSuscripcion != planId) {
                return new Resultado(403, "{\"error\":\"No autorizado\"}");
            }
            Factura f = facturaJpaService.buscarPorPago(existente.getIdPago());
            return new Resultado(200, respuestaPago("Pago ya registrado", existente, f, plan));
        }

        // Verificacion autoritativa en Wompi
        ServicioPagosWompi.TransaccionWompi tx = servicioWompi.consultarTransaccion(transaccionId);
        if (tx == null) {
            return new Resultado(200, "{\"error\":\"No se pudo verificar la transaccion con Wompi\"}");
        }
        if (!"APPROVED".equalsIgnoreCase(tx.status)) {
            return new Resultado(200, "{\"error\":\"La transaccion no fue aprobada (estado: " + escapeJson(tx.status) + ")\"}");
        }

        // La transaccion debe corresponder EXACTAMENTE a este usuario y plan
        // (referencia generada por el cliente: SUB-<usuario>-<plan>-<timestamp>).
        String referenciaEsperada = "SUB-" + usuarioId + "-" + planId + "-";
        if (tx.reference == null || !tx.reference.startsWith(referenciaEsperada)) {
            return new Resultado(200, "{\"error\":\"La transaccion no corresponde a este usuario y plan\"}");
        }

        long esperado = plan.precioMensualPlanSuscripcion
                .multiply(BigDecimal.valueOf(100))
                .setScale(0, RoundingMode.HALF_UP).longValueExact();
        if (tx.amountInCents <= 0 || tx.amountInCents != esperado) {
            return new Resultado(200, "{\"error\":\"El monto de la transaccion no coincide con el plan\"}");
        }

        // Crear suscripcion + pago + factura en UNA sola transaccion (todo o nada).
        Suscripcion s = new Suscripcion();
        s.fechaInicioSuscripcion = new java.util.Date();
        s.fechaFinSuscripcion = new java.util.Date(System.currentTimeMillis() + 30L * 24 * 60 * 60 * 1000);
        s.estadoSuscripcion = EstadoSuscripcion.ACTIVA;
        s.idUsuarioConSuscripcion = usuarioId;
        s.idPlanSuscripcion = planId;

        Pago p = new Pago();
        p.montoPago = plan.precioMensualPlanSuscripcion;
        p.metodoPago = (tx.paymentMethodType != null && !tx.paymentMethodType.isEmpty()) ? tx.paymentMethodType : "WOMPI";
        p.fechaPago = new java.util.Date();
        p.estadoPago = EstadoPago.APROBADO;
        p.referenciaWompiPago = transaccionId;

        Factura f = new Factura();
        f.referenciaWompiFactura = transaccionId;
        f.fechaEmisionFactura = new java.util.Date();
        f.montoTotalFactura = plan.precioMensualPlanSuscripcion;
        f.estadoFactura = "EMITIDA";

        try (Connection conn = Conexion.getConnection()) {
            conn.setAutoCommit(false);
            try {
                suscripcionJpaService.vencerExpiradas(conn, usuarioId, planId);
                if (!suscripcionJpaService.crearSuscripcion(conn, s)) throw new SQLException("No se pudo crear la suscripcion");
                p.idSuscripcion = s.getIdSuscripcion();
                if (!pagoJpaService.crearPago(conn, p)) throw new SQLException("No se pudo registrar el pago");
                f.numeroFactura = "FAC-" + p.getIdPago() + "-" + System.currentTimeMillis();
                f.urlFacturaExternaFactura = baseUrl
                        + "/api/pagos?accion=facturaPdf&idPago=" + p.getIdPago();
                f.idPago = p.getIdPago();
                if (!facturaJpaService.crearFactura(conn, f)) throw new SQLException("No se pudo emitir la factura");
                conn.commit();
            } catch (SQLIntegrityConstraintViolationException ex) {
                conn.rollback();
                if (ex.getErrorCode() != 1062) {
                    LogUtil.error(LOG, "PagoWompiService.confirmarPago", ex);
                    return new Resultado(500, "{\"error\":\"No se pudo registrar la suscripcion y el pago\"}");
                }
                // Otra peticion gano la carrera: devolver la suscripcion activa.
                Suscripcion activaDup = suscripcionJpaService.buscarActivaPorUsuarioYPlan(usuarioId, planId);
                if (activaDup != null) {
                    List<Pago> pagosDup = pagoJpaService.buscarPorSuscripcion(activaDup.getIdSuscripcion());
                    Pago ultimoDup = null;
                    for (Pago pg : pagosDup) {
                        if (ultimoDup == null || pg.getIdPago() > ultimoDup.getIdPago()) ultimoDup = pg;
                    }
                    if (ultimoDup == null) {
                        ultimoDup = new Pago();
                        ultimoDup.montoPago = plan.precioMensualPlanSuscripcion;
                        ultimoDup.metodoPago = "WOMPI";
                        ultimoDup.idSuscripcion = activaDup.getIdSuscripcion();
                    }
                    Factura fDup = ultimoDup.getIdPago() > 0 ? facturaJpaService.buscarPorPago(ultimoDup.getIdPago()) : null;
                    return new Resultado(409, respuestaPago("Ya tienes este plan activo", ultimoDup, fDup, plan));
                }
                return new Resultado(409, "{\"error\":\"Ya existe una suscripcion activa para este plan\"}");
            } catch (SQLException ex) {
                conn.rollback();
                LogUtil.error(LOG, "PagoWompiService.confirmarPago", ex);
                return new Resultado(500, "{\"error\":\"No se pudo registrar la suscripcion y el pago\"}");
            }
        } catch (SQLException ex) {
            LogUtil.error(LOG, "PagoWompiService.confirmarPago", ex);
            return new Resultado(500, "{\"error\":\"No se pudo registrar la suscripcion y el pago\"}");
        }

        return new Resultado(200, respuestaPago("Pago confirmado exitosamente", p, f, plan));
    }

    // ---------- Auxiliares ----------

    private boolean transaccionDelUsuario(ServicioPagosWompi.TransaccionWompi tx, int usuarioId) {
        if (tx == null || tx.reference == null) return false;
        String[] partes = tx.reference.split("-");
        if (partes.length < 4 || !"SUB".equals(partes[0])) return false;
        try {
            int usuarioRef = Integer.parseInt(partes[1]);
            int planId = Integer.parseInt(partes[2]);
            if (usuarioRef != usuarioId) return false;
            PlanSuscripcion plan = planSuscripcionService.buscarPorId(planId);
            if (plan == null || !plan.activoPlanSuscripcion) return false;
            long esperado = plan.precioMensualPlanSuscripcion
                    .multiply(BigDecimal.valueOf(100))
                    .setScale(0, RoundingMode.HALF_UP).longValueExact();
            return tx.amountInCents == esperado;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean esFacturaPropia(Suscripcion s, Integer sesionId, boolean admin) {
        return s != null && sesionId != null
                && (s.idUsuarioConSuscripcion == sesionId || admin);
    }

    private String respuestaPago(String mensaje, Pago p, Factura f, PlanSuscripcion plan) {
        return "{\"mensaje\":\"" + escapeJson(mensaje) + "\""
            + ",\"suscripcionId\":" + p.idSuscripcion
            + ",\"pagoId\":" + p.getIdPago()
            + ",\"facturaId\":" + (f != null ? f.getIdFactura() : 0)
            + ",\"numeroFactura\":\"" + escapeJson(f != null ? f.numeroFactura : "") + "\""
            + ",\"monto\":" + p.montoPago
            + ",\"metodoPago\":\"" + escapeJson(p.metodoPago) + "\""
            + ",\"plan\":\"" + escapeJson(plan != null ? plan.nombrePlanSuscripcion : "") + "\""
            + ",\"transaccionWompi\":\"" + escapeJson(p.referenciaWompiPago) + "\""
            + ",\"estado\":\"ACTIVA\"}";
    }

    private String escapeJson(String s) {
        return proyectasaber.domain.JsonUtil.escape(s);
    }
}
