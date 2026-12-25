package proyectasaber.service;

import proyectasaber.config.ConfiguracionBD;
import proyectasaber.config.Conexion;
import proyectasaber.domain.Administrador;
import proyectasaber.domain.Autodidacta;
import proyectasaber.domain.Docente;
import proyectasaber.domain.Estudiante;
import proyectasaber.domain.LoginConcurrencyGuard;
import proyectasaber.domain.PasswordUtil;
import proyectasaber.domain.PlanSuscripcion;
import proyectasaber.domain.Sesion;
import proyectasaber.domain.Suscripcion;
import proyectasaber.domain.TokenUtil;
import proyectasaber.domain.Usuario;
import proyectasaber.domain.enums.EstadoSuscripcion;
import proyectasaber.domain.enums.Rol;
import org.springframework.stereotype.Service;
import proyectasaber.repository.jdbc.AdministradorDAO;
import proyectasaber.repository.jdbc.AutodidactaDAO;
import proyectasaber.repository.jdbc.DocenteDAO;
import proyectasaber.repository.jdbc.EstudianteDAO;
import proyectasaber.repository.jdbc.SuscripcionDAO;
import proyectasaber.util.LogUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.logging.Logger;

/**
 * Logica de negocio de usuarios y sesiones (portada de UsuarioServlet):
 * login con control de intentos, registro con verificacion de correo,
 * actualizacion de perfil, activacion/desactivacion y aprobacion de docentes.
 *
 * Esta clase no conoce HTTP: el controlador se encarga de cookies, Origin,
 * estados HTTP y del parsing de parametros.
 */
@Service
public class UsuarioService {

    private static final Logger LOG = Logger.getLogger(UsuarioService.class.getName());

    private final UsuarioJpaService usuarioJpaService;
    private final SesionService sesionService;
    private final IntentoLoginService intentoLoginService;
    private final LimiteAccionService limiteAccionService;
    private final RolJpaService rolJpaService;
    private final PlanSuscripcionService planSuscripcionService;

    public UsuarioService(PlanSuscripcionService planSuscripcionService,
                          SesionService sesionService,
                          IntentoLoginService intentoLoginService,
                          LimiteAccionService limiteAccionService,
                          RolJpaService rolJpaService,
                          UsuarioJpaService usuarioJpaService) {
        this.planSuscripcionService = planSuscripcionService;
        this.sesionService = sesionService;
        this.intentoLoginService = intentoLoginService;
        this.limiteAccionService = limiteAccionService;
        this.rolJpaService = rolJpaService;
        this.usuarioJpaService = usuarioJpaService;
    }

    // Los contadores se registran despues de una contrasena incorrecta. Una
    // contrasena correcta siempre puede iniciar sesion y limpia los contadores.
    private static final int MAX_LOCAL = 5;       // correo + IP
    private static final int MAX_CUENTA = 10;     // global por correo
    private static final int MAX_IP = 100;        // global por IP
    private static final long VENTANA_MS = 15L * 60L * 1000L;
    private static final long LIMPIEZA_MS = 24L * 60L * 60L * 1000L;

    // Respuesta unica para no revelar si un correo ya existe.
    private static final String MENSAJE_REGISTRO_GENERICO =
            "{\"mensaje\":\"Si el correo es valido, recibiras las instrucciones para completar el registro.\"}";

    /** Resultado generico de una operacion: estado HTTP + cuerpo JSON. */
    public record Resultado(int status, String json) {
    }

    /** Resultado del login; tokenSesion solo viene informado si se creo la sesion. */
    public record ResultadoLogin(int status, String json, String tokenSesion, Integer retryAfterSegundos) {
    }

    /** Datos del formulario de registro. */
    public record DatosRegistro(String nombre, String email, String contrasena, String rol,
            String contrasenaConfirmacion, String materia, String institucion, String biografia,
            String grado, String cargo, String areaInteres) {
    }

    /** Datos editables de una cuenta (cualquiera puede venir nulo). */
    public record DatosPerfil(String nombre, String email, String contrasena) {
    }

    // ---------- Consultas ----------

    public Usuario buscarPorId(int id) {
        return usuarioJpaService.buscarPorId(id);
    }

    public Usuario buscarPorEmail(String email) {
        return usuarioJpaService.buscarPorEmail(email);
    }

    public List<Usuario> listarTodos() {
        return usuarioJpaService.listarTodos();
    }

    public String toJson(Usuario u) {
        StringBuilder sb = new StringBuilder("{\"id\":" + u.getIdUsuario() +
            ",\"nombre\":\"" + escapeJson(u.nombreUsuario) +
            "\",\"email\":\"" + escapeJson(u.emailUsuario) +
            "\",\"rol\":\"" + (u.rolUsuario != null ? u.rolUsuario.name() : "") +
            "\",\"roles\":" + rolesJson(u.getIdUsuario()) +
            ",\"activo\":" + u.activoUsuario +
            ",\"correoVerificado\":" + u.correoVerificadoUsuario);
        if (u.rolUsuario == Rol.DOCENTE) {
            try {
                DocenteDAO docenteDAO = new DocenteDAO();
                Docente d = docenteDAO.buscarPorId(u.getIdUsuario());
                if (d != null) {
                    sb.append(",\"aprobadoDocente\":").append(d.aprobadoDocente);
                    sb.append(",\"cuotaBytes\":").append(d.cuotaAlmacenamientoBytesDocente);
                    sb.append(",\"usoBytes\":").append(docenteDAO.usoAlmacenamiento(u.getIdUsuario()));
                }
            } catch (Exception e) { }
        }
        sb.append("}");
        return sb.toString();
    }

    public String rolesJson(int idUsuario) {
        StringBuilder sb = new StringBuilder("[");
        int i = 0;
        for (String r : rolJpaService.rolesDeUsuario(idUsuario)) {
            if (i++ > 0) sb.append(',');
            sb.append('"').append(escapeJson(r)).append('"');
        }
        return sb.append(']').toString();
    }

    // ---------- Login / logout ----------

    public ResultadoLogin login(String loginEmail, String loginPass, String ipIntento) {
        // El semaforo global limita el CPU de PBKDF2 y los contadores se
        // evaluan solo despues de un fallo.
        String emailNormalizado = loginEmail.trim().toLowerCase(Locale.ROOT);
        String claveLocal = TokenUtil.hashToken("login:" + emailNormalizado + "|" + ipIntento);
        String claveCuenta = TokenUtil.hashToken("cuenta:" + emailNormalizado);
        String claveIp = TokenUtil.hashToken("ip:" + ipIntento);
        intentoLoginService.limpiarAntiguos(LIMPIEZA_MS);

        Usuario u = usuarioJpaService.buscarPorEmail(loginEmail.trim());
        boolean credencialesOk = false;
        LoginConcurrencyGuard.Token permisoPbkdf2 = LoginConcurrencyGuard.adquirir(ipIntento);
        if (permisoPbkdf2 == null) {
            return new ResultadoLogin(429,
                    "{\"error\":\"Servicio temporalmente ocupado. Intenta de nuevo en unos segundos.\"}",
                    null, 5);
        }
        try {
            if (u != null && PasswordUtil.esHash(u.contrasenaHashUsuario)) {
                credencialesOk = PasswordUtil.verificar(loginPass, u.contrasenaHashUsuario);
                if (credencialesOk && PasswordUtil.necesitaRehash(u.contrasenaHashUsuario)) {
                    usuarioJpaService.actualizarContrasenaHashUsuario(u.emailUsuario,
                            PasswordUtil.hashear(loginPass));
                }
            } else {
                // Mismo costo criptografico cuando el correo no existe o el hash no es valido.
                PasswordUtil.verificarFicticio(loginPass);
            }
        } finally {
            LoginConcurrencyGuard.liberar(permisoPbkdf2);
        }

        if (credencialesOk) {
            // Una clave correcta limpia los contadores antes de validar el estado de la cuenta.
            intentoLoginService.limpiar(claveLocal);
            intentoLoginService.limpiar(claveCuenta);
            intentoLoginService.limpiar(claveIp);
            if (!u.correoVerificadoUsuario
                    && ConfiguracionBD.requiereVerificacionCorreo(u.rolUsuario != null ? u.rolUsuario.name() : null)) {
                return new ResultadoLogin(200,
                        "{\"error\":\"Debes verificar tu correo antes de iniciar sesion. Revisa tu bandeja.\"}",
                        null, null);
            }
            if (!u.activoUsuario) {
                if (u.rolUsuario == Rol.DOCENTE) {
                    return new ResultadoLogin(200,
                            "{\"error\":\"Tu cuenta docente esta pendiente de aprobacion por el administrador.\"}",
                            null, null);
                }
                return new ResultadoLogin(200,
                        "{\"error\":\"Tu cuenta esta desactivada. Contacta al administrador.\"}", null, null);
            }
            if (u.rolUsuario == Rol.DOCENTE) {
                DocenteDAO docenteDAO = new DocenteDAO();
                Docente d = docenteDAO.buscarPorId(u.getIdUsuario());
                if (d != null && !d.aprobadoDocente) {
                    return new ResultadoLogin(200,
                            "{\"error\":\"Tu cuenta docente esta pendiente de aprobacion por el administrador.\"}",
                            null, null);
                }
            }
            sesionService.eliminarExpiradas();
            Sesion s = new Sesion();
            s.tokenSesion = TokenUtil.generarToken();
            s.fechaInicioSesion = new Date();
            s.fechaExpiracionSesion = new Date(System.currentTimeMillis() + 86400000L);
            s.idUsuario = u.getIdUsuario();
            // No se emite cookie si la sesion no quedo persistida en MySQL.
            if (!sesionService.crearSesion(s)) {
                return new ResultadoLogin(503,
                        "{\"error\":\"No se pudo iniciar la sesion. Intenta de nuevo.\"}", null, null);
            }
            String json = "{\"id\":" + u.getIdUsuario()
                    + ",\"rol\":\"" + (u.rolUsuario != null ? u.rolUsuario.name() : "")
                    + "\",\"roles\":" + rolesJson(u.getIdUsuario())
                    + ",\"nombre\":\"" + escapeJson(u.nombreUsuario)
                    + "\",\"email\":\"" + escapeJson(u.emailUsuario) + "\"}";
            return new ResultadoLogin(200, json, s.tokenSesion, null);
        }

        try {
            boolean bloqueado = intentoLoginService.registrarFallosYEstaBloqueado(
                    claveLocal, claveCuenta, claveIp,
                    MAX_LOCAL, MAX_CUENTA, MAX_IP, VENTANA_MS);
            if (bloqueado) {
                return new ResultadoLogin(429,
                        "{\"error\":\"Demasiados intentos fallidos. Espera unos minutos.\"}", null, 900);
            }
        } catch (SQLException e) {
            // Si no se puede registrar el fallo, no se permite continuar como si nada hubiera pasado.
            System.err.println("[Login] No se pudo registrar el intento fallido");
            return new ResultadoLogin(503,
                    "{\"error\":\"Servicio de autenticacion temporalmente no disponible. Intenta de nuevo.\"}",
                    null, null);
        }
        return new ResultadoLogin(200, "{\"error\":\"Credenciales incorrectas\"}", null, null);
    }

    /** Revoca la sesion asociada al token, si existe. */
    public void cerrarSesion(String token) {
        if (token != null && !token.trim().isEmpty()) {
            Sesion s = sesionService.buscarPorToken(token.trim());
            if (s != null) sesionService.eliminarSesion(s.getIdSesion());
        }
    }

    // ---------- Verificacion de correo ----------

    public String verificarCorreo(String token) {
        if (token == null || token.trim().isEmpty()) {
            return "{\"error\":\"Token invalido\"}";
        }
        String hash = TokenUtil.hashToken(token.trim());
        Usuario u = usuarioJpaService.buscarPorTokenVerificacion(hash);
        if (u == null) {
            return "{\"error\":\"Token invalido o ya utilizado\"}";
        }
        if (u.fechaExpiracionVerificacionUsuario != null
                && u.fechaExpiracionVerificacionUsuario.before(new Date())) {
            return "{\"error\":\"El enlace expiro. Solicita un nuevo correo de verificacion.\"}";
        }
        if (!usuarioJpaService.marcarCorreoVerificado(u.getIdUsuario())) {
            return "{\"error\":\"No se pudo verificar\"}";
        }
        if (u.rolUsuario == Rol.DOCENTE) {
            return "{\"mensaje\":\"Correo verificado. Tu cuenta docente esta pendiente de aprobacion por el administrador.\"}";
        }
        return "{\"mensaje\":\"Correo verificado. Ya puedes iniciar sesion.\"}";
    }

    public String reenviarVerificacion(String email, String ipCliente, String baseUrl) {
        // Respuesta generica para no revelar si el correo existe.
        String generico = "{\"mensaje\":\"Si el correo existe y esta pendiente, recibiras un nuevo enlace.\"}";
        if (email == null || !emailValido(email)) {
            return generico;
        }
        // Limite por correo y por IP antes de generar o enviar nada.
        String emailNorm = email.trim().toLowerCase(Locale.ROOT);
        String claveEmail = TokenUtil.hashToken("verif:email:" + emailNorm);
        String claveIp = TokenUtil.hashToken("verif:ip:" + ipCliente);
        long ventana = 15L * 60L * 1000L;
        try {
            boolean permitido = limiteAccionService.permitirYRegistrar(
                    claveEmail, 3, ventana, 60_000L,
                    claveIp, 10, ventana);
            if (!permitido) {
                return generico;
            }
        } catch (SQLException e) {
            // Fail closed: si no se puede verificar el limite, no se envia.
            System.err.println("[Verificacion] No se pudo verificar el limite: " + e.getMessage());
            return generico;
        }

        Usuario u = usuarioJpaService.buscarPorEmail(email.trim());
        if (u == null || u.correoVerificadoUsuario
                || !ConfiguracionBD.requiereVerificacionCorreo(u.rolUsuario != null ? u.rolUsuario.name() : null)) {
            return generico;
        }
        String tokenPlano = TokenUtil.generarToken();
        String tokenHash = TokenUtil.hashToken(tokenPlano);
        Date exp = new Date(System.currentTimeMillis() + 24L * 60L * 60L * 1000L);
        usuarioJpaService.guardarTokenVerificacion(u.getIdUsuario(), tokenHash, exp);
        String enlace = baseUrl + "/verificar-correo.html?token=" + tokenPlano;
        CorreoService.ResultadoEnvio envio =
                CorreoService.enviarVerificacionDocente(u.emailUsuario, u.nombreUsuario, enlace);
        if (!envio.ok) {
            System.err.println("[Verificacion] No se pudo enviar el correo de verificacion");
        }
        return generico;
    }

    // ---------- Registro ----------

    public Resultado registrar(DatosRegistro datos, String ipCliente, String baseUrl) throws Exception {
        String nombre = datos.nombre();
        String email = datos.email();
        String contrasena = datos.contrasena();
        String rol = datos.rol();

        if (nombre == null || email == null || contrasena == null || rol == null) {
            return new Resultado(200, "{\"error\":\"Todos los campos son requeridos\"}");
        }
        if (!emailValido(email)) {
            return new Resultado(200, "{\"error\":\"El correo no es valido\"}");
        }
        String errorPass = PasswordUtil.validar(contrasena);
        if (errorPass != null) {
            return new Resultado(200, "{\"error\":\"" + escapeJson(errorPass) + "\"}");
        }

        // El registro publico solo permite los tres roles de la plataforma;
        // nunca ADMINISTRADOR (escalada de privilegios).
        if (!"ESTUDIANTE".equals(rol) && !"AUTODIDACTA".equals(rol) && !"DOCENTE".equals(rol)) {
            return new Resultado(200, "{\"error\":\"Rol no valido\"}");
        }

        String contrasenaConfirmacion = datos.contrasenaConfirmacion();
        if (contrasenaConfirmacion != null && !contrasenaConfirmacion.isEmpty()
                && !contrasenaConfirmacion.equals(contrasena)) {
            return new Resultado(200, "{\"error\":\"Las contrasenas no coinciden\"}");
        }

        // Limite de registro: 4 intentos por correo y 4 por IP cada 24 h.
        String emailRegistro = email.trim().toLowerCase(Locale.ROOT);
        String claveRegEmail = TokenUtil.hashToken("registro:email:" + emailRegistro);
        String claveRegIp = TokenUtil.hashToken("registro:ip:" + ipCliente);
        long ventanaRegistro = 24L * 60L * 60L * 1000L;
        try {
            boolean permitido = limiteAccionService.permitirYRegistrar(
                    claveRegEmail, 4, ventanaRegistro, 0L,
                    claveRegIp, 4, ventanaRegistro);
            if (!permitido) {
                return new Resultado(200, MENSAJE_REGISTRO_GENERICO);
            }
        } catch (SQLException e) {
            System.err.println("[Registro] No se pudo verificar el limite de registro");
            return new Resultado(200, MENSAJE_REGISTRO_GENERICO);
        }

        Usuario existente = usuarioJpaService.buscarPorEmail(email);
        if (existente != null) {
            return new Resultado(200, MENSAJE_REGISTRO_GENERICO);
        }

        Usuario u = crearInstanciaRol(rol);
        if (u == null) {
            return new Resultado(200, "{\"error\":\"Rol no valido\"}");
        }
        boolean esDocente = "DOCENTE".equals(rol);
        boolean exigeCorreo = ConfiguracionBD.requiereVerificacionCorreo(rol);
        u.nombreUsuario = nombre;
        u.emailUsuario = email;
        u.contrasenaHashUsuario = PasswordUtil.hashear(contrasena);
        // El docente nace inactivo; sera aprobado por el admin.
        u.activoUsuario = !esDocente;
        u.rolUsuario = Rol.valueOf(rol);
        u.correoVerificadoUsuario = !exigeCorreo;
        u.tokenVerificacionUsuario = null;
        u.fechaExpiracionVerificacionUsuario = null;
        String tokenPlano = null;
        if (exigeCorreo) {
            tokenPlano = TokenUtil.generarToken();
            String tokenHash = TokenUtil.hashToken(tokenPlano);
            Date expiracion = new Date(System.currentTimeMillis() + 24L * 60L * 60L * 1000L);
            u.tokenVerificacionUsuario = tokenHash;
            u.fechaExpiracionVerificacionUsuario = expiracion;
        }

        try (Connection conn = Conexion.getConnection()) {
            conn.setAutoCommit(false);
            try {
                if (!usuarioJpaService.crearUsuario(conn, u)) {
                    throw new SQLException("No se pudo crear el usuario");
                }
                if (!crearPerfilRol(conn, u, datos)) {
                    throw new SQLException("No se pudo crear el perfil del usuario");
                }
                conn.commit();
                // La respuesta publica es siempre la misma para no revelar
                // si el correo ya existia ni el resultado del envio.
                if (exigeCorreo && tokenPlano != null) {
                    String enlace = baseUrl + "/verificar-correo.html?token=" + tokenPlano;
                    CorreoService.ResultadoEnvio envio =
                            CorreoService.enviarVerificacionDocente(email, nombre, enlace);
                    if (!envio.ok) {
                        System.err.println("[Registro] No se pudo enviar el correo de verificacion");
                    }
                }
                return new Resultado(200, MENSAJE_REGISTRO_GENERICO);
            } catch (SQLException ex) {
                conn.rollback();
                if (ex.getErrorCode() == 1062) {
                    // Duplicado por concurrencia: misma respuesta generica.
                    return new Resultado(200, MENSAJE_REGISTRO_GENERICO);
                }
                LogUtil.error(LOG, "UsuarioService.registrar", ex);
                return new Resultado(409, "{\"error\":\"No se pudo completar el registro. Intenta de nuevo.\"}");
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    private Usuario crearInstanciaRol(String rol) {
        switch (rol) {
            case "ESTUDIANTE": return new Estudiante();
            case "AUTODIDACTA": return new Autodidacta();
            case "DOCENTE": return new Docente();
            case "ADMINISTRADOR": return new Administrador();
            default: return null;
        }
    }

    private boolean crearPerfilRol(Connection conn, Usuario u, DatosRegistro datos) throws SQLException {
        String rol = u.rolUsuario != null ? u.rolUsuario.name() : "";
        boolean ok = true;
        if ("DOCENTE".equals(rol)) {
            Docente d = new Docente();
            d.setIdUsuario(u.getIdUsuario());
            d.materiaDocente = datos.materia();
            d.institucionDocente = datos.institucion();
            d.biografiaDocente = datos.biografia();
            d.aprobadoDocente = false;
            d.fechaAprobacionDocente = null;
            d.cuotaAlmacenamientoBytesDocente = 2147483648L;
            ok = new DocenteDAO().crearDocente(conn, d);
        } else if ("ESTUDIANTE".equals(rol)) {
            Estudiante e = new Estudiante();
            e.setIdUsuario(u.getIdUsuario());
            e.gradoEstudiante = datos.grado();
            e.institucionEstudiante = datos.institucion();
            ok = new EstudianteDAO().crearEstudiante(conn, e);
        } else if ("AUTODIDACTA".equals(rol)) {
            Autodidacta a = new Autodidacta();
            a.setIdUsuario(u.getIdUsuario());
            a.cargoAutodidacta = datos.cargo();
            a.areaInteresAutodidacta = datos.areaInteres();
            ok = new AutodidactaDAO().crearAutodidacta(conn, a);
        } else if ("ADMINISTRADOR".equals(rol)) {
            Administrador a = new Administrador();
            a.setIdUsuario(u.getIdUsuario());
            ok = new AdministradorDAO().crearAdministrador(conn, a);
        }
        if (!ok) return false;
        // RBAC: todo usuario nuevo queda registrado tambien en usuario_rol.
        String codigoRol = u.rolUsuario != null ? u.rolUsuario.name() : "";
        String sqlRol = "INSERT IGNORE INTO usuario_rol (id_usuario, id_rol, ambito_usuario_rol, "
                + "id_ambito_usuario_rol, activo_usuario_rol) "
                + "SELECT ?, r.id_rol, 'GLOBAL', 0, 1 FROM rol r WHERE r.codigo_rol = ?";
        try (PreparedStatement ps = conn.prepareStatement(sqlRol)) {
            ps.setInt(1, u.getIdUsuario());
            ps.setString(2, codigoRol);
            if (ps.executeUpdate() == 0) {
                // Si el rol aun no existe en el catalogo RBAC no se bloquea el
                // registro historico; el respaldo por rol_usuario sigue activo.
                LogUtil.registrar(LOG, java.util.logging.Level.WARNING,
                        "No se pudo insertar usuario_rol para " + codigoRol, null);
            }
        }
        return crearSuscripcionFreeRol(conn, u);
    }

    // Asigna automaticamente el plan Free correspondiente al rol del nuevo usuario.
    private boolean crearSuscripcionFreeRol(Connection conn, Usuario u) throws SQLException {
        // Los docentes usan el nuevo sistema plan_creador (Free/Pro) en su panel
        // de finanzas; no necesitan una suscripcion legacy en plan_suscripcion.
        if (u.rolUsuario == null || u.rolUsuario == Rol.ADMINISTRADOR
                || u.rolUsuario == Rol.DOCENTE) return true;
        PlanSuscripcion plan = planSuscripcionService.buscarPorRolYTipo(u.rolUsuario.name(), "FREE");
        if (plan == null || !plan.activoPlanSuscripcion) {
            throw new SQLException("No hay plan Free activo para el rol " + u.rolUsuario.name());
        }
        Suscripcion s = new Suscripcion();
        s.fechaInicioSuscripcion = new Date();
        s.estadoSuscripcion = EstadoSuscripcion.ACTIVA;
        s.idUsuarioConSuscripcion = u.getIdUsuario();
        s.idPlanSuscripcion = plan.getIdPlanSuscripcion();
        return new SuscripcionDAO().crearSuscripcion(conn, s);
    }

    // ---------- Actualizacion de cuenta ----------

    /**
     * Actualiza la cuenta propia (o cualquiera si quien llama es administrador,
     * validado por el controlador). Devuelve estado HTTP + JSON.
     */
    public Resultado actualizarCuenta(int id, boolean esPropia, Integer sesionActualId,
            DatosPerfil datos, String baseUrl) throws Exception {
        Usuario u = usuarioJpaService.buscarPorId(id);
        if (u == null) {
            return new Resultado(200, "{\"error\":\"Usuario no encontrado\"}");
        }
        String emailOriginal = u.emailUsuario;
        if (datos.nombre() != null) u.nombreUsuario = datos.nombre();
        if (datos.email() != null) u.emailUsuario = datos.email();

        boolean contrasenaCambiada = false;
        if (datos.contrasena() != null && !datos.contrasena().isEmpty()) {
            String errorPass = PasswordUtil.validar(datos.contrasena());
            if (errorPass != null) {
                return new Resultado(200, "{\"error\":\"" + escapeJson(errorPass) + "\"}");
            }
            u.contrasenaHashUsuario = PasswordUtil.hashear(datos.contrasena());
            contrasenaCambiada = true;
        }

        int sesionConservar = (esPropia && sesionActualId != null) ? sesionActualId : 0;

        try (Connection conn = Conexion.getConnection()) {
            conn.setAutoCommit(false);
            try {
                PerfilService.Resultado res = PerfilService.actualizar(
                        conn, u, emailOriginal, contrasenaCambiada,
                        sesionConservar, baseUrl, false, usuarioJpaService);
                if (!res.ok()) {
                    conn.rollback();
                    return new Resultado(200, "{\"error\":\"" + escapeJson(res.error) + "\"}");
                }
                conn.commit();

                if (res.emailCambio && u.rolUsuario != null
                        && ConfiguracionBD.requiereVerificacionCorreo(u.rolUsuario.name())) {
                    CorreoService.ResultadoEnvio envio =
                            CorreoService.enviarVerificacionCuenta(
                                    res.emailNuevo, u.nombreUsuario, res.enlaceVerificacion);
                    if (envio.ok) {
                        return new Resultado(200, "{\"mensaje\":\"Perfil actualizado. Verifica tu nuevo correo.\"}");
                    }
                    return new Resultado(200, "{\"mensaje\":\"Perfil actualizado, pero no se pudo enviar el correo de verificacion. Solicita un reenvio.\"}");
                }
                return new Resultado(200, "{\"mensaje\":\"Usuario actualizado\"}");
            } catch (Exception e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    // ---------- Administracion de usuarios ----------

    public boolean activarUsuario(int id) {
        return usuarioJpaService.activarUsuario(id);
    }

    public boolean desactivarUsuario(int id) {
        return usuarioJpaService.desactivarUsuario(id);
    }

    public String eliminarUsuario(int id) {
        // Por integridad de la base de datos no se borra la cuenta; se
        // deshabilita (activo_usuario = 0) y se cancelan sus suscripciones activas.
        boolean deshabilitado = usuarioJpaService.desactivarUsuario(id);
        if (deshabilitado) {
            SuscripcionDAO suscripcionDAO = new SuscripcionDAO();
            List<Suscripcion> subs = suscripcionDAO.buscarPorUsuarioConSuscripcion(id);
            for (Suscripcion s : subs) {
                if (s.estadoSuscripcion == EstadoSuscripcion.ACTIVA) {
                    suscripcionDAO.cancelarSuscripcion(s.getIdSuscripcion(), "Cuenta deshabilitada");
                }
            }
        }
        return deshabilitado
                ? "{\"mensaje\":\"Usuario deshabilitado\"}"
                : "{\"error\":\"No se pudo deshabilitar\"}";
    }

    public Resultado aprobarDocente(int id) {
        Usuario docente = usuarioJpaService.buscarPorId(id);
        if (docente == null || docente.rolUsuario != Rol.DOCENTE) {
            return new Resultado(409, "{\"error\":\"El usuario no es un docente valido\"}");
        }
        if (!docente.correoVerificadoUsuario) {
            return new Resultado(409, "{\"error\":\"El docente aun no ha verificado su correo\"}");
        }
        boolean ok = new DocenteDAO().aprobarDocente(id);
        return new Resultado(200, ok ? "{\"mensaje\":\"Docente aprobado\"}" : "{\"error\":\"No se pudo aprobar\"}");
    }

    // ---------- Auxiliares ----------

    private boolean emailValido(String email) {
        return email != null && email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    }

    private String escapeJson(String s) {
        return proyectasaber.domain.JsonUtil.escape(s);
    }
}
