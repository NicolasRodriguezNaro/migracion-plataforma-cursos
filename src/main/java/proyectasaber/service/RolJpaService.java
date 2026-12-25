package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.config.Conexion;
import proyectasaber.domain.RolSistema;
import proyectasaber.repository.jpa.RolSistemaRepository;
import proyectasaber.util.LogUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * RBAC sobre Spring Data JPA. Conserva la API y semantica de RolDAO,
 * incluyendo el fallback al rol legado y la transaccion JDBC de creacion de
 * usuarios internos.
 */
@Service
public class RolJpaService {

    private static final Logger LOG = Logger.getLogger(RolJpaService.class.getName());

    public static class RolInfo {
        public int idRol;
        public String codigo;
        public String nombre;
        public String descripcion;
        public boolean activo;
    }

    public static class RolAsignado {
        public int idUsuarioRol;
        public String codigo;
        public String nombre;
        public String ambito;
        public int idAmbito;
        public boolean activo;
    }

    public static class UsuarioRoles {
        public int idUsuario;
        public String nombre;
        public String email;
        public String rolPrincipal;
        public boolean activo;
        public boolean correoVerificado;
        public List<RolAsignado> roles = new ArrayList<>();
    }

    private final RolSistemaRepository repository;

    public RolJpaService(RolSistemaRepository repository) {
        this.repository = repository;
    }

    public Set<String> rolesDeUsuario(int idUsuario) {
        Set<String> roles = new LinkedHashSet<>();
        try {
            roles.addAll(repository.listarRolesActivos(idUsuario));
            if (!roles.isEmpty()) return roles;
        } catch (Exception e) {
            LogUtil.error(LOG, "RolJpaService.rolesDeUsuario", e);
        }
        // Compatibilidad solo si el usuario aun no tiene NINGUNA fila RBAC.
        boolean tieneFilas;
        try {
            tieneFilas = repository.contarAsignacionesUsuario(idUsuario) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "RolJpaService.rolesDeUsuarioFilas", e);
            return roles;
        }
        if (tieneFilas) return roles;
        try {
            List<String> legacy = repository.buscarRolLegacy(idUsuario);
            if (!legacy.isEmpty()) {
                String r = legacy.get(0);
                if (r != null && !r.isEmpty()) roles.add(r);
            }
        } catch (Exception e) {
            LogUtil.error(LOG, "RolJpaService.rolesDeUsuarioLegacy", e);
        }
        return roles;
    }

    public Set<String> permisosDeUsuario(int idUsuario) {
        Set<String> permisos = new LinkedHashSet<>();
        try {
            permisos.addAll(repository.listarPermisosActivos(idUsuario));
        } catch (Exception e) {
            LogUtil.error(LOG, "RolJpaService.permisosDeUsuario", e);
        }
        return permisos;
    }

    public boolean tieneRol(int idUsuario, String codigoRol) {
        if (codigoRol == null || codigoRol.isEmpty()) return false;
        return rolesDeUsuario(idUsuario).contains(codigoRol);
    }

    public boolean esColaboradorDeCurso(int idUsuario, int idCurso) {
        if (idUsuario <= 0 || idCurso <= 0) return false;
        try {
            return repository.contarColaboradorDeCurso(idUsuario, idCurso) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "RolJpaService.esColaboradorDeCurso", e);
            return false;
        }
    }

    /** Devuelve los IDs de cursos donde el usuario es colaborador academico activo. */
    public List<Integer> listarCursosAsignados(int idUsuario) {
        try {
            return repository.listarCursosAsignados(idUsuario);
        } catch (Exception e) {
            LogUtil.error(LOG, "RolJpaService.listarCursosAsignados", e);
            return new ArrayList<>();
        }
    }

    public List<RolInfo> listarRoles() {
        List<RolInfo> lista = new ArrayList<>();
        try {
            for (RolSistema r : repository.listarRolesOrdenados()) {
                RolInfo info = new RolInfo();
                info.idRol = r.getIdRol();
                info.codigo = r.codigoRol;
                info.nombre = r.nombreRol;
                info.descripcion = r.descripcionRol;
                info.activo = r.activoRol;
                lista.add(info);
            }
        } catch (Exception e) {
            LogUtil.error(LOG, "RolJpaService.listarRoles", e);
        }
        return lista;
    }

    public int idRolPorCodigo(String codigo) {
        if (codigo == null || codigo.trim().isEmpty()) return 0;
        try {
            Integer id = repository.buscarIdPorCodigo(codigo.trim());
            return id != null ? id : 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "RolJpaService.idRolPorCodigo", e);
            return 0;
        }
    }

    public boolean asignarRol(int idUsuario, int idRol, String ambito, int idAmbito,
            Integer asignadoPor) {
        if (idUsuario <= 0 || idRol <= 0) return false;
        String amb = (ambito == null || ambito.trim().isEmpty()) ? "GLOBAL" : ambito.trim();
        int ambId = "GLOBAL".equals(amb) ? 0 : Math.max(0, idAmbito);
        try {
            int filas = asignadoPor != null
                    ? repository.asignarRolConAsignador(idUsuario, idRol, amb, ambId, asignadoPor)
                    : repository.asignarRolSinAsignador(idUsuario, idRol, amb, ambId);
            return filas > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "RolJpaService.asignarRol", e);
            return false;
        }
    }

    public boolean revocarRol(int idUsuarioRol) {
        try {
            return repository.revocarRol(idUsuarioRol) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "RolJpaService.revocarRol", e);
            return false;
        }
    }

    public List<UsuarioRoles> listarUsuariosConRoles() {
        List<UsuarioRoles> lista = new ArrayList<>();
        try {
            for (Object[] fila : repository.listarUsuariosBase()) {
                UsuarioRoles u = new UsuarioRoles();
                u.idUsuario = entero(fila[0]);
                u.nombre = texto(fila[1]);
                u.email = texto(fila[2]);
                u.rolPrincipal = texto(fila[3]);
                u.activo = booleano(fila[4]);
                u.correoVerificado = booleano(fila[5]);
                lista.add(u);
            }
        } catch (Exception e) {
            LogUtil.error(LOG, "RolJpaService.listarUsuariosConRoles", e);
            return lista;
        }
        try {
            for (UsuarioRoles u : lista) {
                for (Object[] fila : repository.listarRolesAsignadosUsuario(u.idUsuario)) {
                    RolAsignado ra = new RolAsignado();
                    ra.idUsuarioRol = entero(fila[0]);
                    ra.codigo = texto(fila[1]);
                    ra.nombre = texto(fila[2]);
                    ra.ambito = texto(fila[3]);
                    ra.idAmbito = entero(fila[4]);
                    ra.activo = booleano(fila[5]);
                    u.roles.add(ra);
                }
            }
        } catch (Exception e) {
            LogUtil.error(LOG, "RolJpaService.listarRolesUsuarios", e);
        }
        return lista;
    }

    public boolean crearUsuarioInterno(String nombre, String email, String hash,
            String codigoRol, int idCursoColaborador) {
        int idRol = idRolPorCodigo(codigoRol);
        if (idRol <= 0) return false;
        String sql = "INSERT INTO usuario (nombre_usuario, email_usuario, contrasena_hash_usuario, "
                + "activo_usuario, rol_usuario, correo_verificado_usuario, "
                + "token_verificacion_usuario, fecha_expiracion_verificacion_usuario) "
                + "VALUES (?, ?, ?, 1, ?, 1, NULL, NULL)";
        try (Connection conn = Conexion.getConnection()) {
            boolean auto = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                int idUsuario;
                try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, nombre);
                    ps.setString(2, email);
                    ps.setString(3, hash);
                    ps.setString(4, codigoRol);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("Sin id de usuario");
                        idUsuario = keys.getInt(1);
                    }
                }
                String ambito = "COLABORADOR_ACADEMICO".equals(codigoRol) ? "CURSO" : "GLOBAL";
                int ambId = "CURSO".equals(ambito) ? Math.max(0, idCursoColaborador) : 0;
                String sqlRol = "INSERT INTO usuario_rol (id_usuario, id_rol, ambito_usuario_rol, "
                        + "id_ambito_usuario_rol, activo_usuario_rol, fecha_revocacion_usuario_rol) "
                        + "VALUES (?, ?, ?, ?, 1, NULL)";
                try (PreparedStatement ps = conn.prepareStatement(sqlRol)) {
                    ps.setInt(1, idUsuario);
                    ps.setInt(2, idRol);
                    ps.setString(3, ambito);
                    ps.setInt(4, ambId);
                    ps.executeUpdate();
                }
                conn.commit();
                return true;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(auto);
            }
        } catch (SQLException e) {
            LogUtil.error(LOG, "RolJpaService.crearUsuarioInterno", e);
            return false;
        }
    }

    private static int entero(Object o) {
        return o instanceof Number n ? n.intValue() : 0;
    }

    private static String texto(Object o) {
        return o != null ? String.valueOf(o) : null;
    }

    private static boolean booleano(Object o) {
        if (o instanceof Boolean b) return b;
        if (o instanceof Number n) return n.intValue() != 0;
        return false;
    }
}
