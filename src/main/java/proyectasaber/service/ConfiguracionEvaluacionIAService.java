package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.domain.ConfiguracionEvaluacionIA;
import proyectasaber.repository.jpa.ConfiguracionEvaluacionIARepository;
import proyectasaber.util.LogUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * Configuracion de IA por evaluacion oral sobre Spring Data JPA. Conserva los
 * nombres y la semantica de ConfiguracionEvaluacionIADAO (una configuracion
 * por evaluacion oral; 0 en memoria equivale a NULL en la base).
 */
@Service
public class ConfiguracionEvaluacionIAService {

    private static final Logger LOG = Logger.getLogger(ConfiguracionEvaluacionIAService.class.getName());

    private final ConfiguracionEvaluacionIARepository repository;

    public ConfiguracionEvaluacionIAService(ConfiguracionEvaluacionIARepository repository) {
        this.repository = repository;
    }

    public ConfiguracionEvaluacionIA buscarPorId(int idConfiguracionEvaluacionIA) {
        try {
            return repository.findById(idConfiguracionEvaluacionIA).orElse(null);
        } catch (Exception e) {
            LogUtil.error(LOG, "ConfiguracionEvaluacionIAService.buscarPorId", e);
            return null;
        }
    }

    public ConfiguracionEvaluacionIA buscarPorEvaluacionOral(int idEvaluacionOral) {
        if (idEvaluacionOral <= 0) return null;
        try {
            List<ConfiguracionEvaluacionIA> lista =
                    repository.listarPorEvaluacionOralDesc(idEvaluacionOral);
            return lista.isEmpty() ? null : lista.get(0);
        } catch (Exception e) {
            LogUtil.error(LOG, "ConfiguracionEvaluacionIAService.buscarPorEvaluacionOral", e);
            return null;
        }
    }

    public List<ConfiguracionEvaluacionIA> listarPorEvaluacionOral(int idEvaluacionOral) {
        if (idEvaluacionOral <= 0) return new ArrayList<>();
        try {
            return repository.listarPorEvaluacionOral(idEvaluacionOral);
        } catch (Exception e) {
            LogUtil.error(LOG, "ConfiguracionEvaluacionIAService.listarPorEvaluacionOral", e);
            return new ArrayList<>();
        }
    }

    public boolean crearConfiguracionEvaluacionIA(ConfiguracionEvaluacionIA c) {
        if (c == null) return false;
        try {
            // Una sola configuracion por evaluacion oral: si existe, se actualiza.
            if (c.idEvaluacionOral > 0) {
                ConfiguracionEvaluacionIA existente = buscarPorEvaluacionOral(c.idEvaluacionOral);
                if (existente != null) {
                    c.setIdConfiguracionEvaluacionIA(existente.getIdConfiguracionEvaluacionIA());
                    return actualizarConfiguracionEvaluacionIA(c);
                }
            }
            ConfiguracionEvaluacionIA guardada = repository.saveAndFlush(c);
            if (guardada != null) {
                c.setIdConfiguracionEvaluacionIA(guardada.getIdConfiguracionEvaluacionIA());
                return true;
            }
        } catch (Exception e) {
            // Otra peticion pudo insertar la misma evaluacion (indice unico).
            if (c.idEvaluacionOral > 0) {
                ConfiguracionEvaluacionIA existente = buscarPorEvaluacionOral(c.idEvaluacionOral);
                if (existente != null) {
                    c.setIdConfiguracionEvaluacionIA(existente.getIdConfiguracionEvaluacionIA());
                    return actualizarConfiguracionEvaluacionIA(c);
                }
            }
            LogUtil.error(LOG, "ConfiguracionEvaluacionIAService.crearConfiguracionEvaluacionIA", e);
        }
        return false;
    }

    public boolean actualizarConfiguracionEvaluacionIA(ConfiguracionEvaluacionIA c) {
        if (c == null) return false;
        try {
            ConfiguracionEvaluacionIA actual = repository.findById(c.getIdConfiguracionEvaluacionIA()).orElse(null);
            if (actual == null) return false;
            actual.promptComportamientoConfiguracionEvaluacionIA = c.promptComportamientoConfiguracionEvaluacionIA;
            actual.instruccionesVozConfiguracionEvaluacionIA = c.instruccionesVozConfiguracionEvaluacionIA;
            actual.criterioCalificacionConfiguracionEvaluacionIA = c.criterioCalificacionConfiguracionEvaluacionIA;
            actual.porcentajeMinimoAprobacionConfiguracionEvaluacionIA = c.porcentajeMinimoAprobacionConfiguracionEvaluacionIA;
            actual.duracionMaximaSegundosConfiguracionEvaluacionIA = c.duracionMaximaSegundosConfiguracionEvaluacionIA;
            actual.idEvaluacionOral = c.idEvaluacionOral;
            repository.save(actual);
            return true;
        } catch (Exception e) {
            LogUtil.error(LOG, "ConfiguracionEvaluacionIAService.actualizarConfiguracionEvaluacionIA", e);
            return false;
        }
    }

    public boolean eliminarConfiguracionEvaluacionIA(int idConfiguracionEvaluacionIA) {
        try {
            if (!repository.existsById(idConfiguracionEvaluacionIA)) return false;
            repository.deleteById(idConfiguracionEvaluacionIA);
            return true;
        } catch (Exception e) {
            LogUtil.error(LOG, "ConfiguracionEvaluacionIAService.eliminarConfiguracionEvaluacionIA", e);
            return false;
        }
    }

    public boolean asignarConfiguracionEvaluacionIA(int idConfiguracionEvaluacionIA, int idEvaluacionOral) {
        try {
            ConfiguracionEvaluacionIA actual = repository.findById(idConfiguracionEvaluacionIA).orElse(null);
            if (actual == null) return false;
            actual.idEvaluacionOral = idEvaluacionOral;
            repository.save(actual);
            return true;
        } catch (Exception e) {
            LogUtil.error(LOG, "ConfiguracionEvaluacionIAService.asignarConfiguracionEvaluacionIA", e);
            return false;
        }
    }

    public boolean desasignarConfiguracionEvaluacionIA(int idConfiguracionEvaluacionIA) {
        try {
            ConfiguracionEvaluacionIA actual = repository.findById(idConfiguracionEvaluacionIA).orElse(null);
            if (actual == null) return false;
            actual.idEvaluacionOral = 0;
            repository.save(actual);
            return true;
        } catch (Exception e) {
            LogUtil.error(LOG, "ConfiguracionEvaluacionIAService.desasignarConfiguracionEvaluacionIA", e);
            return false;
        }
    }

    public String generarPromptConfiguracionEvaluacionIA(int idConfiguracionEvaluacionIA) {
        ConfiguracionEvaluacionIA c = buscarPorId(idConfiguracionEvaluacionIA);
        if (c == null) return "";
        StringBuilder sb = new StringBuilder();
        sb.append("Comportamiento: ").append(c.promptComportamientoConfiguracionEvaluacionIA).append("\n");
        sb.append("Instrucciones de voz: ").append(c.instruccionesVozConfiguracionEvaluacionIA).append("\n");
        sb.append("Criterio: ").append(c.criterioCalificacionConfiguracionEvaluacionIA);
        return sb.toString();
    }

    public boolean validarConfiguracionEvaluacionIA(int idConfiguracionEvaluacionIA) {
        ConfiguracionEvaluacionIA c = buscarPorId(idConfiguracionEvaluacionIA);
        return c != null && c.porcentajeMinimoAprobacionConfiguracionEvaluacionIA > 0;
    }
}
