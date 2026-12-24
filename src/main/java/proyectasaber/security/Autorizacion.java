package proyectasaber.security;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Collections;
import java.util.Set;
import proyectasaber.repository.jdbc.AutorizacionDAO;
import proyectasaber.repository.jdbc.RolDAO;

/**
 * Reglas centrales de autorizacion. La identidad siempre sale del request
 * inyectado por AuthFilter, nunca de parametros enviados por el cliente.
 */
public final class Autorizacion {

    private static final AutorizacionDAO DAO = new AutorizacionDAO();
    private static final RolDAO ROLES = new RolDAO();

    private Autorizacion() {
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
        return uid != null && ROLES.esColaboradorDeCurso(uid, cursoId);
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
        Integer dueno = DAO.docenteDeCurso(cursoId);
        return uid != null && dueno != null && dueno.equals(uid);
    }

    private static boolean colaboradorEnVersion(Integer uid, int versionId) {
        if (uid == null) return false;
        Integer cursoId = DAO.cursoDeVersion(versionId);
        return cursoId != null && ROLES.esColaboradorDeCurso(uid, cursoId);
    }

    public static boolean duenoVersion(int versionId, HttpServletRequest req) {
        if (admin(req)) return true;
        Integer uid = usuarioId(req);
        Integer dueno = DAO.docenteDeVersion(versionId);
        if (uid != null && dueno != null && dueno.equals(uid)) return true;
        return colaboradorEnVersion(uid, versionId);
    }

    public static boolean duenoModulo(int moduloId, HttpServletRequest req) {
        if (admin(req)) return true;
        Integer uid = usuarioId(req);
        Integer dueno = DAO.docenteDeModulo(moduloId);
        if (uid != null && dueno != null && dueno.equals(uid)) return true;
        Integer versionId = DAO.versionDeModulo(moduloId);
        return colaboradorEnVersion(uid, versionId != null ? versionId : 0);
    }

    public static boolean duenoTema(int temaId, HttpServletRequest req) {
        if (admin(req)) return true;
        Integer uid = usuarioId(req);
        Integer dueno = DAO.docenteDeTema(temaId);
        if (uid != null && dueno != null && dueno.equals(uid)) return true;
        Integer versionId = DAO.versionDeTema(temaId);
        return colaboradorEnVersion(uid, versionId != null ? versionId : 0);
    }

    public static boolean duenoEvaluacion(int evaluacionId, HttpServletRequest req) {
        if (admin(req)) return true;
        Integer uid = usuarioId(req);
        Integer dueno = DAO.docenteDeEvaluacion(evaluacionId);
        if (uid != null && dueno != null && dueno.equals(uid)) return true;
        Integer versionId = DAO.versionDeEvaluacion(evaluacionId);
        return colaboradorEnVersion(uid, versionId != null ? versionId : 0);
    }

    public static boolean duenoPregunta(int preguntaId, HttpServletRequest req) {
        if (admin(req)) return true;
        Integer uid = usuarioId(req);
        Integer dueno = DAO.docenteDePregunta(preguntaId);
        if (uid != null && dueno != null && dueno.equals(uid)) return true;
        Integer versionId = DAO.versionDePregunta(preguntaId);
        return colaboradorEnVersion(uid, versionId != null ? versionId : 0);
    }

    private static boolean userIdEquals(Integer uid, Integer otro) {
        return uid != null && otro != null && uid.equals(otro);
    }

    public static boolean duenoInscripcion(int inscripcionId, HttpServletRequest req) {
        if (admin(req)) return true;
        Integer uid = usuarioId(req);
        Integer dueno = DAO.docenteDeInscripcion(inscripcionId);
        return uid != null && dueno != null && dueno.equals(uid);
    }

    public static boolean esVersionBorrador(int versionId) {
        return "BORRADOR".equals(DAO.estadoVersion(versionId));
    }

    public static boolean esVersionBorrador(Integer versionId) {
        return versionId != null && esVersionBorrador(versionId.intValue());
    }

    public static boolean puedeVerCurso(int cursoId, HttpServletRequest req) {
        if (admin(req) || puedeRevisarCursos(req)) return true;
        if (duenoCurso(cursoId, req)) return true;
        if (esColaboradorDeCurso(cursoId, req)) return true;
        Integer versionAprobada = versionAprobadaDeCurso(cursoId);
        return versionAprobada != null && DAO.cursoActivo(cursoId);
    }

    public static boolean puedeVerVersion(int versionId, HttpServletRequest req) {
        if (admin(req) || puedeRevisarCursos(req)) return true;
        if (duenoVersion(versionId, req)) return true;
        Integer uid = usuarioId(req);
        if (uid == null) return false;
        if (DAO.estudianteEnVersion(uid, versionId)) return true;
        String estado = DAO.estadoVersion(versionId);
        Integer cursoId = DAO.cursoDeVersion(versionId);
        return "APROBADO".equals(estado) && cursoId != null && DAO.cursoActivo(cursoId);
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
        return uid != null && DAO.estudianteEnVersion(uid, versionId);
    }

    public static boolean puedeVerModulo(int moduloId, HttpServletRequest req) {
        Integer versionId = DAO.versionDeModulo(moduloId);
        return versionId != null && puedeVerContenidoVersion(versionId, req);
    }

    public static boolean puedeVerTema(int temaId, HttpServletRequest req) {
        Integer versionId = DAO.versionDeTema(temaId);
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
        Integer versionId = DAO.versionDeEvaluacion(evaluacionId);
        return uid != null && versionId != null && DAO.estudianteEnVersion(uid, versionId);
    }

    public static boolean puedeVerEstudiante(int estudianteId, HttpServletRequest req) {
        Integer uid = usuarioId(req);
        if (uid == null) return false;
        if (uid == estudianteId) return true;
        if (admin(req)) return true;
        if (docente(req)) return DAO.estudianteEnCursoDeDocente(estudianteId, uid);
        return false;
    }

    public static boolean puedeVerInscripcion(int inscripcionId, HttpServletRequest req) {
        Integer uid = usuarioId(req);
        Integer aprendiz = DAO.estudianteDeInscripcion(inscripcionId);
        if (uid == null || aprendiz == null) return false;
        if (uid.equals(aprendiz)) return true;
        if (admin(req)) return true;
        return docente(req) && duenoInscripcion(inscripcionId, req);
    }

    public static boolean puedeEditarInscripcion(int inscripcionId, HttpServletRequest req) {
        Integer uid = usuarioId(req);
        Integer aprendiz = DAO.estudianteDeInscripcion(inscripcionId);
        if (uid == null || aprendiz == null) return false;
        return uid.equals(aprendiz) || admin(req);
    }

    public static boolean versionPerteneceACurso(int versionId, int cursoId) {
        return DAO.versionPerteneceACurso(versionId, cursoId);
    }

    private static Integer versionAprobadaDeCurso(int cursoId) {
        // Se usa el estado de una version aprobada; el detalle exacto lo
        // resuelven los DAO del curso.
        proyectasaber.repository.jdbc.CursoDAO cursoDAO = new proyectasaber.repository.jdbc.CursoDAO();
        proyectasaber.domain.CursoVersion cv = cursoDAO.obtenerVersionAprobadaCurso(cursoId);
        return cv != null ? cv.getIdCursoVersion() : null;
    }
}
