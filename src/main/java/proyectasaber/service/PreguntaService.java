package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.domain.Pregunta;
import proyectasaber.repository.jpa.PreguntaRepository;
import proyectasaber.util.LogUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * Preguntas de evaluacion sobre Spring Data JPA. Conserva los nombres y la
 * semantica de PreguntaDAO para EvaluacionService.
 */
@Service
public class PreguntaService {

    private static final Logger LOG = Logger.getLogger(PreguntaService.class.getName());

    private final PreguntaRepository repository;

    public PreguntaService(PreguntaRepository repository) {
        this.repository = repository;
    }

    public Pregunta buscarPorId(int idPregunta) {
        try {
            return repository.findById(idPregunta).orElse(null);
        } catch (Exception e) {
            LogUtil.error(LOG, "PreguntaService.buscarPorId", e);
            return null;
        }
    }

    public List<Pregunta> buscarPorEvaluacion(int idEvaluacion) {
        try {
            return repository.buscarPorEvaluacion(idEvaluacion);
        } catch (Exception e) {
            LogUtil.error(LOG, "PreguntaService.buscarPorEvaluacion", e);
            return new ArrayList<>();
        }
    }

    public boolean crearPregunta(Pregunta p) {
        if (p == null) return false;
        try {
            Pregunta guardada = repository.saveAndFlush(p);
            if (guardada != null) {
                p.setIdPregunta(guardada.getIdPregunta());
                return true;
            }
        } catch (Exception e) {
            LogUtil.error(LOG, "PreguntaService.crearPregunta", e);
        }
        return false;
    }

    public boolean actualizarPregunta(Pregunta p) {
        if (p == null) return false;
        try {
            if (!repository.existsById(p.getIdPregunta())) return false;
            int filas = repository.actualizarCampos(
                    p.getIdPregunta(),
                    p.enunciadoPregunta,
                    Pregunta.opcionesAJson(p.opcionesPregunta),
                    p.respuestaCorrectaPregunta);
            return filas > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "PreguntaService.actualizarPregunta", e);
            return false;
        }
    }

    public boolean eliminarPregunta(int idPregunta) {
        try {
            if (!repository.existsById(idPregunta)) return false;
            repository.deleteById(idPregunta);
            return true;
        } catch (Exception e) {
            LogUtil.error(LOG, "PreguntaService.eliminarPregunta", e);
            return false;
        }
    }

    public boolean asignarPregunta(int idPregunta, int idEvaluacion) {
        try {
            return repository.asignarEvaluacion(idPregunta, idEvaluacion) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "PreguntaService.asignarPregunta", e);
            return false;
        }
    }

    public boolean desasignarPregunta(int idPregunta) {
        try {
            return repository.desasignarEvaluacion(idPregunta) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "PreguntaService.desasignarPregunta", e);
            return false;
        }
    }

    public boolean validarPregunta(int idPregunta) {
        Pregunta p = buscarPorId(idPregunta);
        return p != null && p.enunciadoPregunta != null && !p.enunciadoPregunta.trim().isEmpty();
    }
}
