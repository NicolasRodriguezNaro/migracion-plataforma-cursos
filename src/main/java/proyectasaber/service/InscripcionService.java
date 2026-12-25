package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.domain.Curso;
import proyectasaber.domain.CursoVersion;
import proyectasaber.domain.Inscripcion;
import proyectasaber.domain.Usuario;
import proyectasaber.domain.enums.EstadoCursoVersion;
import proyectasaber.repository.jpa.CertificadoRepository;
import proyectasaber.repository.jpa.RetroalimentacionCursoRepository;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.List;

/**
 * Logica de negocio de inscripciones (portada de InscripcionServlet):
 * alta, progreso, completado de temas, finalizacion y baja.
 */
@Service
public class InscripcionService {

    private final InscripcionJpaService inscripcionJpaService;
    private final CursoVersionService versionService;
    private final CertificadoRepository certificadoRepository;
    private final UsuarioJpaService usuarioJpaService;
    private final CursoJpaService cursoJpaService;
    private final ResultadoEvaluacionJpaService resultadoJpaService;
    private final RetroalimentacionCursoRepository retroalimentacionRepository;
    private final SesionEvaluacionOralJpaService sesionOralJpaService;

    public InscripcionService(RetroalimentacionCursoRepository retroalimentacionRepository,
                              CertificadoRepository certificadoRepository,
                              CursoJpaService cursoJpaService,
                              CursoVersionService versionService,
                              InscripcionJpaService inscripcionJpaService,
                              ResultadoEvaluacionJpaService resultadoJpaService,
                              UsuarioJpaService usuarioJpaService,
                              SesionEvaluacionOralJpaService sesionOralJpaService) {
        this.retroalimentacionRepository = retroalimentacionRepository;
        this.certificadoRepository = certificadoRepository;
        this.cursoJpaService = cursoJpaService;
        this.versionService = versionService;
        this.inscripcionJpaService = inscripcionJpaService;
        this.resultadoJpaService = resultadoJpaService;
        this.usuarioJpaService = usuarioJpaService;
        this.sesionOralJpaService = sesionOralJpaService;
    }

    /** Resultado de una operacion: estado HTTP + cuerpo JSON. */
    public record Resultado(int status, String json) {
    }

    // ---------- Lecturas (GET) ----------

    public String statsJson(int estudianteId) {
        List<Inscripcion> inscripciones = inscripcionJpaService.buscarPorAprendiz(estudianteId);
        float totalProgreso = 0f;
        for (Inscripcion ins : inscripciones) totalProgreso += ins.progresoPorcentajeInscripcion;
        float promedio = inscripciones.isEmpty() ? 0f : totalProgreso / inscripciones.size();
        int certificados = certificadoRepository.buscarPorAprendiz(estudianteId).size();
        return "{\"inscripciones\":" + inscripciones.size()
                + ",\"progreso\":" + (Math.round(promedio * 10) / 10.0f)
                + ",\"certificados\":" + certificados + "}";
    }

    public String temasCompletadosJson(int idInscripcion) {
        Inscripcion ins = inscripcionJpaService.buscarPorId(idInscripcion);
        if (ins == null) {
            return "{\"error\":\"Inscripcion no encontrada\"}";
        }
        return "{\"temasCompletados\":" + ins.temasCompletadosInscripcion
                + ",\"progreso\":" + ins.progresoPorcentajeInscripcion + "}";
    }

    public String existeInscripcionJson(int estudianteId, int cursoVersionId) {
        Inscripcion ins = inscripcionJpaService.buscarPorAprendizYCursoVersion(estudianteId, cursoVersionId);
        if (ins != null) {
            return "{\"existe\":true,\"id\":" + ins.getIdInscripcion()
                    + ",\"progreso\":" + ins.progresoPorcentajeInscripcion
                    + ",\"temasCompletados\":" + ins.temasCompletadosInscripcion + "}";
        }
        return "{\"existe\":false}";
    }

    public String inscritosPorVersionJson(int versionId) {
        List<Inscripcion> lista = inscripcionJpaService.buscarPorCursoVersion(versionId);
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < lista.size(); i++) {
            Inscripcion ins = lista.get(i);
            Usuario u = usuarioJpaService.buscarPorId(ins.idAprendiz);
            sb.append("{\"id\":").append(ins.getIdInscripcion())
              .append(",\"fecha\":\"").append(ins.fechaInscripcion).append("\"")
              .append(",\"progreso\":").append(ins.progresoPorcentajeInscripcion)
              .append(",\"temasCompletados\":").append(ins.temasCompletadosInscripcion)
              .append(",\"estado\":\"").append(ins.estadoInscripcion != null ? ins.estadoInscripcion.name() : "").append("\"")
              .append(",\"idEstudiante\":").append(ins.idAprendiz)
              .append(",\"nombreEstudiante\":\"").append(u != null ? escapeJson(u.nombreUsuario) : "").append("\"")
              .append(",\"emailEstudiante\":\"").append(u != null ? escapeJson(u.emailUsuario) : "").append("\"")
              .append(",\"idCursoVersion\":").append(ins.idCursoVersion).append("}");
            if (i < lista.size() - 1) sb.append(",");
        }
        return sb.append("]").toString();
    }

    public String inscripcionesPorAprendizJson(int estudianteId) {
        List<Inscripcion> lista = inscripcionJpaService.buscarPorAprendiz(estudianteId);
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < lista.size(); i++) {
            Inscripcion ins = lista.get(i);
            CursoVersion cv = versionService.buscarPorId(ins.idCursoVersion);
            sb.append("{\"id\":").append(ins.getIdInscripcion())
              .append(",\"fecha\":\"").append(ins.fechaInscripcion).append("\"")
              .append(",\"progreso\":").append(ins.progresoPorcentajeInscripcion)
              .append(",\"temasCompletados\":").append(ins.temasCompletadosInscripcion)
              .append(",\"estado\":\"").append(ins.estadoInscripcion != null ? ins.estadoInscripcion.name() : "").append("\"")
              .append(",\"idCursoVersion\":").append(ins.idCursoVersion);
            if (cv != null) {
                sb.append(",\"idCurso\":").append(cv.idCurso)
                  .append(",\"tituloCurso\":\"").append(escapeJson(cv.tituloCursoVersion)).append("\"")
                  .append(",\"descripcionCurso\":\"").append(escapeJson(cv.descripcionCursoVersion)).append("\"")
                  .append(",\"nivelCurso\":\"").append(cv.nivelDificultadCursoVersion != null ? cv.nivelDificultadCursoVersion : "Basico").append("\"");
                Curso curso = cursoJpaService.buscarPorId(cv.idCurso);
                if (curso != null && curso.fechaCreacionCurso != null) {
                    sb.append(",\"fechaCreacion\":\"")
                      .append(new SimpleDateFormat("yyyy-MM-dd").format(curso.fechaCreacionCurso)).append("\"");
                }
            }
            sb.append("}");
            if (i < lista.size() - 1) sb.append(",");
        }
        return sb.append("]").toString();
    }

    // ---------- Altas y cambios (POST) ----------

    public Resultado inscribir(int estudianteId, int cursoVersionId) {
        // Solo se puede inscribir a versiones APROBADAS de cursos activos.
        CursoVersion cv = versionService.buscarPorId(cursoVersionId);
        if (cv == null || cv.estadoCursoVersion != EstadoCursoVersion.APROBADO) {
            return new Resultado(200, "{\"error\":\"El curso no esta disponible para inscripcion\"}");
        }
        Curso cursoInsc = cursoJpaService.buscarPorId(cv.idCurso);
        if (cursoInsc != null && !cursoInsc.activoCurso) {
            return new Resultado(200, "{\"error\":\"El curso no esta activo\"}");
        }
        if (cursoInsc != null && cursoInsc.precioCurso != null
                && cursoInsc.precioCurso.compareTo(BigDecimal.ZERO) > 0) {
            return new Resultado(409,
                    "{\"error\":\"Este curso es de pago. Debes comprarlo con Wompi para inscribirte.\"}");
        }

        Inscripcion existente = inscripcionJpaService.buscarPorAprendizYCursoVersion(estudianteId, cursoVersionId);
        if (existente != null) {
            return new Resultado(200, "{\"error\":\"Ya esta inscrito en este curso\"}");
        }
        boolean ok = inscripcionJpaService.crearInscripcion(estudianteId, cursoVersionId);
        if (ok) {
            Inscripcion creada = inscripcionJpaService.buscarPorAprendizYCursoVersion(estudianteId, cursoVersionId);
            return new Resultado(200, "{\"mensaje\":\"Inscrito correctamente\",\"id\":"
                    + (creada != null ? creada.getIdInscripcion() : 0) + "}");
        }
        return new Resultado(200, "{\"error\":\"No se pudo inscribir\"}");
    }

    public Resultado actualizarProgreso(int idInscripcion) {
        // El progreso siempre se recalcula en el servidor.
        float progreso = inscripcionJpaService.recalcularProgresoInscripcion(idInscripcion);
        return new Resultado(200, "{\"mensaje\":\"Progreso actualizado\",\"progreso\":" + progreso + "}");
    }

    public Resultado completarTema(int idInscripcion, int idTema) {
        // El tema debe pertenecer a la version de la inscripcion.
        Inscripcion ins = inscripcionJpaService.buscarPorId(idInscripcion);
        if (ins == null || !inscripcionJpaService.temaPerteneceAInscripcion(idInscripcion, idTema)) {
            return new Resultado(403, "{\"error\":\"El tema no pertenece a tu curso\"}");
        }
        if (!inscripcionJpaService.marcarTemaCompletado(idInscripcion, idTema)) {
            return new Resultado(400, "{\"error\":\"No se pudo completar el tema\"}");
        }
        inscripcionJpaService.recalcularProgresoInscripcion(idInscripcion);
        Inscripcion actualizada = inscripcionJpaService.buscarPorId(idInscripcion);
        if (actualizada == null) {
            return new Resultado(200, "{\"error\":\"No se pudo completar el tema\"}");
        }
        return new Resultado(200, "{\"mensaje\":\"Tema completado\","
                + "\"temasCompletados\":" + actualizada.temasCompletadosInscripcion
                + ",\"progreso\":" + actualizada.progresoPorcentajeInscripcion + "}");
    }

    public Resultado finalizar(int idInscripcion) {
        // Recalcula en el servidor antes de confiar en el progreso.
        inscripcionJpaService.recalcularProgresoInscripcion(idInscripcion);
        Inscripcion ins = inscripcionJpaService.buscarPorId(idInscripcion);
        if (ins == null) {
            return new Resultado(200, "{\"error\":\"Inscripcion no encontrada\"}");
        }
        if (!inscripcionJpaService.estaCursoCompletado(idInscripcion)) {
            return new Resultado(200, "{\"error\":\"Aun no completas todos los temas del curso\"}");
        }
        boolean ok = inscripcionJpaService.finalizarInscripcion(idInscripcion);
        return new Resultado(200, ok
                ? "{\"mensaje\":\"Inscripcion finalizada\"}"
                : "{\"error\":\"No se pudo finalizar\"}");
    }

    // ---------- Baja ----------

    public Resultado eliminar(int idInscripcion) {
        boolean tieneHistorial = certificadoRepository.findFirstByIdInscripcion(idInscripcion).isPresent()
                || !resultadoJpaService.buscarPorInscripcion(idInscripcion).isEmpty()
                || retroalimentacionRepository.findByIdInscripcion(idInscripcion).isPresent()
                || !sesionOralJpaService.buscarPorInscripcion(idInscripcion).isEmpty();
        if (tieneHistorial) {
            return new Resultado(409,
                    "{\"error\":\"No se puede eliminar: la inscripcion tiene historial academico\"}");
        }
        boolean ok = inscripcionJpaService.eliminarInscripcion(idInscripcion);
        return new Resultado(200, ok
                ? "{\"mensaje\":\"Inscripcion eliminada\"}"
                : "{\"error\":\"No se pudo eliminar\"}");
    }

    private String escapeJson(String s) {
        return proyectasaber.domain.JsonUtil.escape(s);
    }
}
