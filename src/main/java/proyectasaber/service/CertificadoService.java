package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.domain.Certificado;
import proyectasaber.domain.CertificadoPdfGenerator;
import proyectasaber.domain.Inscripcion;
import proyectasaber.domain.Usuario;
import proyectasaber.repository.jdbc.CertificadoDAO;
import proyectasaber.repository.jdbc.InscripcionDAO;
import proyectasaber.repository.jdbc.UsuarioDAO;

import java.util.List;

/**
 * Certificados: verificacion publica, listado, emision y generacion del PDF.
 * Portado de CertificadoServlet.
 */
@Service
public class CertificadoService {

    private final CertificadoDAO certificadoDAO = new CertificadoDAO();
    private final InscripcionDAO inscripcionDAO = new InscripcionDAO();
    private final UsuarioDAO usuarioDAO = new UsuarioDAO();

    /** Resultado JSON: estado HTTP + cuerpo. */
    public record Resultado(int status, String json) {
    }

    /** Resultado de generar el PDF: pdf != null si se genero correctamente. */
    public record ResultadoPdf(int status, String errorJson, byte[] pdf) {
    }

    public String verificarJson(String codigo) {
        Certificado c = certificadoDAO.buscarPorCodigo(codigo);
        if (c == null) {
            return "{\"valido\":false}";
        }
        Inscripcion ins = inscripcionDAO.buscarPorId(c.idInscripcion);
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
        List<Certificado> lista = certificadoDAO.buscarPorAprendiz(estudianteId);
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
        Inscripcion ins = inscripcionDAO.buscarPorAprendizYCursoVersion(estudianteId, cursoVersionId);
        if (ins == null) {
            return new ResultadoPdf(200, "{\"error\":\"No existe inscripcion para este curso\"}", null);
        }
        Certificado cert = certificadoDAO.buscarPorInscripcion(ins.getIdInscripcion());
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
        Inscripcion ins = inscripcionDAO.buscarPorAprendizYCursoVersion(estudianteId, cursoVersionId);
        if (ins == null) {
            return new Resultado(200, "{\"error\":\"El estudiante no esta inscrito en este curso\"}");
        }

        // El certificado solo se emite con el curso realmente completado
        // (todos los temas de la version, no solo un campo almacenado).
        inscripcionDAO.recalcularProgresoInscripcion(ins.getIdInscripcion());
        ins = inscripcionDAO.buscarPorId(ins.getIdInscripcion());
        if (ins == null || !inscripcionDAO.puedeCertificarseInscripcion(ins.getIdInscripcion())) {
            return new Resultado(200,
                    "{\"error\":\"Aun no completas el curso. El certificado se emite al llegar al 100% del progreso\"}");
        }

        Certificado existente = certificadoDAO.buscarPorInscripcion(ins.getIdInscripcion());
        if (existente != null) {
            return new Resultado(200, "{\"mensaje\":\"Certificado ya existe\",\"id\":"
                    + existente.getIdCertificado() + ",\"codigo\":\""
                    + escapeJson(existente.codigoVerificacionCertificado) + "\"}");
        }

        boolean ok = certificadoDAO.emitirCertificado(ins.getIdInscripcion());
        if (ok) {
            Certificado cert = certificadoDAO.buscarPorInscripcion(ins.getIdInscripcion());
            return new Resultado(200, "{\"mensaje\":\"Certificado generado\",\"id\":"
                    + (cert != null ? cert.getIdCertificado() : 0) + ",\"codigo\":\""
                    + (cert != null ? escapeJson(cert.codigoVerificacionCertificado) : "") + "\"}");
        }
        return new Resultado(200, "{\"error\":\"No se pudo generar certificado\"}");
    }

    private String nombreDeUsuario(int idUsuario) {
        Usuario u = usuarioDAO.buscarPorId(idUsuario);
        if (u != null && u.nombreUsuario != null && !u.nombreUsuario.trim().isEmpty()) {
            return u.nombreUsuario.trim();
        }
        return String.valueOf(idUsuario);
    }

    private String escapeJson(String s) {
        return proyectasaber.domain.JsonUtil.escape(s);
    }
}
