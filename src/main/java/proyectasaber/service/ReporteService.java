package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.domain.CursoVersion;
import proyectasaber.domain.ReporteDesempeno;

import java.util.List;

/**
 * Reportes de desempeno por version de curso. Portado de ReporteServlet.
 */
@Service
public class ReporteService {

    private final ReporteDesempenoService reporteDesempenoService;
    private final CursoVersionService versionService;

    public ReporteService(ReporteDesempenoService reporteDesempenoService,
                          CursoVersionService versionService) {
        this.reporteDesempenoService = reporteDesempenoService;
        this.versionService = versionService;
    }

    public List<CursoVersion> versionesAprobadas() {
        return versionService.listarAprobadas();
    }

    public CursoVersion buscarVersion(int id) {
        return versionService.buscarPorId(id);
    }

    public List<ReporteDesempeno> reportesPorVersion(int idCursoVersion) {
        return reporteDesempenoService.buscarPorCursoVersion(idCursoVersion);
    }

    public String reporteJson(ReporteDesempeno r) {
        return "{\"id\":" + r.getIdReporteDesempeno()
            + ",\"periodo\":\"" + escapeJson(r.periodoReporteDesempeno) + "\""
            + ",\"promedio\":" + r.promedioNotasReporteDesempeno
            + ",\"totalInscripciones\":" + r.totalInscripcionesReporteDesempeno
            + ",\"idCursoVersion\":" + r.idCursoVersion + "}";
    }

    public String generarJson(int cursoVersionId) {
        ReporteDesempeno reporte = reporteDesempenoService.generarYGuardar(cursoVersionId);
        return reporte != null
                ? "{\"mensaje\":\"Reporte generado\",\"id\":" + reporte.getIdReporteDesempeno() + "}"
                : "{\"error\":\"No se pudo generar\"}";
    }

    private String escapeJson(String s) {
        return proyectasaber.domain.JsonUtil.escape(s);
    }
}
