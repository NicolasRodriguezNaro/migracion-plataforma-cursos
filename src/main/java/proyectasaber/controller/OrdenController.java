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
import proyectasaber.service.FinanzasService.CheckoutOrden;
import proyectasaber.service.FinanzasService.ErrorNegocio;
import proyectasaber.service.FinanzasService.ErrorPermiso;
import proyectasaber.service.FinanzasService.ResultadoPagoOrden;
import proyectasaber.util.LogUtil;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Ordenes de compra de cursos pagos con Wompi. El backend nunca recibe datos
 * de tarjeta: solo guarda IDs de transaccion, estado, monto, metodo y referencia.
 * Equivalente REST de OrdenServlet (/api/ordenes).
 */
@RestController
@RequestMapping("/api/ordenes")
public class OrdenController {

    private static final Logger LOG = Logger.getLogger(OrdenController.class.getName());
    private static final MediaType JSON_UTF8 = MediaType.valueOf("application/json;charset=UTF-8");

    private final FinanzasService finanzas;
    private final FinanzasJpaService finanzasJpaService;

    public OrdenController(FinanzasService finanzas, FinanzasJpaService finanzasJpaService) {
        this.finanzas = finanzas;
        this.finanzasJpaService = finanzasJpaService;
    }

    private boolean puedeComprar(HttpServletRequest req) {
        return Autorizacion.admin(req)
                || Autorizacion.tieneRol(req, "DOCENTE")
                || Autorizacion.tieneRol(req, "ESTUDIANTE")
                || Autorizacion.tieneRol(req, "AUTODIDACTA");
    }

    @GetMapping
    public ResponseEntity<String> obtener(HttpServletRequest request) {
        try {
            Integer uid = Autorizacion.usuarioId(request);
            if (uid == null) {
                return responder(401, mapa("error", "Sesion no valida"));
            }
            String accion = request.getParameter("accion");
            if ("misOrdenes".equals(accion)) {
                return responder(200, mapa("ordenes", finanzas.misOrdenes(uid, 50)));
            } else if ("detalle".equals(accion)) {
                int id = intParam(request, "id");
                FinanzasJpaService.Orden o = finanzasJpaService.buscarOrden(id);
                if (o == null) {
                    return responder(404, mapa("error", "Orden no encontrada"));
                }
                if (o.idComprador != uid && !Autorizacion.admin(request)
                        && !Autorizacion.tieneRol(request, "OPERADOR_FINANCIERO")
                        && !Autorizacion.tieneRol(request, "APROBADOR_FINANCIERO")) {
                    return responder(403, mapa("error", "No autorizado"));
                }
                return responder(200, mapa("orden", finanzas.ordenMap(o)));
            } else {
                return responder(400, mapa("error", "Accion no valida"));
            }
        } catch (ErrorNegocio e) {
            return responder(400, mapa("error", e.getMessage()));
        } catch (Exception e) {
            LogUtil.error(LOG, "OrdenController.doGet", e);
            return responder(500, mapa("error", "No se pudo procesar la solicitud"));
        }
    }

    @PostMapping
    public ResponseEntity<String> crear(HttpServletRequest request) {
        try {
            Integer uid = Autorizacion.usuarioId(request);
            if (uid == null) {
                return responder(401, mapa("error", "Sesion no valida"));
            }
            if (!puedeComprar(request)) {
                return responder(403, mapa("error", "No autorizado para comprar cursos"));
            }
            String accion = request.getParameter("accion");
            if ("crear".equals(accion)) {
                int cursoId = intParam(request, "cursoId");
                Integer versionId = null;
                String v = request.getParameter("idCursoVersion");
                if (v != null && !v.trim().isEmpty()) versionId = Integer.parseInt(v.trim());
                String ref = request.getParameter("ref");
                CheckoutOrden co = finanzas.crearOrden(uid, cursoId, versionId, ref,
                        request.getRemoteAddr());
                return responder(200, finanzas.checkoutOrdenMap(co));
            } else if ("confirmar".equals(accion)) {
                String referencia = request.getParameter("referencia");
                String transaccionId = request.getParameter("transaccionId");
                ResultadoPagoOrden r = finanzas.confirmarPagoOrden(uid, referencia, transaccionId);
                return responder(200, finanzas.resultadoPagoOrdenMap(r));
            } else {
                return responder(400, mapa("error", "Accion no valida"));
            }
        } catch (ErrorPermiso e) {
            return responder(403, mapa("error", e.getMessage()));
        } catch (ErrorNegocio e) {
            return responder(400, mapa("error", e.getMessage()));
        } catch (NumberFormatException e) {
            return responder(400, mapa("error", "Parametro numerico no valido"));
        } catch (Exception e) {
            LogUtil.error(LOG, "OrdenController.doPost", e);
            return responder(500, mapa("error", "No se pudo procesar la solicitud"));
        }
    }

    private static int intParam(HttpServletRequest req, String nombre) throws ErrorNegocio {
        String v = req.getParameter(nombre);
        if (v == null || !v.trim().matches("\\d+")) {
            throw new ErrorNegocio("Parametro requerido o no valido: " + nombre);
        }
        return Integer.parseInt(v.trim());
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
