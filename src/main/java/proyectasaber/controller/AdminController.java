package proyectasaber.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import proyectasaber.config.ConfiguracionBD;
import proyectasaber.security.AuthFilter;
import proyectasaber.security.Autorizacion;
import proyectasaber.service.AdminService;
import proyectasaber.service.AdminService.DatosPerfil;
import proyectasaber.service.AdminService.Resultado;
import proyectasaber.util.ErrorUtil;

/**
 * Panel de administracion. Equivalente REST de AdminServlet (/api/admin):
 * resumen global, revision de cursos, reportes, planes, suscripciones,
 * configuracion del sistema y de pagos, docentes y cuotas.
 */
@RestController
@RequestMapping(value = "/api/admin", produces = "application/json;charset=UTF-8")
public class AdminController {

    private static final MediaType JSON_UTF8 = MediaType.valueOf("application/json;charset=UTF-8");
    private static final String ERROR_GENERICO = "No se pudo procesar la solicitud";

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    // ---------- GET ----------

    @GetMapping
    public ResponseEntity<String> obtener(HttpServletRequest request) {
        String accion = request.getParameter("accion");
        try {
            if ("resumenGlobal".equals(accion)) {
                return ok(adminService.resumenGlobalJson());

            } else if ("cursosPendientes".equals(accion)) {
                if (!Autorizacion.admin(request) && !Autorizacion.tieneRol(request, "EDITOR")) {
                    return estado(403, "{\"error\":\"No autorizado\"}");
                }
                return ok(adminService.cursosPendientesJson());

            } else if ("reportes".equals(accion)) {
                return ok(adminService.reportesJson());

            } else if ("resumenReporte".equals(accion)) {
                int id = Integer.parseInt(request.getParameter("id"));
                return ok(adminService.resumenReporteJson(id));

            } else if ("suscripciones".equals(accion)) {
                String usuarioId = request.getParameter("usuarioId");
                Integer id = usuarioId != null ? Integer.parseInt(usuarioId) : null;
                return ok(adminService.suscripcionesJson(id));

            } else if ("planes".equals(accion)) {
                return ok(adminService.planesJson());

            } else if ("planesPorRol".equals(accion)) {
                return ok(adminService.planesPorRolJson(request.getParameter("rol")));

            } else if ("configuracionSistema".equals(accion)) {
                return ok(adminService.configuracionSistemaJson());

            } else if ("configuracionPagos".equals(accion)) {
                return ok(adminService.configuracionPagosJson());

            } else if ("perfilAdministrador".equals(accion)) {
                int id = Integer.parseInt(request.getParameter("id"));
                return ok(adminService.perfilAdministradorJson(id));

            } else if ("todos".equals(accion)) {
                return ok(adminService.todosJson());

            } else if ("secretosPendientes".equals(accion)) {
                return ok(adminService.secretosPendientesJson());

            } else {
                return ok("");
            }
        } catch (Exception e) {
            return error(e);
        }
    }

    // ---------- POST ----------

    @PostMapping
    public ResponseEntity<String> crear(HttpServletRequest request) {
        try {
            String accion = request.getParameter("accion");

            if ("aprobarCurso".equals(accion) || "rechazarCurso".equals(accion)) {
                if (!Autorizacion.admin(request) && !Autorizacion.tieneRol(request, "EDITOR")) {
                    return estado(403, "{\"error\":\"No autorizado\"}");
                }
            }

            if ("aprobarCurso".equals(accion)) {
                Resultado r = adminService.aprobarCurso(Integer.parseInt(request.getParameter("cursoVersionId")));
                return estado(r.status(), r.json());

            } else if ("rechazarCurso".equals(accion)) {
                Resultado r = adminService.rechazarCurso(Integer.parseInt(request.getParameter("cursoVersionId")));
                return estado(r.status(), r.json());

            } else if ("generarReporte".equals(accion)) {
                int cursoVersionId = Integer.parseInt(request.getParameter("cursoVersionId"));
                Resultado r = adminService.generarReporte(cursoVersionId, request.getParameter("periodo"));
                return estado(r.status(), r.json());

            } else if ("eliminarReporte".equals(accion)) {
                Resultado r = adminService.eliminarReporte(Integer.parseInt(request.getParameter("id")));
                return estado(r.status(), r.json());

            } else if ("cancelarSuscripcion".equals(accion)) {
                Resultado r = adminService.cancelarSuscripcion(Integer.parseInt(request.getParameter("id")));
                return estado(r.status(), r.json());

            } else if ("crearPlan".equals(accion)) {
                Resultado r = adminService.crearPlan(
                        request.getParameter("nombre"), request.getParameter("precio"),
                        request.getParameter("rolAplicable"), request.getParameter("tipoPlan"),
                        request.getParameter("beneficios"));
                return estado(r.status(), r.json());

            } else if ("actualizarPlan".equals(accion)) {
                Resultado r = adminService.actualizarPlan(
                        Integer.parseInt(request.getParameter("id")),
                        request.getParameter("nombre"), request.getParameter("precio"),
                        request.getParameter("beneficios"));
                return estado(r.status(), r.json());

            } else if ("activarPlan".equals(accion)) {
                Resultado r = adminService.activarPlan(Integer.parseInt(request.getParameter("id")));
                return estado(r.status(), r.json());

            } else if ("desactivarPlan".equals(accion)) {
                Resultado r = adminService.desactivarPlan(Integer.parseInt(request.getParameter("id")));
                return estado(r.status(), r.json());

            } else if ("eliminarPlan".equals(accion)) {
                Resultado r = adminService.eliminarPlan(Integer.parseInt(request.getParameter("id")));
                return estado(r.status(), r.json());

            } else if ("actualizarConfiguracionSistema".equals(accion)) {
                Resultado r = adminService.actualizarConfiguracionSistema(
                        request.getParameter("proveedorIA"), request.getParameter("modeloIA"),
                        request.getParameter("apiKeyIA"), request.getParameter("umbralPorDefecto"),
                        request.getParameter("duracionMaximaOral"));
                return estado(r.status(), r.json());

            } else if ("actualizarConfiguracionPagos".equals(accion)) {
                Resultado r = adminService.actualizarConfiguracionPagos(
                        request.getParameter("publicKey"), request.getParameter("privateKey"),
                        request.getParameter("integritySecret"), request.getParameter("eventsSecret"));
                return estado(r.status(), r.json());

            } else if ("actualizarPerfilAdministrador".equals(accion)) {
                int id = Integer.parseInt(request.getParameter("id"));
                Integer sesionId = (Integer) request.getAttribute(AuthFilter.ATTR_USUARIO_ID);
                if (sesionId == null || sesionId.intValue() != id) {
                    return estado(403, "{\"error\":\"Solo puede modificar su propio perfil\"}");
                }
                DatosPerfil datos = new DatosPerfil(
                        request.getParameter("nombre"),
                        request.getParameter("email"),
                        request.getParameter("contrasena"),
                        request.getParameter("cargo"));
                Resultado r = adminService.actualizarPerfilAdministrador(
                        id,
                        (Integer) request.getAttribute(AuthFilter.ATTR_SESION_ID),
                        datos,
                        ConfiguracionBD.resolverUrlBaseSegura(request));
                return estado(r.status(), r.json());

            } else if ("docentesPendientes".equals(accion)) {
                return ok(adminService.docentesPendientesJson());

            } else if ("aprobarDocente".equals(accion)) {
                Resultado r = adminService.aprobarDocente(Integer.parseInt(request.getParameter("id")));
                return estado(r.status(), r.json());

            } else if ("usoAlmacenamiento".equals(accion)) {
                int docenteId = Integer.parseInt(request.getParameter("docenteId"));
                return ok(adminService.usoAlmacenamientoJson(docenteId));

            } else if ("actualizarCuota".equals(accion)) {
                Resultado r = adminService.actualizarCuota(
                        Integer.parseInt(request.getParameter("docenteId")),
                        request.getParameter("cuotaMB"));
                return estado(r.status(), r.json());

            } else if ("migrarSecretos".equals(accion)) {
                return ok(adminService.migrarSecretosJson());

            } else {
                return ok("");
            }
        } catch (Exception e) {
            return error(e);
        }
    }

    // ---------- Apoyo HTTP ----------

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
