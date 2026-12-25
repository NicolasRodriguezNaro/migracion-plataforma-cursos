package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.domain.Certificado;
import proyectasaber.domain.CertificadoPdfGenerator;
import proyectasaber.domain.CursoVersion;
import proyectasaber.domain.Inscripcion;
import proyectasaber.domain.Usuario;
import proyectasaber.repository.jpa.CertificadoRepository;

import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Certificados: verificacion publica, listado, emision y generacion del PDF.
 * Portado de CertificadoServlet.
 */
@Service
public class CertificadoService {

    private final CertificadoRepository certificadoRepository;
    private final InscripcionJpaService inscripcionJpaService;
    private final UsuarioJpaService usuarioJpaService;
    private final CursoVersionService cursoVersionService;

    public CertificadoService(CertificadoRepository certificadoRepository,
                              CursoVersionService cursoVersionService,
                              InscripcionJpaService inscripcionJpaService,
                              UsuarioJpaService usuarioJpaService) {
        this.certificadoRepository = certificadoRepository;
        this.cursoVersionService = cursoVersionService;
        this.inscripcionJpaService = inscripcionJpaService;
        this.usuarioJpaService = usuarioJpaService;
    }

    /** Resultado JSON: estado HTTP + cuerpo. */
    public record Resultado(int status, String json) {
    }

    /** Resultado de generar el PDF: pdf != null si se genero correctamente. */
    public record ResultadoPdf(int status, String errorJson, byte[] pdf) {
    }

    public String verificarJson(String codigo) {
        Certificado c = certificadoRepository
                .findByCodigoVerificacionCertificado(codigo).orElse(null);
        if (c == null) {
            return "{\"valido\":false}";
        }
        Inscripcion ins = inscripcionJpaService.buscarPorId(c.idInscripcion);
        int idEst = ins != null ? ins.idAprendiz : 0;
        return "{\"valido\":true"
                + ",\"codigo\":\"" + escapeJson(c.codigoVerificacionCertificado) + "\""
                + ",\"idInscripcion\":" + c.idInscripcion
                + ",\"idCursoVersion\":" + c.idCursoVersion
                + ",\"idEstudiante\":" + idEst
                + ",\"nombreEstudiante\":\"" + escapeJson(idEst > 0 ? nombreDeUsuario(idEst) : "") + "\""
                + ",\"tituloCurso\":\"" + escapeJson(c.tituloCursoSnapshotCertificado) + "\""
                + ",\"fecha\":\"" + c.fechaEmisionCertificado + "\"}";
    }

    public String misCertificadosJson(int estudianteId) {
        List<Certificado> lista = certificadoRepository.buscarPorAprendiz(estudianteId);
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < lista.size(); i++) {
            Certificado c = lista.get(i);
            sb.append("{\"id\":").append(c.getIdCertificado())
              .append(",\"codigo\":\"").append(escapeJson(c.codigoVerificacionCertificado)).append("\"")
              .append(",\"firma\":\"").append(escapeJson(c.firmaDigitalCertificado)).append("\"")
              .append(",\"fecha\":\"").append(c.fechaEmisionCertificado).append("\"")
              .append(",\"idInscripcion\":").append(c.idInscripcion)
              .append(",\"idCursoVersion\":").append(c.idCursoVersion)
              .append(",\"tituloCurso\":\"").append(escapeJson(c.tituloCursoSnapshotCertificado)).append("\"}");
            if (i < lista.size() - 1) sb.append(",");
        }
        return sb.append("]").toString();
    }

    /** Genera el PDF del certificado de un estudiante en una version de curso. */
    public ResultadoPdf generarPdf(int estudianteId, int cursoVersionId, String baseUrl) {
        Inscripcion ins = inscripcionJpaService.buscarPorAprendizYCursoVersion(estudianteId, cursoVersionId);
        if (ins == null) {
            return new ResultadoPdf(200, "{\"error\":\"No existe inscripcion para este curso\"}", null);
        }
        Certificado cert = certificadoRepository
                .findFirstByIdInscripcion(ins.getIdInscripcion()).orElse(null);
        if (cert == null) {
            return new ResultadoPdf(200, "{\"error\":\"No existe certificado. Generelo primero.\"}", null);
        }
        byte[] pdf = CertificadoPdfGenerator.generarCertificado(
                nombreDeUsuario(estudianteId),
                cert.tituloCursoSnapshotCertificado,
                cert.fechaEmisionCertificado,
                cert.codigoVerificacionCertificado,
                cert.firmaDigitalCertificado,
                baseUrl);
        if (pdf == null) {
            return new ResultadoPdf(200, "{\"error\":\"Error al generar PDF\"}", null);
        }
        return new ResultadoPdf(200, null, pdf);
    }

    /** Emite el certificado si el curso esta realmente completado. */
    public Resultado generar(int estudianteId, int cursoVersionId) {
        Inscripcion ins = inscripcionJpaService.buscarPorAprendizYCursoVersion(estudianteId, cursoVersionId);
        if (ins == null) {
            return new Resultado(200, "{\"error\":\"El estudiante no esta inscrito en este curso\"}");
        }

        // El certificado solo se emite con el curso realmente completado
        // (todos los temas de la version, no solo un campo almacenado).
        inscripcionJpaService.recalcularProgresoInscripcion(ins.getIdInscripcion());
        ins = inscripcionJpaService.buscarPorId(ins.getIdInscripcion());
        if (ins == null || !inscripcionJpaService.puedeCertificarseInscripcion(ins.getIdInscripcion())) {
            return new Resultado(200,
                    "{\"error\":\"Aun no completas el curso. El certificado se emite al llegar al 100% del progreso\"}");
        }

        Certificado existente = certificadoRepository
                .findFirstByIdInscripcion(ins.getIdInscripcion()).orElse(null);
        if (existente != null) {
            return new Resultado(200, "{\"mensaje\":\"Certificado ya existe\",\"id\":"
                    + existente.getIdCertificado() + ",\"codigo\":\""
                    + escapeJson(existente.codigoVerificacionCertificado) + "\"}");
        }

        Certificado cert = emitirCertificado(ins.getIdInscripcion());
        if (cert != null) {
            return new Resultado(200, "{\"mensaje\":\"Certificado generado\",\"id\":"
                    + cert.getIdCertificado() + ",\"codigo\":\""
                    + escapeJson(cert.codigoVerificacionCertificado) + "\"}");
        }
        return new Resultado(200, "{\"error\":\"No se pudo generar certificado\"}");
    }

    /** Equivalente a CertificadoDAO.emitirCertificado usando el repositorio JPA. */
    private Certificado emitirCertificado(int idInscripcion) {
        try {
            Inscripcion ins = inscripcionJpaService.buscarPorId(idInscripcion);
            if (ins == null) return null;
            Optional<Certificado> existente =
                    certificadoRepository.findFirstByIdInscripcion(idInscripcion);
            if (existente.isPresent()) return existente.get();

            CursoVersion cv = cursoVersionService.buscarPorId(ins.idCursoVersion);
            if (cv == null) return null;

            Certificado c = new Certificado();
            c.codigoVerificacionCertificado =
                    "CERT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            c.fechaEmisionCertificado = new Date();
            c.firmaDigitalCertificado = "FIRMA-" + System.currentTimeMillis();
            c.tituloCursoSnapshotCertificado = cv.tituloCursoVersion;
            c.descripcionCursoSnapshotCertificado = cv.descripcionCursoVersion;
            c.numeroVersionCursoCertificado = cv.numeroVersionCursoVersion;
            c.idInscripcion = idInscripcion;
            c.idCursoVersion = cv.getIdCursoVersion();
            return certificadoRepository.save(c);
        } catch (Exception e) {
            System.err.println("No se pudo emitir certificado: " + e.getMessage());
            return null;
        }
    }

    private String nombreDeUsuario(int idUsuario) {
        Usuario u = usuarioJpaService.buscarPorId(idUsuario);
        if (u != null && u.nombreUsuario != null && !u.nombreUsuario.trim().isEmpty()) {
            return u.nombreUsuario.trim();
        }
        return String.valueOf(idUsuario);
    }

    private String escapeJson(String s) {
        return proyectasaber.domain.JsonUtil.escape(s);
    }
}
