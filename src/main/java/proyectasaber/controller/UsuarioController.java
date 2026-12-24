package proyectasaber.controller;

import proyectasaber.config.ConfiguracionBD;
import proyectasaber.domain.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import proyectasaber.security.AuthFilter;
import proyectasaber.security.Autorizacion;
import proyectasaber.security.SesionCookie;
import proyectasaber.service.UsuarioService;
import proyectasaber.service.UsuarioService.DatosPerfil;
import proyectasaber.service.UsuarioService.DatosRegistro;
import proyectasaber.service.UsuarioService.Resultado;
import proyectasaber.service.UsuarioService.ResultadoLogin;
import proyectasaber.util.ErrorUtil;

import java.util.List;

/**
 * Usuarios, autenticacion y sesiones. Equivalente REST de UsuarioServlet:
 * mismas rutas, parametros (accion) y respuestas JSON. La logica de negocio
 * vive en UsuarioService; aqui solo se resuelve HTTP (cookies, Origin,
 * estados y parseo de parametros).
 */
@RestController
@RequestMapping(value = "/api/usuarios", produces = "application/json;charset=UTF-8")
public class UsuarioController {

    private static final MediaType JSON_UTF8 = MediaType.valueOf("application/json;charset=UTF-8");
    private static final String ERROR_GENERICO = "No se pudo procesar la solicitud";

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    // ---------- GET ----------

    @GetMapping
    public ResponseEntity<String> obtener(HttpServletRequest request) {
        String accion = request.getParameter("accion");
        String idParam = request.getParameter("id");
        String email = request.getParameter("email");

        try {
            // Verificacion publica por enlace.
            if ("verificarCorreo".equals(accion)) {
                return ok(usuarioService.verificarCorreo(request.getParameter("token")));
            }
            // La cookie de sesion principal ya cubre /uploads. Se conserva el
            // endpoint por compatibilidad, pero no emite una cookie adicional.
            if ("sesionArchivo".equals(accion)) {
                Integer uid = (Integer) request.getAttribute(AuthFilter.ATTR_USUARIO_ID);
                if (uid == null) {
                    return estado(401, "{\"error\":\"Sesion no valida\"}");
                }
                return ok("{\"ok\":true}");
            }
            // Permite recuperar los datos no sensibles del usuario cuando la
            // cookie sigue vigente pero localStorage fue limpiado.
            if ("sesionActual".equals(accion)) {
                Integer uid = (Integer) request.getAttribute(AuthFilter.ATTR_USUARIO_ID);
                Usuario actual = uid != null ? usuarioService.buscarPorId(uid) : null;
                if (actual == null) {
                    return estado(401, "{\"error\":\"Sesion no valida\"}");
                }
                return ok(usuarioService.toJson(actual));
            }
            if (idParam != null) {
                Usuario u = usuarioService.buscarPorId(Integer.parseInt(idParam));
                return ok(u != null ? usuarioService.toJson(u) : "{\"error\":\"Usuario no encontrado\"}");
            }
            if (email != null) {
                Usuario u = usuarioService.buscarPorEmail(email);
                return ok(u != null ? usuarioService.toJson(u) : "{\"error\":\"Usuario no encontrado\"}");
            }
            List<Usuario> lista = usuarioService.listarTodos();
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < lista.size(); i++) {
                sb.append(usuarioService.toJson(lista.get(i)));
                if (i < lista.size() - 1) sb.append(",");
            }
            sb.append("]");
            return ok(sb.toString());
        } catch (Exception e) {
            return error(e);
        }
    }

    // ---------- POST ----------

    @PostMapping
    public ResponseEntity<String> crear(HttpServletRequest request, HttpServletResponse response) {
        try {
            String accion = request.getParameter("accion");

            // Iniciar sesion: por POST (las credenciales no viajan en la URL).
            if ("login".equals(accion)) {
                return login(request, response);
            }

            // Cerrar sesion: revoca el token en el servidor.
            if ("logout".equals(accion)) {
                if (!SesionCookie.origenValido(request)) {
                    return estado(403, "{\"error\":\"Origen de la solicitud no valido\"}");
                }
                // El token se toma solo de la cookie HttpOnly o de la cabecera
                // X-Token-Sesion; nunca de un parametro que pueda quedar en logs.
                String token = SesionCookie.leer(request);
                if (token == null || token.trim().isEmpty()) token = request.getHeader("X-Token-Sesion");
                usuarioService.cerrarSesion(token);
                SesionCookie.limpiar(request, response);
                return ok("{\"mensaje\":\"Sesion cerrada\"}");
            }

            // Reenvio publico de verificacion (respuesta generica).
            if ("reenviarVerificacion".equals(accion)) {
                return ok(usuarioService.reenviarVerificacion(
                        request.getParameter("email"), ipCliente(request),
                        ConfiguracionBD.resolverUrlBaseSegura(request)));
            }

            // Actualizacion de la cuenta por POST (los datos viajan en el cuerpo).
            if ("actualizarPerfil".equals(accion)) {
                return actualizarCuenta(request);
            }

            if ("activarUsuario".equals(accion)) {
                if (!Autorizacion.admin(request)) {
                    return estado(403, "{\"error\":\"No autorizado\"}");
                }
                boolean exito = usuarioService.activarUsuario(Integer.parseInt(request.getParameter("id")));
                return ok(exito ? "{\"mensaje\":\"Usuario activado\"}" : "{\"error\":\"No se pudo activar\"}");
            }
            if ("desactivarUsuario".equals(accion)) {
                if (!Autorizacion.admin(request)) {
                    return estado(403, "{\"error\":\"No autorizado\"}");
                }
                boolean exito = usuarioService.desactivarUsuario(Integer.parseInt(request.getParameter("id")));
                return ok(exito ? "{\"mensaje\":\"Usuario desactivado\"}" : "{\"error\":\"No se pudo desactivar\"}");
            }
            // Aprobacion explicita de docentes por el administrador.
            if ("aprobarDocente".equals(accion)) {
                if (!Autorizacion.admin(request)) {
                    return estado(403, "{\"error\":\"No autorizado\"}");
                }
                Resultado r = usuarioService.aprobarDocente(Integer.parseInt(request.getParameter("id")));
                return estado(r.status(), r.json());
            }

            // Registro publico (cualquier otra accion sin sesion o accion=registrar).
            DatosRegistro datos = new DatosRegistro(
                    request.getParameter("nombre"),
                    request.getParameter("email"),
                    request.getParameter("contrasena"),
                    request.getParameter("rol"),
                    request.getParameter("contrasenaConfirmacion"),
                    request.getParameter("materia"),
                    request.getParameter("institucion"),
                    request.getParameter("biografia"),
                    request.getParameter("grado"),
                    request.getParameter("cargo"),
                    request.getParameter("areaInteres"));
            Resultado r = usuarioService.registrar(datos, ipCliente(request),
                    ConfiguracionBD.resolverUrlBaseSegura(request));
            return estado(r.status(), r.json());
        } catch (Exception e) {
            return error(e);
        }
    }

    // ---------- PUT ----------

    @PutMapping
    public ResponseEntity<String> actualizar(HttpServletRequest request) {
        try {
            return actualizarCuenta(request);
        } catch (Exception e) {
            return error(e);
        }
    }

    // ---------- DELETE ----------

    @DeleteMapping
    public ResponseEntity<String> eliminar(HttpServletRequest request) {
        try {
            if (!Autorizacion.admin(request)) {
                return estado(403, "{\"error\":\"No autorizado\"}");
            }
            int id = Integer.parseInt(request.getParameter("id"));
            // Por integridad de la base de datos no se borra la cuenta: se
            // deshabilita y se cancelan sus suscripciones activas.
            return ok(usuarioService.eliminarUsuario(id));
        } catch (Exception e) {
            return error(e);
        }
    }

    // ---------- Apoyo HTTP ----------

    private ResponseEntity<String> login(HttpServletRequest request, HttpServletResponse response) {
        String loginEmail = request.getParameter("email");
        String loginPass = request.getParameter("contrasena");
        if (loginEmail == null || loginPass == null) {
            return ok("{\"error\":\"Email y contrasena requeridos\"}");
        }
        if (!SesionCookie.origenValido(request)) {
            return estado(403, "{\"error\":\"Origen de la solicitud no valido\"}");
        }
        // No se crea una sesion cuya cookie viajaria en claro: solo HTTPS
        // (o HTTP en el propio equipo con -Dmicursos.dev.httpLocal=true).
        if (!SesionCookie.transporteSeguroParaSesion(request)) {
            return estado(403, "{\"error\":\"Inicia sesion mediante HTTPS\"}");
        }

        ResultadoLogin r = usuarioService.login(loginEmail, loginPass, ipCliente(request));
        if (r.tokenSesion() != null) {
            SesionCookie.emitir(request, response, r.tokenSesion());
        }
        ResponseEntity.BodyBuilder builder = ResponseEntity.status(r.status()).contentType(JSON_UTF8);
        if (r.retryAfterSegundos() != null) {
            builder.header("Retry-After", String.valueOf(r.retryAfterSegundos()));
        }
        return builder.body(r.json());
    }

    private ResponseEntity<String> actualizarCuenta(HttpServletRequest request) throws Exception {
        int id = Integer.parseInt(request.getParameter("id"));

        // Solo el propio usuario (o un administrador RBAC) puede modificar la cuenta.
        Integer sesionId = (Integer) request.getAttribute(AuthFilter.ATTR_USUARIO_ID);
        if (sesionId == null || (sesionId.intValue() != id && !Autorizacion.admin(request))) {
            return estado(403, "{\"error\":\"No autorizado para modificar esta cuenta\"}");
        }

        DatosPerfil datos = new DatosPerfil(
                request.getParameter("nombre"),
                request.getParameter("email"),
                request.getParameter("contrasena"));
        Resultado r = usuarioService.actualizarCuenta(
                id,
                sesionId.intValue() == id,
                (Integer) request.getAttribute(AuthFilter.ATTR_SESION_ID),
                datos,
                ConfiguracionBD.resolverUrlBaseSegura(request));
        return estado(r.status(), r.json());
    }

    private String ipCliente(HttpServletRequest request) {
        String peer = request.getRemoteAddr();
        // X-Forwarded-For solo se acepta si la conexion directa viene de un
        // proxy configurado como confiable. Se toma la primera IP no confiable
        // de derecha a izquierda, no el primer valor (falsificable por el cliente).
        if (!ConfiguracionBD.isProxyConfiable()
                || !ConfiguracionBD.esProxyDeConfianza(peer)) {
            return peer;
        }
        String xff = request.getHeader("X-Forwarded-For");
        if (xff == null || xff.trim().isEmpty()) return peer;
        String[] partes = xff.split(",");
        for (int i = partes.length - 1; i >= 0; i--) {
            String ip = partes[i].trim();
            if (ip.isEmpty()) continue;
            if (!ConfiguracionBD.esProxyDeConfianza(ip)) return ip;
        }
        return peer;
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
