package proyectasaber.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import proyectasaber.domain.JsonWriter;
import proyectasaber.security.Autorizacion;
import proyectasaber.service.FinanzasJpaService;
import proyectasaber.service.FinanzasService;
import proyectasaber.service.FinanzasService.CheckoutSuscripcion;
import proyectasaber.service.FinanzasService.ErrorNegocio;
import proyectasaber.service.FinanzasService.ErrorPermiso;
import proyectasaber.service.FinanzasService.ResultadoSuscripcion;
import proyectasaber.util.LogUtil;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;

/**
 * API financiera (equivalente REST de FinanzasServlet, /api/finanzas):
 * planes de creador Free/Pro, suscripcion Pro con Wompi, codigo de venta
 * directa, saldos, movimientos, liquidaciones y metodos de cobro cifrados.
 */
@RestController
@RequestMapping("/api/finanzas")
public class FinanzasController {

    private static final Logger LOG = Logger.getLogger(FinanzasController.class.getName());
    private static final MediaType JSON_UTF8 = MediaType.valueOf("application/json;charset=UTF-8");

    private final FinanzasService finanzas;
    private final FinanzasJpaService finanzasJpaService;

    public FinanzasController(FinanzasService finanzas, FinanzasJpaService finanzasJpaService) {
        this.finanzas = finanzas;
        this.finanzasJpaService = finanzasJpaService;
    }

    private boolean esAdmin(HttpServletRequest r) { return Autorizacion.admin(r); }
    private boolean esDocente(HttpServletRequest r) { return Autorizacion.docente(r); }
    private boolean esOperador(HttpServletRequest r) {
        return Autorizacion.tieneRol(r, "OPERADOR_FINANCIERO");
    }
    private boolean esAprobador(HttpServletRequest r) {
        return Autorizacion.tieneRol(r, "APROBADOR_FINANCIERO");
    }
    private boolean esFinanzas(HttpServletRequest r) {
        return esAdmin(r) || esOperador(r) || esAprobador(r);
    }

    // ---------- GET ----------

    @GetMapping
    public ResponseEntity<String> obtener(HttpServletRequest request) {
        try {
            Integer uid = Autorizacion.usuarioId(request);
            if (uid == null) {
                return responder(401, mapa("error", "Sesion no valida"));
            }
            String accion = request.getParameter("accion");
            if (accion == null || "planes".equals(accion)) {
                return responder(200, finanzas.catalogoPlanes(false));
            }
            switch (accion) {
                case "panelDocente": {
                    if (!esDocente(request) && !esAdmin(request)) {
                        return responder(403, mapa("error", "Solo docentes pueden ver su panel financiero"));
                    }
                    int id = uid;
                    String idParam = request.getParameter("idUsuario");
                    if (esAdmin(request) && idParam != null && !idParam.trim().isEmpty()) {
                        id = Integer.parseInt(idParam.trim());
                    }
                    return responder(200, finanzas.panelDocente(id));
                }
                case "misOrdenes":
                    return responder(200, mapa("ordenes", finanzas.misOrdenes(uid, 50)));
                case "liquidaciones": {
                    Integer filtro = null;
                    String idParam = request.getParameter("idUsuario");
                    if (idParam != null && !idParam.trim().isEmpty()) {
                        filtro = Integer.parseInt(idParam.trim());
                    }
                    if (!esFinanzas(request)) {
                        if (!esDocente(request)) {
                            return responder(403, mapa("error", "No autorizado"));
                        }
                        filtro = uid;
                    }
                    return responder(200, finanzas.listarLiquidaciones(filtro));
                }
                case "detalleLiquidacion": {
                    int id = intParam(request, "id");
                    FinanzasJpaService.Liquidacion l = finanzasJpaService.buscarLiquidacion(id);
                    if (l == null) {
                        return responder(404, mapa("error", "Liquidacion no encontrada"));
                    }
                    if (!esFinanzas(request) && !(esDocente(request) && l.idUsuario == uid)) {
                        return responder(403, mapa("error", "No autorizado"));
                    }
                    return responder(200, finanzas.liquidacionDetalle(id));
                }
                case "panelFinanzas":
                case "panelAdministracion": {
                    if (!esFinanzas(request)) {
                        return responder(403, mapa("error", "No autorizado"));
                    }
                    return responder(200, finanzas.panelFinanzas());
                }
                case "configPagosTerceros": {
                    if (!esFinanzas(request)) {
                        return responder(403, mapa("error", "No autorizado"));
                    }
                    return responder(200, finanzas.configPagosTercerosVista());
                }
                case "reglasPlanes": {
                    if (!esFinanzas(request)) {
                        return responder(403, mapa("error", "No autorizado"));
                    }
                    return responder(200, mapa("reglas", finanzas.listarReglasPlanesActivos()));
                }
                case "planesAdmin": {
                    if (!esAdmin(request)) {
                        return responder(403, mapa("error", "No autorizado"));
                    }
                    return responder(200, mapa(
                            "planes", finanzas.catalogoPlanes(true).get("planes"),
                            "reglas", finanzas.listarReglasPlanesActivos(),
                            "pagosTerceros", finanzas.configPagosTercerosVista()));
                }
                case "metodos": {
                    if (!esDocente(request) && !esAdmin(request)) {
                        return responder(403, mapa("error", "No autorizado"));
                    }
                    return responder(200, mapa("metodos", finanzas.listarMetodosUsuario(uid)));
                }
                default:
                    return responder(400, mapa("error", "Accion no valida"));
            }
        } catch (ErrorNegocio e) {
            return responder(400, mapa("error", e.getMessage()));
        } catch (NumberFormatException e) {
            return responder(400, mapa("error", "Parametro numerico no valido"));
        } catch (Exception e) {
            LogUtil.error(LOG, "FinanzasController.doGet", e);
            return responder(500, mapa("error", "No se pudo procesar la solicitud"));
        }
    }

    // ---------- POST ----------

    @PostMapping
    public ResponseEntity<String> crear(HttpServletRequest request) {
        try {
            Integer uid = Autorizacion.usuarioId(request);
            if (uid == null) {
                return responder(401, mapa("error", "Sesion no valida"));
            }
            String accion = request.getParameter("accion");
            if (accion == null) {
                return responder(400, mapa("error", "Accion requerida"));
            }
            String ip = request.getRemoteAddr();
            switch (accion) {
                case "iniciarSuscripcion": {
                    if (!esDocente(request)) {
                        return responder(403, mapa("error", "Solo docentes pueden contratar plan Pro"));
                    }
                    String plan = request.getParameter("codigoPlan");
                    if (plan == null) plan = request.getParameter("plan");
                    String periodo = request.getParameter("periodo");
                    CheckoutSuscripcion c = finanzas.crearCheckoutSuscripcion(uid, plan, periodo, ip);
                    return responder(200, finanzas.checkoutSuscripcionMap(c));
                }
                case "confirmarSuscripcion": {
                    ResultadoSuscripcion r = finanzas.confirmarPagoSuscripcion(uid,
                            request.getParameter("referencia"), request.getParameter("transaccionId"));
                    return responder(200, finanzas.resultadoSuscripcionMap(r));
                }
                case "cancelarSuscripcion": {
                    int id = intParam(request, "id");
                    return responder(200, finanzas.cancelarSuscripcion(uid, id));
                }
                case "crearMetodo": {
                    exigirDocente(request);
                    return responder(200, finanzas.crearMetodo(uid,
                            request.getParameter("tipo"), request.getParameter("banco"),
                            request.getParameter("tipoCuenta"), request.getParameter("numero"),
                            request.getParameter("titular"), request.getParameter("tipoDocumento"),
                            request.getParameter("documento"), boolParam(request.getParameter("predeterminado")),
                            ip));
                }
                case "actualizarMetodo": {
                    exigirDocente(request);
                    int id = intParam(request, "id");
                    return responder(200, finanzas.actualizarMetodo(uid, id,
                            request.getParameter("tipo"), request.getParameter("banco"),
                            request.getParameter("tipoCuenta"), request.getParameter("numero"),
                            request.getParameter("titular"), request.getParameter("tipoDocumento"),
                            request.getParameter("documento"), boolParam(request.getParameter("predeterminado")),
                            ip));
                }
                case "eliminarMetodo": {
                    exigirDocente(request);
                    return responder(200, finanzas.eliminarMetodo(uid, intParam(request, "id"), ip));
                }
                case "predeterminarMetodo": {
                    exigirDocente(request);
                    return responder(200, finanzas.predeterminarMetodo(uid, intParam(request, "id")));
                }
                case "prepararLiquidacion": {
                    if (!esAdmin(request) && !esOperador(request)) {
                        return responder(403, mapa("error", "Solo el operador financiero prepara liquidaciones"));
                    }
                    int idCreador = intParam(request, "idUsuario");
                    return responder(200, mapa("liquidacion",
                            finanzas.liquidacionMap(finanzas.prepararLiquidacion(idCreador, uid, ip))));
                }
                case "aprobarLiquidacion": {
                    if (!esAdmin(request) && !esAprobador(request)) {
                        return responder(403, mapa("error", "Solo el aprobador financiero puede aprobar"));
                    }
                    int id = idLiquidacionParam(request);
                    return responder(200, finanzas.aprobarLiquidacion(id, uid, ip));
                }
                case "rechazarLiquidacion": {
                    if (!esAdmin(request) && !esAprobador(request)) {
                        return responder(403, mapa("error", "Solo el aprobador financiero puede rechazar"));
                    }
                    int id = idLiquidacionParam(request);
                    return responder(200, finanzas.rechazarLiquidacion(id, uid,
                            request.getParameter("motivo"), ip));
                }
                case "registrarPagoLiquidacion": {
                    if (!esAdmin(request) && !esOperador(request)) {
                        return responder(403, mapa("error", "Solo el operador financiero registra pagos"));
                    }
                    int id = idLiquidacionParam(request);
                    return responder(200, finanzas.registrarPagoLiquidacion(id, uid,
                            request.getParameter("referenciaPago"),
                            request.getParameter("comprobanteUrl"),
                            request.getParameter("observacion"), ip));
                }
                case "verificarMetodo": {
                    if (!esAdmin(request) && !esOperador(request)) {
                        return responder(403, mapa("error", "No autorizado para verificar metodos"));
                    }
                    int id = intParam(request, "id");
                    boolean verificado = boolParam(request.getParameter("verificado"));
                    return responder(200, finanzas.verificarMetodo(id, verificado,
                            request.getParameter("motivo"), uid, ip));
                }
                case "actualizarPlan": {
                    if (!esAdmin(request)) {
                        return responder(403, mapa("error", "Solo el administrador puede modificar planes"));
                    }
                    int idPlan = intParam(request, "idPlan");
                    BigDecimal mensual = decimalParam(request, "precioMensual");
                    BigDecimal anual = decimalParam(request, "precioAnual");
                    return responder(200, finanzas.actualizarPlan(idPlan, mensual, anual, uid, ip));
                }
                case "actualizarReglaComision": {
                    if (!esAdmin(request)) {
                        return responder(403, mapa("error", "Solo el administrador puede modificar comisiones"));
                    }
                    int idRegla = intParam(request, "idRegla");
                    BigDecimal pct = decimalParam(request, "porcentaje");
                    return responder(200, finanzas.actualizarReglaComision(idRegla, pct, uid, ip));
                }
                case "guardarConfigPagosTerceros": {
                    if (!esAdmin(request)) {
                        return responder(403, mapa("error", "Solo el administrador puede configurar pagos a terceros"));
                    }
                    return responder(200, finanzas.guardarConfigPagosTerceros(
                            request.getParameter("ambiente"),
                            request.getParameter("userPrincipalId"),
                            request.getParameter("apiKey"), uid, ip));
                }
                case "ejecutarMantenimiento": {
                    if (!esAdmin(request)) {
                        return responder(403, mapa("error", "Solo el administrador puede ejecutar el mantenimiento"));
                    }
                    return responder(200, finanzas.ejecutarMantenimiento());
                }
                default:
                    return responder(400, mapa("error", "Accion no valida"));
            }
        } catch (ErrorPermiso e) {
            return responder(403, mapa("error", e.getMessage()));
        } catch (ErrorNegocio e) {
            return responder(400, mapa("error", e.getMessage()));
        } catch (NumberFormatException e) {
            return responder(400, mapa("error", "Parametro numerico no valido"));
        } catch (Exception e) {
            LogUtil.error(LOG, "FinanzasController.doPost", e);
            return responder(500, mapa("error", "No se pudo procesar la solicitud"));
        }
    }

    // ---------- Apoyo ----------

    private void exigirDocente(HttpServletRequest req) throws ErrorPermiso {
        if (!esDocente(req)) throw new ErrorPermiso("Solo los docentes pueden gestionar metodos de cobro");
    }

    private static int intParam(HttpServletRequest req, String nombre) throws ErrorNegocio {
        String v = req.getParameter(nombre);
        if (v == null || !v.trim().matches("\\d+")) {
            throw new ErrorNegocio("Parametro requerido o no valido: " + nombre);
        }
        return Integer.parseInt(v.trim());
    }

    private static int idLiquidacionParam(HttpServletRequest req) throws ErrorNegocio {
        String v = req.getParameter("idLiquidacion");
        if (v == null || v.trim().isEmpty()) v = req.getParameter("id");
        if (v == null || !v.trim().matches("\\d+")) {
            throw new ErrorNegocio("Liquidacion requerida");
        }
        return Integer.parseInt(v.trim());
    }

    private static BigDecimal decimalParam(HttpServletRequest req, String nombre) throws ErrorNegocio {
        String v = req.getParameter(nombre);
        if (v == null || v.trim().isEmpty()) throw new ErrorNegocio("Parametro requerido: " + nombre);
        try {
            return new BigDecimal(v.trim());
        } catch (NumberFormatException e) {
            throw new ErrorNegocio("Valor numerico no valido: " + nombre);
        }
    }

    private static boolean boolParam(String v) {
        if (v == null) return false;
        String s = v.trim().toLowerCase(Locale.ROOT);
        return "1".equals(s) || "true".equals(s) || "si".equals(s) || "on".equals(s);
    }

    private static Map<String, Object> mapa(Object... pares) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i + 1 < pares.length; i += 2) m.put(String.valueOf(pares[i]), pares[i + 1]);
        return m;
    }

    private static ResponseEntity<String> responder(int status, Object body) {
        return ResponseEntity.status(status).contentType(JSON_UTF8).body(JsonWriter.toJson(body));
    }
}
