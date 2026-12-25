package proyectasaber.security;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Collections;
import java.util.Set;
import proyectasaber.service.AutorizacionJpaService;

/**
 * Reglas centrales de autorizacion. La identidad siempre sale del request
 * inyectado por AuthFilter, nunca de parametros enviados por el cliente.
 * Las consultas de propiedad se delegan al servicio JPA configurado al
 * arrancar; si no esta disponible, la autorizacion falla cerrada.
 */
public final class Autorizacion {

    private static volatile AutorizacionJpaService servicio;

    private Autorizacion() {
    }

    public static void configurar(AutorizacionJpaService s) {
        servicio = s;
    }

    private static Integer jpaDocenteDeCurso(int id) {
        AutorizacionJpaService s = servicio;
        return s != null ? s.docenteDeCurso(id) : null;
    }

    private static Integer jpaDocenteDeVersion(int id) {
        AutorizacionJpaService s = servicio;
        return s != null ? s.docenteDeVersion(id) : null;
    }

    private static Integer jpaDocenteDeModulo(int id) {
        AutorizacionJpaService s = servicio;
        return s != null ? s.docenteDeModulo(id) : null;
    }

    private static Integer jpaDocenteDeTema(int id) {
        AutorizacionJpaService s = servicio;
        return s != null ? s.docenteDeTema(id) : null;
    }

    private static Integer jpaDocenteDeEvaluacion(int id) {
        AutorizacionJpaService s = servicio;
        return s != null ? s.docenteDeEvaluacion(id) : null;
    }

    private static Integer jpaDocenteDePregunta(int id) {
        AutorizacionJpaService s = servicio;
        return s != null ? s.docenteDePregunta(id) : null;
    }

    private static Integer jpaDocenteDeInscripcion(int id) {
        AutorizacionJpaService s = servicio;
        return s != null ? s.docenteDeInscripcion(id) : null;
    }

    private static Integer jpaVersionDeModulo(int id) {
        AutorizacionJpaService s = servicio;
        return s != null ? s.versionDeModulo(id) : null;
    }

    private static Integer jpaVersionDeTema(int id) {
        AutorizacionJpaService s = servicio;
        return s != null ? s.versionDeTema(id) : null;
    }

    private static Integer jpaVersionDeEvaluacion(int id) {
        AutorizacionJpaService s = servicio;
        return s != null ? s.versionDeEvaluacion(id) : null;
    }

    private static Integer jpaVersionDePregunta(int id) {
        AutorizacionJpaService s = servicio;
        return s != null ? s.versionDePregunta(id) : null;
    }

    private static Integer jpaCursoDeVersion(int id) {
        AutorizacionJpaService s = servicio;
        return s != null ? s.cursoDeVersion(id) : null;
    }

    private static Integer jpaEstudianteDeInscripcion(int id) {
        AutorizacionJpaService s = servicio;
        return s != null ? s.estudianteDeInscripcion(id) : null;
    }

    private static String jpaEstadoVersion(int id) {
        AutorizacionJpaService s = servicio;
        return s != null ? s.estadoVersion(id) : null;
    }

    private static boolean jpaCursoActivo(int id) {
        AutorizacionJpaService s = servicio;
        return s != null && s.cursoActivo(id);
    }

    private static boolean jpaEstudianteEnVersion(int estudianteId, int versionId) {
        AutorizacionJpaService s = servicio;
        return s != null && s.estudianteEnVersion(estudianteId, versionId);
    }

    private static boolean jpaEstudianteEnCursoDeDocente(int estudianteId, int docenteId) {
        AutorizacionJpaService s = servicio;
        return s != null && s.estudianteEnCursoDeDocente(estudianteId, docenteId);
    }

    private static boolean jpaEsColaboradorDeCurso(int idUsuario, int idCurso) {
        AutorizacionJpaService s = servicio;
        return s != null && s.esColaboradorDeCurso(idUsuario, idCurso);
    }

    private static Integer jpaVersionAprobadaDeCurso(int cursoId) {
        AutorizacionJpaService s = servicio;
        return s != null ? s.versionAprobadaDeCurso(cursoId) : null;
    }

    private static boolean jpaVersionPerteneceACurso(int versionId, int cursoId) {
        AutorizacionJpaService s = servicio;
        return s != null && s.versionPerteneceACurso(versionId, cursoId);
    }

    @SuppressWarnings("unchecked")
    public static Set<String> roles(HttpServletRequest req) {
        Object v = req != null ? req.getAttribute(AuthFilter.ATTR_ROLES) : null;
        if (v instanceof Set) return (Set<String>) v;
        String r = rol(req);
        return r == null || r.isEmpty() ? Collections.<String>emptySet()
                : Collections.singleton(r);
    }

    public static boolean tieneRol(HttpServletRequest req, String codigo) {
        return roles(req).contains(codigo);
    }

    public static boolean tienePermiso(HttpServletRequest req, String codigo) {
        Object v = req != null ? req.getAttribute(AuthFilter.ATTR_PERMISOS) : null;
        if (v instanceof Set) return ((Set<?>) v).contains(codigo);
        return false;
    }

    public static boolean esColaboradorDeCurso(int cursoId, HttpServletRequest req) {
        Integer uid = usuarioId(req);
        return uid != null && jpaEsColaboradorDeCurso(uid, cursoId);
    }

    public static boolean puedeGestionarCurso(int cursoId, HttpServletRequest req) {
        return duenoCurso(cursoId, req) || esColaboradorDeCurso(cursoId, req);
    }

    public static boolean puedeRevisarCursos(HttpServletRequest req) {
        return admin(req) || tieneRol(req, "EDITOR");
    }

    public static Integer usuarioId(HttpServletRequest req) {
        Object v = req.getAttribute(AuthFilter.ATTR_USUARIO_ID);
        return (v instanceof Integer) ? (Integer) v : null;
    }

    public static String rol(HttpServletRequest req) {
        Object v = req.getAttribute(AuthFilter.ATTR_USUARIO_ROL);
        return v != null ? String.valueOf(v) : "";
    }

    public static boolean admin(HttpServletRequest req) {
        return tieneRol(req, "ADMINISTRADOR");
    }

    public static boolean docente(HttpServletRequest req) {
        return tieneRol(req, "DOCENTE");
    }

    public static boolean estudiante(HttpServletRequest req) {
        return tieneRol(req, "ESTUDIANTE");
    }

    public static boolean duenoCurso(int cursoId, HttpServletRequest req) {
        if (admin(req)) return true;
        Integer uid = usuarioId(req);
        Integer dueno = jpaDocenteDeCurso(cursoId);
        return uid != null && dueno != null && dueno.equals(uid);
    }

    private static boolean colaboradorEnVersion(Integer uid, int versionId) {
        if (uid == null) return false;
        Integer cursoId = jpaCursoDeVersion(versionId);
        return cursoId != null && jpaEsColaboradorDeCurso(uid, cursoId);
    }

    public static boolean duenoVersion(int versionId, HttpServletRequest req) {
        if (admin(req)) return true;
        Integer uid = usuarioId(req);
        Integer dueno = jpaDocenteDeVersion(versionId);
        if (uid != null && dueno != null && dueno.equals(uid)) return true;
        return colaboradorEnVersion(uid, versionId);
    }

    public static boolean duenoModulo(int moduloId, HttpServletRequest req) {
        if (admin(req)) return true;
        Integer uid = usuarioId(req);
        Integer dueno = jpaDocenteDeModulo(moduloId);
        if (uid != null && dueno != null && dueno.equals(uid)) return true;
        Integer versionId = jpaVersionDeModulo(moduloId);
        return colaboradorEnVersion(uid, versionId != null ? versionId : 0);
    }

    public static boolean duenoTema(int temaId, HttpServletRequest req) {
        if (admin(req)) return true;
        Integer uid = usuarioId(req);
        Integer dueno = jpaDocenteDeTema(temaId);
        if (uid != null && dueno != null && dueno.equals(uid)) return true;
        Integer versionId = jpaVersionDeTema(temaId);
        return colaboradorEnVersion(uid, versionId != null ? versionId : 0);
    }

    public static boolean duenoEvaluacion(int evaluacionId, HttpServletRequest req) {
        if (admin(req)) return true;
        Integer uid = usuarioId(req);
        Integer dueno = jpaDocenteDeEvaluacion(evaluacionId);
        if (uid != null && dueno != null && dueno.equals(uid)) return true;
        Integer versionId = jpaVersionDeEvaluacion(evaluacionId);
        return colaboradorEnVersion(uid, versionId != null ? versionId : 0);
    }

    public static boolean duenoPregunta(int preguntaId, HttpServletRequest req) {
        if (admin(req)) return true;
        Integer uid = usuarioId(req);
        Integer dueno = jpaDocenteDePregunta(preguntaId);
        if (uid != null && dueno != null && dueno.equals(uid)) return true;
        Integer versionId = jpaVersionDePregunta(preguntaId);
        return colaboradorEnVersion(uid, versionId != null ? versionId : 0);
    }

    private static boolean userIdEquals(Integer uid, Integer otro) {
        return uid != null && otro != null && uid.equals(otro);
    }

    public static boolean duenoInscripcion(int inscripcionId, HttpServletRequest req) {
        if (admin(req)) return true;
        Integer uid = usuarioId(req);
        Integer dueno = jpaDocenteDeInscripcion(inscripcionId);
        return uid != null && dueno != null && dueno.equals(uid);
    }

    public static boolean esVersionBorrador(int versionId) {
        return "BORRADOR".equals(jpaEstadoVersion(versionId));
    }

    public static boolean esVersionBorrador(Integer versionId) {
        return versionId != null && esVersionBorrador(versionId.intValue());
    }

    public static boolean puedeVerCurso(int cursoId, HttpServletRequest req) {
        if (admin(req) || puedeRevisarCursos(req)) return true;
        if (duenoCurso(cursoId, req)) return true;
        if (esColaboradorDeCurso(cursoId, req)) return true;
        Integer versionAprobada = versionAprobadaDeCurso(cursoId);
        return versionAprobada != null && jpaCursoActivo(cursoId);
    }

    public static boolean puedeVerVersion(int versionId, HttpServletRequest req) {
        if (admin(req) || puedeRevisarCursos(req)) return true;
        if (duenoVersion(versionId, req)) return true;
        Integer uid = usuarioId(req);
        if (uid == null) return false;
        if (jpaEstudianteEnVersion(uid, versionId)) return true;
        String estado = jpaEstadoVersion(versionId);
        Integer cursoId = jpaCursoDeVersion(versionId);
        return "APROBADO".equals(estado) && cursoId != null && jpaCursoActivo(cursoId);
    }

    /**
     * El contenido (modulos, temas, recursos) exige estar inscrito, salvo para
     * el docente dueno y el administrador. El catalogo de cursos sigue siendo
     * visible mediante puedeVerCurso().
     */
    public static boolean puedeVerContenidoVersion(int versionId, HttpServletRequest req) {
        if (admin(req) || puedeRevisarCursos(req)) return true;
        if (duenoVersion(versionId, req)) return true;
        Integer uid = usuarioId(req);
        return uid != null && jpaEstudianteEnVersion(uid, versionId);
    }

    public static boolean puedeVerModulo(int moduloId, HttpServletRequest req) {
        Integer versionId = jpaVersionDeModulo(moduloId);
        return versionId != null && puedeVerContenidoVersion(versionId, req);
    }

    public static boolean puedeVerTema(int temaId, HttpServletRequest req) {
        Integer versionId = jpaVersionDeTema(temaId);
        return versionId != null && puedeVerContenidoVersion(versionId, req);
    }

    /**
     * Para presentar una evaluacion se exige estar inscrito en su version.
     * El docente dueno y el admin siempre pueden verla.
     */
    public static boolean puedeVerEvaluacion(int evaluacionId, HttpServletRequest req) {
        if (admin(req) || puedeRevisarCursos(req)) return true;
        if (duenoEvaluacion(evaluacionId, req)) return true;
        Integer uid = usuarioId(req);
        Integer versionId = jpaVersionDeEvaluacion(evaluacionId);
        return uid != null && versionId != null && jpaEstudianteEnVersion(uid, versionId);
    }

    public static boolean puedeVerEstudiante(int estudianteId, HttpServletRequest req) {
        Integer uid = usuarioId(req);
        if (uid == null) return false;
        if (uid == estudianteId) return true;
        if (admin(req)) return true;
        if (docente(req)) return jpaEstudianteEnCursoDeDocente(estudianteId, uid);
        return false;
    }

    public static boolean puedeVerInscripcion(int inscripcionId, HttpServletRequest req) {
        Integer uid = usuarioId(req);
        Integer aprendiz = jpaEstudianteDeInscripcion(inscripcionId);
        if (uid == null || aprendiz == null) return false;
        if (uid.equals(aprendiz)) return true;
        if (admin(req)) return true;
        return docente(req) && duenoInscripcion(inscripcionId, req);
    }

    public static boolean puedeEditarInscripcion(int inscripcionId, HttpServletRequest req) {
        Integer uid = usuarioId(req);
        Integer aprendiz = jpaEstudianteDeInscripcion(inscripcionId);
        if (uid == null || aprendiz == null) return false;
        return uid.equals(aprendiz) || admin(req);
    }

    public static boolean versionPerteneceACurso(int versionId, int cursoId) {
        return jpaVersionPerteneceACurso(versionId, cursoId);
    }

    private static Integer versionAprobadaDeCurso(int cursoId) {
        return jpaVersionAprobadaDeCurso(cursoId);
    }
}
