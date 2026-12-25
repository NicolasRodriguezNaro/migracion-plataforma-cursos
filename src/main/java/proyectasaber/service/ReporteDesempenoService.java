package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.domain.Inscripcion;
import proyectasaber.domain.ReporteDesempeno;
import proyectasaber.domain.ResultadoEvaluacion;
import proyectasaber.repository.jpa.ReporteDesempenoRepository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Persistencia y calculo de reportes de desempeno.
 *
 * Reemplaza ReporteDesempenoDAO: el CRUD usa Spring Data JPA y el calculo del
 * promedio sigue apoyandose en los DAOs JDBC aun no migrados.
 */
@Service
public class ReporteDesempenoService {

    private final ReporteDesempenoRepository repository;
    private final InscripcionJpaService inscripcionJpaService;
    private final ResultadoEvaluacionJpaService resultadoJpaService;

    public ReporteDesempenoService(ReporteDesempenoRepository repository,
                                   InscripcionJpaService inscripcionJpaService,
                                   ResultadoEvaluacionJpaService resultadoJpaService) {
        this.repository = repository;
        this.inscripcionJpaService = inscripcionJpaService;
        this.resultadoJpaService = resultadoJpaService;
    }

    public ReporteDesempeno buscarPorId(int idReporteDesempeno) {
        try {
            return repository.findById(idReporteDesempeno).orElse(null);
        } catch (Exception e) {
            System.err.println("Error buscando reporte_desempeno: " + e.getMessage());
            return null;
        }
    }

    public List<ReporteDesempeno> buscarPorCursoVersion(int idCursoVersion) {
        try {
            return repository.findByIdCursoVersion(idCursoVersion);
        } catch (Exception e) {
            System.err.println("Error leyendo reporte_desempeno: " + e.getMessage());
            return new ArrayList<>();
        }
    }

    public ReporteDesempeno generarYGuardar(int idCursoVersion) {
        List<Inscripcion> inscripciones = inscripcionJpaService.buscarPorCursoVersion(idCursoVersion);

        float suma = 0f;
        int total = 0;
        for (Inscripcion ins : inscripciones) {
            List<ResultadoEvaluacion> resultados =
                    resultadoJpaService.buscarPorInscripcion(ins.getIdInscripcion());
            for (ResultadoEvaluacion res : resultados) {
                suma += res.notaResultadoEvaluacion;
                total++;
            }
        }
        float promedio = total > 0 ? suma / total : 0f;

        ReporteDesempeno r = new ReporteDesempeno();
        r.periodoReporteDesempeno = "Periodo " + LocalDate.now();
        r.fechaGeneracionReporteDesempeno = new Date();
        r.promedioNotasReporteDesempeno = promedio;
        r.totalInscripcionesReporteDesempeno = inscripciones.size();
        r.idCursoVersion = idCursoVersion;

        try {
            return repository.save(r);
        } catch (Exception e) {
            System.err.println("Error creando reporte_desempeno: " + e.getMessage());
            return null;
        }
    }

    public boolean actualizar(ReporteDesempeno r) {
        try {
            if (r == null || !repository.existsById(r.getIdReporteDesempeno())) return false;
            repository.save(r);
            return true;
        } catch (Exception e) {
            System.err.println("Error actualizando reporte_desempeno: " + e.getMessage());
            return false;
        }
    }

    public boolean eliminar(int idReporteDesempeno) {
        try {
            if (!repository.existsById(idReporteDesempeno)) return false;
            repository.deleteById(idReporteDesempeno);
            return true;
        } catch (Exception e) {
            System.err.println("Error eliminando reporte_desempeno: " + e.getMessage());
            return false;
        }
    }

    public String obtenerResumen(int idReporteDesempeno) {
        ReporteDesempeno r = buscarPorId(idReporteDesempeno);
        if (r == null) return "";
        StringBuilder sb = new StringBuilder();
        sb.append("Periodo: ").append(r.periodoReporteDesempeno).append("\n");
        sb.append("Promedio de notas: ").append(r.promedioNotasReporteDesempeno).append("\n");
        sb.append("Total inscripciones: ").append(r.totalInscripcionesReporteDesempeno);
        return sb.toString();
    }
}
