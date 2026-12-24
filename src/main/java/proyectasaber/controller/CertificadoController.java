package proyectasaber.controller;

import proyectasaber.config.ConfiguracionBD;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import proyectasaber.security.AuthFilter;
import proyectasaber.service.CertificadoService;
import proyectasaber.service.CertificadoService.Resultado;
import proyectasaber.service.CertificadoService.ResultadoPdf;
import proyectasaber.util.ErrorUtil;

/**
 * Certificados. Equivalente REST de CertificadoServlet:
 * - GET ?verificar=CODIGO reenvia a la pagina publica de verificacion.
 * - GET ?accion=verificar&codigo=... valida el codigo (publico).
 * - GET ?accion=misCertificados&estudianteId=... lista los certificados.
 * - GET ?estudianteId=...&idCursoVersion=... descarga el PDF.
 * - POST accion=generar emite el certificado si el curso esta completado.
 */
@RestController
@RequestMapping("/api/certificados")
public class CertificadoController {

    private static final MediaType JSON_UTF8 = MediaType.valueOf("application/json;charset=UTF-8");
    private static final String ERROR_GENERICO = "No se pudo procesar la solicitud";

    private final CertificadoService certificadoService;

    public CertificadoController(CertificadoService certificadoService) {
        this.certificadoService = certificadoService;
    }

    @GetMapping
    public ResponseEntity<?> obtener(HttpServletRequest request, HttpServletResponse response) {
        String verificar = request.getParameter("verificar");
        String accion = request.getParameter("accion");
        String estudianteId = request.getParameter("estudianteId");
        String idCursoVersionParam = request.getParameter("idCursoVersion");
        String codigo = request.getParameter("codigo");

        try {
            if (verificar != null) {
                // Mantiene la URL /api/certificados?verificar=CODIGO y muestra la
                // pagina estatica que lee el parametro de la URL.
                request.setAttribute("codigoVerificacion", verificar);
                request.getRequestDispatcher("/verificar-certificado.html").forward(request, response);
                return null;
            }

            if ("verificar".equals(accion) && codigo != null) {
                return json(200, certificadoService.verificarJson(codigo));

            } else if ("misCertificados".equals(accion) && estudianteId != null) {
                int idEst = Integer.parseInt(estudianteId);
                if (!esPropioOAdmin(idEst, request)) {
                    return json(403, "{\"error\":\"No autorizado\"}");
                }
                return json(200, certificadoService.misCertificadosJson(idEst));

            } else if (idCursoVersionParam != null && estudianteId != null) {
                int idCursoVersion = Integer.parseInt(idCursoVersionParam);
                int idEst = Integer.parseInt(estudianteId);
                if (!esPropioOAdmin(idEst, request)) {
                    return json(403, "{\"error\":\"No autorizado\"}");
                }
                String baseUrl = ConfiguracionBD.resolverUrlBaseSegura(request);
                ResultadoPdf r = certificadoService.generarPdf(idEst, idCursoVersion, baseUrl);
                if (r.pdf() != null) {
                    return ResponseEntity.ok()
                            .contentType(MediaType.APPLICATION_PDF)
                            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=certificado.pdf")
                            .contentLength(r.pdf().length)
                            .body(r.pdf());
                }
                return json(r.status(), r.errorJson());

            } else {
                return json(200, "{\"error\":\"Parametros requeridos\"}");
            }
        } catch (Exception e) {
            ErrorUtil.registrar(e, ERROR_GENERICO);
            return json(ErrorUtil.estadoPara(e),
                    "{\"error\":\"" + ErrorUtil.escapar(ERROR_GENERICO) + "\"}");
        }
    }

    @PostMapping
    public ResponseEntity<?> crear(HttpServletRequest request) {
        try {
            String accion = request.getParameter("accion");
            if ("generar".equals(accion)) {
                int estudianteId = Integer.parseInt(request.getParameter("estudianteId"));
                int cursoVersionId = Integer.parseInt(request.getParameter("idCursoVersion"));

                // Solo el propio estudiante (o un administrador) puede generar su certificado.
                if (!esPropioOAdmin(estudianteId, request)) {
                    return json(403, "{\"error\":\"No autorizado para generar este certificado\"}");
                }
                Resultado r = certificadoService.generar(estudianteId, cursoVersionId);
                return json(r.status(), r.json());
            }
            return json(200, "{\"error\":\"Accion no valida\"}");
        } catch (Exception e) {
            ErrorUtil.registrar(e, ERROR_GENERICO);
            return json(ErrorUtil.estadoPara(e),
                    "{\"error\":\"" + ErrorUtil.escapar(ERROR_GENERICO) + "\"}");
        }
    }

    private boolean esPropioOAdmin(int estudianteId, HttpServletRequest request) {
        Integer sesionId = (Integer) request.getAttribute(AuthFilter.ATTR_USUARIO_ID);
        String rol = (String) request.getAttribute(AuthFilter.ATTR_USUARIO_ROL);
        return sesionId != null && (sesionId == estudianteId || "ADMINISTRADOR".equals(rol));
    }

    private ResponseEntity<String> json(int status, String body) {
        return ResponseEntity.status(status).contentType(JSON_UTF8).body(body);
    }
}
