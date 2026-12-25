package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.config.Conexion;
import proyectasaber.domain.PasswordUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Administracion de roles internos (portada de RolesServlet). Solo el
 * administrador global puede asignar/revocar roles y crear usuarios operativos.
 */
@Service
public class RolesService {

    private static final Set<String> ROLES_INTERNOS = new HashSet<>(Arrays.asList(
            "COLABORADOR_ACADEMICO", "EDITOR", "OPERADOR_FINANCIERO",
            "APROBADOR_FINANCIERO", "SOPORTE"));

    private final RolJpaService rolJpaService;
    private final UsuarioJpaService usuarioJpaService;

    public RolesService(RolJpaService rolJpaService, UsuarioJpaService usuarioJpaService) {
        this.rolJpaService = rolJpaService;
        this.usuarioJpaService = usuarioJpaService;
    }

    /** Resultado de una operacion: estado HTTP + cuerpo JSON. */
    public record Resultado(int status, String json) {
    }

    // ---------- Lecturas (GET) ----------

    public String rolesJson() {
        List<RolJpaService.RolInfo> roles = rolJpaService.listarRoles();
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < roles.size(); i++) {
            RolJpaService.RolInfo r = roles.get(i);
            if (i > 0) sb.append(',');
            sb.append("{\"id\":").append(r.idRol)
              .append(",\"codigo\":\"").append(esc(r.codigo))
              .append("\",\"nombre\":\"").append(esc(r.nombre))
              .append("\",\"descripcion\":\"").append(esc(r.descripcion))
              .append("\",\"activo\":").append(r.activo).append('}');
        }
        return sb.append(']').toString();
    }

    public String usuariosJson() {
        List<RolJpaService.UsuarioRoles> usuarios = rolJpaService.listarUsuariosConRoles();
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < usuarios.size(); i++) {
            RolJpaService.UsuarioRoles u = usuarios.get(i);
            if (i > 0) sb.append(',');
            sb.append("{\"id\":").append(u.idUsuario)
              .append(",\"nombre\":\"").append(esc(u.nombre))
              .append("\",\"email\":\"").append(esc(u.email))
              .append("\",\"rolPrincipal\":\"").append(esc(u.rolPrincipal))
              .append("\",\"activo\":").append(u.activo)
              .append(",\"correoVerificado\":").append(u.correoVerificado)
              .append(",\"roles\":[");
            for (int j = 0; j < u.roles.size(); j++) {
                RolJpaService.RolAsignado ra = u.roles.get(j);
                if (j > 0) sb.append(',');
                sb.append("{\"idUsuarioRol\":").append(ra.idUsuarioRol)
                  .append(",\"codigo\":\"").append(esc(ra.codigo))
                  .append("\",\"nombre\":\"").append(esc(ra.nombre))
                  .append("\",\"ambito\":\"").append(esc(ra.ambito))
                  .append("\",\"idAmbito\":").append(ra.idAmbito).append('}');
            }
            sb.append("]}");
        }
        return sb.append(']').toString();
    }

    public String cursosJson() {
        // Lista minima para asignar alcance de colaborador academico.
        StringBuilder sb = new StringBuilder("[");
        String sql = "SELECT c.id_curso, "
                + "COALESCE((SELECT cv.titulo_curso_version FROM curso_version cv "
                + "WHERE cv.id_curso = c.id_curso ORDER BY cv.numero_version_curso_version DESC LIMIT 1),"
                + " CONCAT('Curso ', c.id_curso)) AS titulo FROM curso c ORDER BY c.id_curso";
        try (Connection conn = Conexion.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            boolean primero = true;
            while (rs.next()) {
                if (!primero) sb.append(',');
                primero = false;
                sb.append("{\"id\":").append(rs.getInt(1))
                  .append(",\"titulo\":\"").append(esc(rs.getString(2))).append("\"}");
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        return sb.append(']').toString();
    }

    // ---------- Altas y cambios (POST) ----------

    public Resultado asignar(int idUsuario, String codigoRol, String idCursoParam, Integer asignadoPor) {
        int idRol = rolJpaService.idRolPorCodigo(codigoRol);
        if (idRol <= 0) {
            return new Resultado(400, "{\"error\":\"Rol no valido\"}");
        }
        String ambito = "GLOBAL";
        int idAmbito = 0;
        if ("COLABORADOR_ACADEMICO".equals(codigoRol)) {
            if (idCursoParam == null || !idCursoParam.matches("\\d+")) {
                return new Resultado(400, "{\"error\":\"Selecciona un curso para el colaborador\"}");
            }
            ambito = "CURSO";
            idAmbito = Integer.parseInt(idCursoParam);
        }
        boolean ok = rolJpaService.asignarRol(idUsuario, idRol, ambito, idAmbito, asignadoPor);
        return new Resultado(ok ? 200 : 400, ok
                ? "{\"mensaje\":\"Rol asignado\"}"
                : "{\"error\":\"No se pudo asignar el rol\"}");
    }

    public Resultado revocar(int idUsuarioRol) {
        boolean ok = rolJpaService.revocarRol(idUsuarioRol);
        return new Resultado(ok ? 200 : 400, ok
                ? "{\"mensaje\":\"Rol revocado\"}"
                : "{\"error\":\"No se pudo revocar el rol\"}");
    }

    public Resultado crearUsuario(String nombreParam, String emailParam, String contrasena,
            String rolParam, String idCursoParam) {
        String nombre = limpiar(nombreParam);
        String email = limpiar(emailParam).toLowerCase();
        String rol = limpiar(rolParam);
        if (nombre.isEmpty() || email.isEmpty() || !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            return new Resultado(400, "{\"error\":\"Nombre y correo valido son obligatorios\"}");
        }
        String errorPass = PasswordUtil.validar(contrasena);
        if (errorPass != null) {
            return new Resultado(400, "{\"error\":\"" + esc(errorPass) + "\"}");
        }
        if (!ROLES_INTERNOS.contains(rol)) {
            return new Resultado(400, "{\"error\":\"Rol interno no valido\"}");
        }
        int idCurso = 0;
        if ("COLABORADOR_ACADEMICO".equals(rol)) {
            if (idCursoParam == null || !idCursoParam.matches("\\d+")) {
                return new Resultado(400, "{\"error\":\"Selecciona un curso para el colaborador\"}");
            }
            idCurso = Integer.parseInt(idCursoParam);
        }
        if (usuarioJpaService.buscarPorEmail(email) != null) {
            return new Resultado(409, "{\"error\":\"El correo ya esta registrado\"}");
        }
        boolean ok = rolJpaService.crearUsuarioInterno(nombre, email, PasswordUtil.hashear(contrasena), rol, idCurso);
        return new Resultado(ok ? 200 : 400, ok
                ? "{\"mensaje\":\"Usuario interno creado\"}"
                : "{\"error\":\"No se pudo crear el usuario interno\"}");
    }

    private String limpiar(String s) {
        return s == null ? "" : s.trim();
    }

    private String esc(String s) {
        return proyectasaber.domain.JsonUtil.escape(s);
    }
}
