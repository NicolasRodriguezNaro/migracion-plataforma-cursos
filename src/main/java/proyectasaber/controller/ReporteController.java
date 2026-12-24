package proyectasaber.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import proyectasaber.domain.CursoVersion;
import proyectasaber.domain.ReporteDesempeno;
import proyectasaber.security.Autorizacion;
import proyectasaber.service.ReporteService;
import proyectasaber.util.ErrorUtil;

import java.util.List;

/**
 * Reportes de desempeno. Equivalente REST de ReporteServlet (/api/reportes).
 */
@RestController
@RequestMapping(value = "/api/reportes", produces = "application/json;charset=UTF-8")
public class ReporteController {

    private static final MediaType JSON_UTF8 = MediaType.valueOf("application/json;charset=UTF-8");
    private static final String ERROR_GENERICO = "No se pudo procesar la solicitud";

    private final ReporteService reporteService;

    public ReporteController(ReporteService reporteService) {
        this.reporteService = reporteService;
    }

    @GetMapping
    public ResponseEntity<String> listar(HttpServletRequest request) {
        try {
            List<CursoVersion> aprobadas = reporteService.versionesAprobadas();
            StringBuilder sb = new StringBuilder("[");
            boolean primero = true;
            for (CursoVersion cv : aprobadas) {
                if (!Autorizacion.admin(request)
                        && !Autorizacion.duenoVersion(cv.getIdCursoVersion(), request)) {
                    continue;
                }
                for (ReporteDesempeno r : reporteService.reportesPorVersion(cv.getIdCursoVersion())) {
                    if (!primero) sb.append(",");
                    sb.append(reporteService.reporteJson(r));
                    primero = false;
                }
            }
            return ok(sb.append("]").toString());
        } catch (Exception e) {
            return error(e);
        }
    }

    @PostMapping
    public ResponseEntity<String> crear(HttpServletRequest request) {
        try {
            String accion = request.getParameter("accion");
            if ("generarReporte".equals(accion)) {
                int cursoVersionId = Integer.parseInt(request.getParameter("cursoVersionId"));
                CursoVersion version = reporteService.buscarVersion(cursoVersionId);
                if (version == null) {
                    return ok("{\"error\":\"Version de curso no encontrada\"}");
                }
                if (!Autorizacion.duenoVersion(cursoVersionId, request)) {
                    return estado(403, "{\"error\":\"No autorizado\"}");
                }
                return ok(reporteService.generarJson(cursoVersionId));
            }
            return ok("");
        } catch (Exception e) {
            return error(e);
        }
    }

    private ResponseEntity<String> ok(String json) {
        return ResponseEntity.ok().contentType(JSON_UTF8).body(json);
    }

    private ResponseEntity<String> estado(int status, String json) {
        return ResponseEntity.status(status).contentType(JSON_UTF8).body(json);
    }

    private ResponseEntity<String> error(Exception e) {
        ErrorUtil.registrar(e, ERROR_GENERICO);
        return ResponseEntity.status(ErrorUtil.estadoPara(e)).contentType(JSON_UTF8)
                .body("{\"error\":\"" + ErrorUtil.escapar(ERROR_GENERICO) + "\"}");
    }
}
