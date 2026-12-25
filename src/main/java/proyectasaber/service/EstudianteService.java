package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.config.ConfiguracionBD;
import proyectasaber.config.Conexion;
import proyectasaber.domain.CursoVersion;
import proyectasaber.domain.Estudiante;
import proyectasaber.domain.Inscripcion;
import proyectasaber.domain.PasswordUtil;
import proyectasaber.domain.ResultadoEvaluacion;
import proyectasaber.domain.RetroalimentacionCurso;
import proyectasaber.domain.Usuario;
import proyectasaber.repository.jpa.RetroalimentacionCursoRepository;
import proyectasaber.repository.jpa.ServicioEvaluacionIARepository;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;

/**
 * Logica de negocio de la vista estudiante (portada de EstudianteServlet):
 * perfil, retroalimentacion del curso y actualizacion de perfil.
 */
@Service
public class EstudianteService {

    private final PerfilesJpaService perfilesJpaService;
    private final UsuarioJpaService usuarioJpaService;
    private final CursoVersionService cursoVersionService;
    private final InscripcionJpaService inscripcionJpaService;
    private final ResultadoEvaluacionJpaService resultadoJpaService;
    private final RetroalimentacionCursoRepository retroalimentacionRepository;
    private final ServicioEvaluacionIARepository servicioEvaluacionIARepository;
    private final ServicioEvaluacionIA servicioIA;

    public EstudianteService(RetroalimentacionCursoRepository retroalimentacionRepository,
                             ServicioEvaluacionIARepository servicioEvaluacionIARepository,
                             ServicioEvaluacionIA servicioIA,
                             CursoVersionService cursoVersionService,
                             InscripcionJpaService inscripcionJpaService,
                             ResultadoEvaluacionJpaService resultadoJpaService,
                             UsuarioJpaService usuarioJpaService,
                             PerfilesJpaService perfilesJpaService) {
        this.retroalimentacionRepository = retroalimentacionRepository;
        this.servicioEvaluacionIARepository = servicioEvaluacionIARepository;
        this.servicioIA = servicioIA;
        this.cursoVersionService = cursoVersionService;
        this.inscripcionJpaService = inscripcionJpaService;
        this.resultadoJpaService = resultadoJpaService;
        this.usuarioJpaService = usuarioJpaService;
        this.perfilesJpaService = perfilesJpaService;
    }

    /** Resultado de una operacion: estado HTTP + cuerpo JSON. */
    public record Resultado(int status, String json) {
    }

    /** Datos editables del perfil estudiante. */
    public record DatosPerfil(String nombre, String email, String contrasena,
            String grado, String institucion) {
    }

    // ---------- Lecturas (GET) ----------

    public String perfilJson(int id, Integer sesionId, boolean esAdmin) {
        Estudiante e = perfilesJpaService.buscarEstudiantePorId(id);
        if (e == null) {
            return "{\"error\":\"Estudiante no encontrado\"}";
        }
        boolean propio = sesionId != null && sesionId == id;
        return "{\"id\":" + e.getIdEstudiante()
            + ",\"nombre\":\"" + escapeJson(e.nombreUsuario) + "\""
            + ",\"email\":\"" + escapeJson(propio || esAdmin ? e.emailUsuario : "") + "\""
            + ",\"rol\":\"ESTUDIANTE\""
            + ",\"grado\":\"" + escapeJson(e.gradoEstudiante) + "\""
            + ",\"institucion\":\"" + escapeJson(e.institucionEstudiante) + "\"}";
    }

    public String retroalimentacionJson(int inscripcionId) {
        RetroalimentacionCurso r = retroalimentacionRepository.findByIdInscripcion(inscripcionId).orElse(null);
        return r == null ? "{\"vacia\":true}" : toJsonRetro(r);
    }

    // ---------- Perfil ----------

    public Resultado actualizarPerfil(int id, boolean esPropia, Integer sesionActualId,
            DatosPerfil datos, String baseUrl) throws Exception {
        Estudiante e = perfilesJpaService.buscarEstudiantePorId(id);
        if (e == null) {
            return new Resultado(200, "{\"error\":\"Estudiante no encontrado\"}");
        }
        String emailOriginal = e.emailUsuario;
        if (datos.nombre() != null && !datos.nombre().isEmpty()) e.nombreUsuario = datos.nombre();
        if (datos.email() != null) e.emailUsuario = datos.email();
        boolean contrasenaCambiada = false;
        if (datos.contrasena() != null && !datos.contrasena().isEmpty()) {
            String errorPass = PasswordUtil.validar(datos.contrasena());
            if (errorPass != null) {
                return new Resultado(200, "{\"error\":\"" + escapeJson(errorPass) + "\"}");
            }
            e.contrasenaHashUsuario = PasswordUtil.hashear(datos.contrasena());
            contrasenaCambiada = true;
        }
        if (datos.grado() != null) e.gradoEstudiante = datos.grado();
        if (datos.institucion() != null) e.institucionEstudiante = datos.institucion();

        int sesionConservar = (esPropia && sesionActualId != null) ? sesionActualId : 0;

        try (Connection conn = Conexion.getConnection()) {
            conn.setAutoCommit(false);
            try {
                PerfilService.Resultado res = PerfilService.actualizar(
                        conn, e, emailOriginal, contrasenaCambiada, sesionConservar, baseUrl, true,
                        usuarioJpaService, perfilesJpaService);
                if (!res.ok()) {
                    conn.rollback();
                    return new Resultado(200, "{\"error\":\"" + escapeJson(res.error) + "\"}");
                }
                conn.commit();
                if (res.emailCambio && ConfiguracionBD.requiereVerificacionCorreo("ESTUDIANTE")) {
                    CorreoService.ResultadoEnvio envio = CorreoService.enviarVerificacionCuenta(
                            res.emailNuevo, e.nombreUsuario, res.enlaceVerificacion);
                    return new Resultado(200, envio.ok
                            ? "{\"mensaje\":\"Perfil actualizado. Verifica tu nuevo correo.\"}"
                            : "{\"mensaje\":\"Perfil actualizado, pero no se pudo enviar el correo de verificacion. Solicita un reenvio.\"}");
                }
                return new Resultado(200, "{\"mensaje\":\"Perfil actualizado\"}");
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    // ---------- Retroalimentacion ----------

    public String generarRetroalimentacion(int inscripcionId) {
        RetroalimentacionCurso existente = retroalimentacionRepository.findByIdInscripcion(inscripcionId).orElse(null);
        if (existente != null) {
            return toJsonRetro(existente);
        }

        Inscripcion ins = inscripcionJpaService.buscarPorId(inscripcionId);
        if (ins == null) {
            return "{\"error\":\"Inscripcion no encontrada\"}";
        }

        List<ResultadoEvaluacion> resultados = resultadoJpaService.buscarPorInscripcion(inscripcionId);
        List<Float> notas = new ArrayList<>();
        for (ResultadoEvaluacion r : resultados) {
            notas.add(r.notaResultadoEvaluacion);
        }

        List<Integer> servicios = servicioEvaluacionIARepository.listarIds();

        // Contexto del curso y del estudiante para la retroalimentacion con IA.
        String contexto = "";
        try {
            CursoVersion cv = cursoVersionService.buscarPorId(ins.idCursoVersion);
            Usuario u = usuarioJpaService.buscarPorId(ins.idAprendiz);
            StringBuilder ctx = new StringBuilder();
            if (cv != null) {
                ctx.append("Curso: ").append(cv.tituloCursoVersion);
                if (cv.descripcionCursoVersion != null && !cv.descripcionCursoVersion.trim().isEmpty()) {
                    ctx.append(". Descripcion: ").append(cv.descripcionCursoVersion);
                }
                ctx.append(". Nivel: ").append(cv.nivelDificultadCursoVersion);
            }
            if (u != null) ctx.append(". Estudiante: ").append(u.nombreUsuario);
            contexto = ctx.toString();
        } catch (Exception ex) { }

        float promedio = 0f;
        for (Float n : notas) promedio += n;
        promedio = notas.isEmpty() ? 0f : promedio / notas.size();

        RetroalimentacionCurso r = new RetroalimentacionCurso();
        r.fechaGeneracionRetroalimentacionCurso = new java.util.Date();

        // Primero intenta con el modelo de texto (Gemini); si no hay API key o falla,
        // usa el texto por reglas de siempre para no romper la funcionalidad.
        ServicioEvaluacionIA.RetroalimentacionIA ia = servicioIA.generarRetroalimentacionCursoIA(contexto, notas);
        if (ia != null) {
            r.fortalezasRetroalimentacionCurso = (ia.fortalezas != null && !ia.fortalezas.trim().isEmpty())
                    ? ia.fortalezas : "Completaste las actividades del curso.";
            r.oportunidadesMejoraRetroalimentacionCurso = (ia.oportunidades != null && !ia.oportunidades.trim().isEmpty())
                    ? ia.oportunidades : "Continua practicando los temas del curso.";
            r.recomendacionesRetroalimentacionCurso = (ia.recomendaciones != null && !ia.recomendaciones.trim().isEmpty())
                    ? ia.recomendaciones : "Repasa el material y vuelve a intentar las evaluaciones.";
        } else {
            String resumen = servicioIA.generarRetroalimentacionServicioEvaluacionIA(notas);
            r.fortalezasRetroalimentacionCurso = promedio >= 80
                ? "Excelente dominio del contenido del curso."
                : promedio >= 60
                    ? "Buen desempeno general en las evaluaciones."
                    : "Completaste las actividades del curso.";
            r.oportunidadesMejoraRetroalimentacionCurso = promedio >= 80
                ? "Pocas areas de mejora identificadas; continua asi."
                : "Reforzar los temas donde obtuviste menor puntaje.";
            r.recomendacionesRetroalimentacionCurso = resumen;
        }
        r.idInscripcion = inscripcionId;
        r.idServicioEvaluacionIA = servicios.isEmpty() ? null : servicios.get(0);

        try {
            r = retroalimentacionRepository.save(r);
        } catch (Exception ex) {
            System.err.println("No se pudo guardar retroalimentacion: " + ex.getMessage());
            return "{\"error\":\"No se pudo generar\"}";
        }
        return toJsonRetro(r);
    }

    private String toJsonRetro(RetroalimentacionCurso r) {
        return "{\"id\":" + r.getIdRetroalimentacionCurso()
            + ",\"fortalezas\":\"" + escapeJson(r.fortalezasRetroalimentacionCurso) + "\""
            + ",\"oportunidadesMejora\":\"" + escapeJson(r.oportunidadesMejoraRetroalimentacionCurso) + "\""
            + ",\"recomendaciones\":\"" + escapeJson(r.recomendacionesRetroalimentacionCurso) + "\"}";
    }

    private String escapeJson(String s) {
        return proyectasaber.domain.JsonUtil.escape(s);
    }
}
