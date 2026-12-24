package proyectasaber.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import proyectasaber.config.ConfiguracionBD;
import proyectasaber.security.AuthFilter;
import proyectasaber.security.Autorizacion;
import proyectasaber.service.PagoWompiService;
import proyectasaber.service.PagoWompiService.Resultado;
import proyectasaber.service.PagoWompiService.ResultadoPdf;
import proyectasaber.util.LogUtil;

import java.util.logging.Logger;

/**
 * Pagos de suscripciones con Wompi. Equivalente REST de PagoWompiServlet
 * (/api/pagos): firma de integridad, verificacion de transacciones, factura
 * JSON/PDF y confirmacion del pago.
 */
@RestController
@RequestMapping("/api/pagos")
public class PagoWompiController {

    private static final Logger LOG = Logger.getLogger(PagoWompiController.class.getName());
    private static final MediaType JSON_UTF8 = MediaType.valueOf("application/json;charset=UTF-8");

    private final PagoWompiService pagoWompiService;

    public PagoWompiController(PagoWompiService pagoWompiService) {
        this.pagoWompiService = pagoWompiService;
    }

    // ---------- GET ----------

    @GetMapping
    public ResponseEntity<?> obtener(HttpServletRequest request) {
        String accion = request.getParameter("accion");
        pagoWompiService.recargarConfiguracion();
        try {
            if ("firma".equals(accion)) {
                Resultado r = pagoWompiService.firma(
                        request.getParameter("ref"),
                        request.getParameter("amount"),
                        request.getParameter("descripcion"));
                return json(r.status(), r.json());

            } else if ("verificar".equals(accion)) {
                Integer uid = (Integer) request.getAttribute(AuthFilter.ATTR_USUARIO_ID);
                Resultado r = pagoWompiService.verificar(request.getParameter("transaccionId"), uid);
                return json(r.status(), r.json());

            } else if ("factura".equals(accion)) {
                int idPago = Integer.parseInt(request.getParameter("idPago"));
                Integer sesionId = (Integer) request.getAttribute(AuthFilter.ATTR_USUARIO_ID);
                Resultado r = pagoWompiService.facturaJson(idPago, sesionId, Autorizacion.admin(request));
                return json(r.status(), r.json());

            } else if ("facturaPdf".equals(accion)) {
                int idPago = Integer.parseInt(request.getParameter("idPago"));
                Integer sesionId = (Integer) request.getAttribute(AuthFilter.ATTR_USUARIO_ID);
                ResultadoPdf r = pagoWompiService.facturaPdf(idPago, sesionId, Autorizacion.admin(request));
                if (r.pdf() != null) {
                    return ResponseEntity.ok()
                            .contentType(MediaType.APPLICATION_PDF)
                            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + r.nombreArchivo())
                            .contentLength(r.pdf().length)
                            .body(r.pdf());
                }
                return json(r.status(), r.errorJson());

            } else {
                return json(200, "{\"error\":\"Accion no valida\"}");
            }
        } catch (Exception e) {
            LogUtil.error(LOG, "PagoWompiController.doGet", e);
            return json(500, "{\"error\":\"No se pudo procesar la operacion\"}");
        }
    }

    // ---------- POST ----------

    @PostMapping
    public ResponseEntity<?> crear(HttpServletRequest request) {
        pagoWompiService.recargarConfiguracion();
        try {
            String accion = request.getParameter("accion");
            if ("confirmarPago".equals(accion)) {
                if (!pagoWompiService.estaConfigurado()) {
                    return json(200, "{\"error\":\"Wompi no esta configurado\"}");
                }
                // El usuario SIEMPRE es el de la sesion; nunca el enviado por el cliente.
                Integer usuarioId = (Integer) request.getAttribute(AuthFilter.ATTR_USUARIO_ID);
                int planId = Integer.parseInt(request.getParameter("planId"));
                String transaccionId = request.getParameter("transaccionId");
                String baseUrl = ConfiguracionBD.resolverUrlBaseSegura(request);
                Resultado r = pagoWompiService.confirmarPago(usuarioId, planId, transaccionId, baseUrl);
                return json(r.status(), r.json());
            } else {
                return json(200, "{\"error\":\"Accion no valida\"}");
            }
        } catch (Exception e) {
            LogUtil.error(LOG, "PagoWompiController.doPost", e);
            return json(500, "{\"error\":\"No se pudo procesar la operacion\"}");
        }
    }

    private ResponseEntity<String> json(int status, String body) {
        return ResponseEntity.status(status).contentType(JSON_UTF8).body(body);
    }
}
