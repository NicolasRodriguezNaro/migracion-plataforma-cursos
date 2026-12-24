package proyectasaber.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import proyectasaber.domain.CursoEnRuta;
import proyectasaber.domain.RutaAprendizaje;
import proyectasaber.security.AuthFilter;
import proyectasaber.service.AutodidactaService;
import proyectasaber.service.AutodidactaService.DatosPerfil;
import proyectasaber.service.AutodidactaService.Resultado;
import proyectasaber.util.ErrorUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * Vista autodidacta: rutas de aprendizaje y perfil. Equivalente REST de
 * AutodidactaServlet (/api/autodidacta).
 */
@RestController
@RequestMapping(value = "/api/autodidacta", produces = "application/json;charset=UTF-8")
public class AutodidactaController {

    private static final MediaType JSON_UTF8 = MediaType.valueOf("application/json;charset=UTF-8");
    private static final String ERROR_GENERICO = "No se pudo procesar la solicitud";

    private final AutodidactaService autodidactaService;

    public AutodidactaController(AutodidactaService autodidactaService) {
        this.autodidactaService = autodidactaService;
    }

    // ---------- GET ----------

    @GetMapping
    public ResponseEntity<String> obtener(HttpServletRequest request) {
        String accion = request.getParameter("accion");
        try {
            if ("rutas".equals(accion)) {
                int autodidactaId = Integer.parseInt(request.getParameter("autodidactaId"));
                if (!esPropioOAdminAuto(autodidactaId, request)) {
                    return estado(403, "{\"error\":\"No autorizado\"}");
                }
                return ok(autodidactaService.rutasJson(autodidactaId));

            } else if ("ruta".equals(accion)) {
                int id = Integer.parseInt(request.getParameter("id"));
                RutaAprendizaje r = autodidactaService.buscarRuta(id);
                if (r == null) {
                    return ok("{\"error\":\"Ruta no encontrada\"}");
                }
                if (!esPropioOAdminAuto(r.idAutodidacta, request)) {
                    return estado(403, "{\"error\":\"No autorizado\"}");
                }
                return ok(autodidactaService.rutaJson(r));

            } else if ("cursosDisponibles".equals(accion)) {
                return ok(autodidactaService.cursosDisponiblesJson());

            } else if ("perfil".equals(accion)) {
                int id = Integer.parseInt(request.getParameter("id"));
                if (!esPropioOAdminAuto(id, request)) {
                    return estado(403, "{\"error\":\"No autorizado\"}");
                }
                return ok(autodidactaService.perfilJson(id));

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

            if ("crearRuta".equals(accion)) {
                Integer sesionId = (Integer) request.getAttribute(AuthFilter.ATTR_USUARIO_ID);
                if (sesionId == null) {
                    return estado(403, "{\"error\":\"No autorizado\"}");
                }
                Resultado r = autodidactaService.crearRuta(
                        request.getParameter("nombre"),
                        request.getParameter("nivel"),
                        request.getParameter("descripcion"),
                        sesionId);
                return estado(r.status(), r.json());

            } else if ("actualizarRuta".equals(accion)) {
                int id = Integer.parseInt(request.getParameter("id"));
                RutaAprendizaje r = autodidactaService.buscarRuta(id);
                if (r == null) {
                    return ok("{\"error\":\"Ruta no encontrada\"}");
                }
                if (!esPropioOAdminAuto(r.idAutodidacta, request)) {
                    return estado(403, "{\"error\":\"No autorizado\"}");
                }
                Resultado res = autodidactaService.actualizarRuta(r,
                        request.getParameter("nombre"),
                        request.getParameter("nivel"),
                        request.getParameter("descripcion"));
                return estado(res.status(), res.json());

            } else if ("eliminarRuta".equals(accion)) {
                int idRuta = Integer.parseInt(request.getParameter("id"));
                if (!esRutaPropia(idRuta, request)) {
                    return estado(403, "{\"error\":\"No autorizado\"}");
                }
                boolean exito = autodidactaService.eliminarRuta(idRuta);
                return ok(exito ? "{\"mensaje\":\"Ruta eliminada\"}" : "{\"error\":\"No se pudo eliminar\"}");

            } else if ("agregarCurso".equals(accion)) {
                int rutaId = Integer.parseInt(request.getParameter("rutaId"));
                int cursoId = Integer.parseInt(request.getParameter("cursoId"));
                if (!esRutaPropia(rutaId, request)) {
                    return estado(403, "{\"error\":\"No autorizado\"}");
                }
                if (autodidactaService.existeCursoEnRuta(rutaId, cursoId)) {
                    return estado(409, "{\"error\":\"El curso ya esta en la ruta\"}");
                }
                int orden = AutodidactaService.parseInt(request.getParameter("orden"), 1);
                boolean exito = autodidactaService.agregarCurso(rutaId, cursoId, orden);
                return ok(exito ? "{\"mensaje\":\"Curso agregado\"}" : "{\"error\":\"No se pudo agregar\"}");

            } else if ("quitarCurso".equals(accion)) {
                int idCursoEnRuta = Integer.parseInt(request.getParameter("idCursoEnRuta"));
                if (!esCursoEnRutaPropio(idCursoEnRuta, request)) {
                    return estado(403, "{\"error\":\"No autorizado\"}");
                }
                boolean exito = autodidactaService.quitarCurso(idCursoEnRuta);
                return ok(exito ? "{\"mensaje\":\"Curso quitado\"}" : "{\"error\":\"No se pudo quitar\"}");

            } else if ("cambiarOrden".equals(accion)) {
                int idCursoEnRuta = Integer.parseInt(request.getParameter("idCursoEnRuta"));
                if (!esCursoEnRutaPropio(idCursoEnRuta, request)) {
                    return estado(403, "{\"error\":\"No autorizado\"}");
                }
                int nuevoOrden = Integer.parseInt(request.getParameter("nuevoOrden"));
                boolean exito = autodidactaService.cambiarOrden(idCursoEnRuta, nuevoOrden);
                return ok(exito ? "{\"mensaje\":\"Orden actualizado\"}" : "{\"error\":\"No se pudo cambiar el orden\"}");

            } else if ("guardarCursosRuta".equals(accion)) {
                int rutaId = Integer.parseInt(request.getParameter("rutaId"));
                if (!esRutaPropia(rutaId, request)) {
                    return estado(403, "{\"error\":\"No autorizado\"}");
                }
                String secuencia = request.getParameter("secuencia");
                List<Integer> ids = new ArrayList<>();
                if (secuencia != null && !secuencia.trim().isEmpty()) {
                    for (String s : secuencia.split(",")) {
                        String t = s.trim();
                        if (!t.isEmpty()) {
                            try { ids.add(Integer.parseInt(t)); } catch (NumberFormatException ex) {}
                        }
                    }
                }
                boolean exito = autodidactaService.guardarCursosRuta(rutaId, ids);
                return ok(exito ? "{\"mensaje\":\"Ruta guardada\"}" : "{\"error\":\"No se pudo guardar la ruta\"}");

            } else if ("actualizarPerfil".equals(accion)) {
                int id = Integer.parseInt(request.getParameter("id"));
                Integer sesionId = (Integer) request.getAttribute(AuthFilter.ATTR_USUARIO_ID);
                String rolSesion = (String) request.getAttribute(AuthFilter.ATTR_USUARIO_ROL);
                if (sesionId == null || (sesionId != id && !"ADMINISTRADOR".equals(rolSesion))) {
                    return estado(403, "{\"error\":\"No autorizado para modificar este perfil\"}");
                }
                Resultado r = autodidactaService.actualizarPerfil(id, new DatosPerfil(
                        request.getParameter("nombre"),
                        request.getParameter("email"),
                        request.getParameter("contrasena"),
                        request.getParameter("cargo"),
                        request.getParameter("areaInteres")));
                return estado(r.status(), r.json());

            } else {
                return ok("");
            }
        } catch (Exception e) {
            return error(e);
        }
    }

    // ---------- Apoyo HTTP ----------

    private boolean esPropioOAdminAuto(int autodidactaId, HttpServletRequest request) {
        Integer sesionId = (Integer) request.getAttribute(AuthFilter.ATTR_USUARIO_ID);
        String rol = (String) request.getAttribute(AuthFilter.ATTR_USUARIO_ROL);
        return sesionId != null && (sesionId == autodidactaId || "ADMINISTRADOR".equals(rol));
    }

    private boolean esRutaPropia(int rutaId, HttpServletRequest request) {
        RutaAprendizaje r = autodidactaService.buscarRuta(rutaId);
        return r != null && esPropioOAdminAuto(r.idAutodidacta, request);
    }

    private boolean esCursoEnRutaPropio(int idCursoEnRuta, HttpServletRequest request) {
        CursoEnRuta ce = autodidactaService.buscarCursoEnRuta(idCursoEnRuta);
        return ce != null && esRutaPropia(ce.idRutaAprendizaje, request);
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
