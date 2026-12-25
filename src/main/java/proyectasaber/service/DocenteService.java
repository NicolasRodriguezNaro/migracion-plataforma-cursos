package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.config.ConfiguracionBD;
import proyectasaber.config.Conexion;
import proyectasaber.domain.Curso;
import proyectasaber.domain.CursoVersion;
import proyectasaber.domain.Docente;
import proyectasaber.domain.PasswordUtil;
import proyectasaber.domain.ReporteDesempeno;
import proyectasaber.domain.ResultadoOralPendiente;

import java.sql.Connection;
import java.util.List;

/**
 * Logica de negocio del panel docente (portada de DocenteServlet):
 * perfil, reportes, revision de orales, estadisticas y actualizacion de perfil.
 */
@Service
public class DocenteService {

    private final PerfilesJpaService perfilesJpaService;
    private final CursoJpaService cursoJpaService;
    private final CursoVersionService versionService;
    private final ReporteDesempenoService reporteDesempenoService;
    private final ResultadoEvaluacionJpaService resultadoJpaService;
    private final UsuarioJpaService usuarioJpaService;
    private final AutorizacionJpaService autorizacionJpaService;

    public DocenteService(ReporteDesempenoService reporteDesempenoService,
                          CursoJpaService cursoJpaService,
                          CursoVersionService versionService,
                          ResultadoEvaluacionJpaService resultadoJpaService,
                          UsuarioJpaService usuarioJpaService,
                          PerfilesJpaService perfilesJpaService,
                          AutorizacionJpaService autorizacionJpaService) {
        this.reporteDesempenoService = reporteDesempenoService;
        this.cursoJpaService = cursoJpaService;
        this.versionService = versionService;
        this.resultadoJpaService = resultadoJpaService;
        this.usuarioJpaService = usuarioJpaService;
        this.perfilesJpaService = perfilesJpaService;
        this.autorizacionJpaService = autorizacionJpaService;
    }

    /** Resultado de una operacion: estado HTTP + cuerpo JSON. */
    public record Resultado(int status, String json) {
    }

    /** Datos editables del perfil docente. */
    public record DatosPerfil(String nombre, String email, String contrasena,
            String materia, String institucion, String biografia) {
    }

    // ---------- Lecturas (GET) ----------

    public String perfilJson(int id, Integer sesionId, boolean esAdmin) {
        Docente d = perfilesJpaService.buscarDocentePorId(id);
        if (d == null) {
            return "{\"error\":\"Docente no encontrado\"}";
        }
        boolean propio = sesionId != null && sesionId == d.getIdDocente();
        return "{\"id\":" + d.getIdDocente()
            + ",\"nombre\":\"" + escapeJson(d.nombreUsuario) + "\""
            + ",\"email\":\"" + escapeJson(propio || esAdmin ? d.emailUsuario : "") + "\""
            + ",\"rol\":\"DOCENTE\""
            + ",\"materia\":\"" + escapeJson(d.materiaDocente) + "\""
            + ",\"institucion\":\"" + escapeJson(d.institucionDocente) + "\""
            + ",\"biografia\":\"" + escapeJson(d.biografiaDocente) + "\"}";
    }

    public String reportesJson(int docenteId) {
        StringBuilder sb = new StringBuilder("[");
        boolean primero = true;
        for (Curso c : cursoJpaService.listarPorDocente(docenteId)) {
            for (CursoVersion cv : versionService.buscarPorCurso(c.getIdCurso())) {
                for (ReporteDesempeno r : reporteDesempenoService.buscarPorCursoVersion(cv.getIdCursoVersion())) {
                    if (!primero) sb.append(",");
                    sb.append("{\"id\":").append(r.getIdReporteDesempeno())
                      .append(",\"periodo\":\"").append(escapeJson(r.periodoReporteDesempeno)).append("\"")
                      .append(",\"promedio\":").append(r.promedioNotasReporteDesempeno)
                      .append(",\"totalInscripciones\":").append(r.totalInscripcionesReporteDesempeno)
                      .append(",\"fecha\":\"").append(r.fechaGeneracionReporteDesempeno != null ? r.fechaGeneracionReporteDesempeno : "").append("\"")
                      .append(",\"idCursoVersion\":").append(r.idCursoVersion)
                      .append(",\"tituloCurso\":\"").append(escapeJson(cv.tituloCursoVersion)).append("\"")
                      .append(",\"numeroVersion\":").append(cv.numeroVersionCursoVersion).append("}");
                    primero = false;
                }
            }
        }
        return sb.append("]").toString();
    }

    public Integer docenteDeReporte(int idReporte) {
        return autorizacionJpaService.docenteDeReporte(idReporte);
    }

    public String resumenReporteJson(int id) {
        return "{\"resumen\":\"" + escapeJson(reporteDesempenoService.obtenerResumen(id)) + "\"}";
    }

    public String oralesPendientesJson(int docenteId) {
        List<ResultadoOralPendiente> pendientes = resultadoJpaService.listarOralesPendientes(docenteId);
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < pendientes.size(); i++) {
            if (i > 0) sb.append(",");
            ResultadoOralPendiente r = pendientes.get(i);
            sb.append("{\"id\":").append(r.idResultado)
              .append(",\"idEvaluacion\":").append(r.idEvaluacion)
              .append(",\"idInscripcion\":").append(r.idInscripcion)
              .append(",\"notaSugerida\":").append(r.notaSugerida)
              .append(",\"estado\":\"").append(escapeJson(r.estado)).append("\"")
              .append(",\"fecha\":\"").append(escapeJson(r.fecha)).append("\"")
              .append(",\"respuestaTexto\":\"").append(escapeJson(r.respuestaTexto)).append("\"")
              .append(",\"estudiante\":\"").append(escapeJson(r.estudianteNombre)).append("\"")
              .append(",\"email\":\"").append(escapeJson(r.estudianteEmail)).append("\"")
              .append(",\"curso\":\"").append(escapeJson(r.tituloCurso)).append("\"")
              .append(",\"tema\":\"").append(escapeJson(r.tituloTema)).append("\"")
              .append(",\"instrucciones\":\"").append(escapeJson(r.instrucciones)).append("\"")
              .append(",\"umbral\":").append(r.umbral).append("}");
        }
        return sb.append("]").toString();
    }

    public String estadisticasJson(int docenteId) {
        int cursosActivos = cursoJpaService.contarCursosActivos(docenteId);
        int inscritos = cursoJpaService.contarInscritosTotales(docenteId);
        int certificados = cursoJpaService.contarCertificados(docenteId);
        float progreso = cursoJpaService.promedioProgresoInscripciones(docenteId);
        return "{\"cursosActivos\":" + cursosActivos
            + ",\"inscritos\":" + inscritos
            + ",\"certificados\":" + certificados
            + ",\"progreso\":" + (Math.round(progreso * 10) / 10.0f) + "}";
    }

    // ---------- Perfil ----------

    public Resultado actualizarPerfil(int id, boolean esPropia, Integer sesionActualId,
            DatosPerfil datos, String baseUrl) throws Exception {
        Docente d = perfilesJpaService.buscarDocentePorId(id);
        if (d == null) {
            return new Resultado(200, "{\"error\":\"Docente no encontrado\"}");
        }
        String emailOriginal = d.emailUsuario;
        if (datos.nombre() != null && !datos.nombre().isEmpty()) d.nombreUsuario = datos.nombre();
        if (datos.email() != null) d.emailUsuario = datos.email();
        boolean contrasenaCambiada = false;
        if (datos.contrasena() != null && !datos.contrasena().isEmpty()) {
            String errorPass = PasswordUtil.validar(datos.contrasena());
            if (errorPass != null) {
                return new Resultado(200, "{\"error\":\"" + escapeJson(errorPass) + "\"}");
            }
            d.contrasenaHashUsuario = PasswordUtil.hashear(datos.contrasena());
            contrasenaCambiada = true;
        }
        if (datos.materia() != null) d.materiaDocente = datos.materia();
        if (datos.institucion() != null) d.institucionDocente = datos.institucion();
        if (datos.biografia() != null) d.biografiaDocente = datos.biografia();

        int sesionConservar = (esPropia && sesionActualId != null) ? sesionActualId : 0;

        try (Connection conn = Conexion.getConnection()) {
            conn.setAutoCommit(false);
            try {
                PerfilService.Resultado res = PerfilService.actualizar(
                        conn, d, emailOriginal, contrasenaCambiada, sesionConservar, baseUrl, true,
                        usuarioJpaService, perfilesJpaService);
                if (!res.ok()) {
                    conn.rollback();
                    return new Resultado(200, "{\"error\":\"" + escapeJson(res.error) + "\"}");
                }
                conn.commit();
                if (res.emailCambio && ConfiguracionBD.requiereVerificacionCorreo("DOCENTE")) {
                    CorreoService.ResultadoEnvio envio = CorreoService.enviarVerificacionCuenta(
                            res.emailNuevo, d.nombreUsuario, res.enlaceVerificacion);
                    return new Resultado(200, envio.ok
                            ? "{\"mensaje\":\"Perfil actualizado. Verifica tu nuevo correo.\"}"
                            : "{\"mensaje\":\"Perfil actualizado, pero no se pudo enviar el correo de verificacion. Solicita un reenvio.\"}");
                }
                return new Resultado(200, "{\"mensaje\":\"Perfil actualizado\"}");
            } catch (Exception e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    // ---------- Revision de evaluaciones orales ----------

    public boolean perteneceADocente(int resultadoId, int docenteId) {
        return resultadoJpaService.perteneceADocente(resultadoId, docenteId);
    }

    public boolean resolverRevisionOral(int resultadoId, float nota) {
        return resultadoJpaService.resolverRevisionOral(resultadoId, nota);
    }

    private String escapeJson(String s) {
        return proyectasaber.domain.JsonUtil.escape(s);
    }
}
