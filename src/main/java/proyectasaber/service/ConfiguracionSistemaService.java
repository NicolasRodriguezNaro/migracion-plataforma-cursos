package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.domain.ConfiguracionSistema;
import proyectasaber.repository.jpa.ConfiguracionSistemaRepository;
import proyectasaber.util.LogUtil;

import java.util.logging.Logger;

/**
 * Configuracion del sistema sobre Spring Data JPA. Conserva los nombres y
 * semantica de ConfiguracionSistemaDAO para sus consumidores.
 */
@Service
public class ConfiguracionSistemaService {

    private static final Logger LOG = Logger.getLogger(ConfiguracionSistemaService.class.getName());

    private final ConfiguracionSistemaRepository repository;

    public ConfiguracionSistemaService(ConfiguracionSistemaRepository repository) {
        this.repository = repository;
    }

    public ConfiguracionSistema buscar() {
        try {
            return repository.findFirstByOrderByIdConfiguracionSistemaAsc().orElse(null);
        } catch (Exception e) {
            LogUtil.error(LOG, "ConfiguracionSistemaService.buscar", e);
            return null;
        }
    }

    public ConfiguracionSistema buscarPorId(int idConfiguracionSistema) {
        try {
            return repository.findById(idConfiguracionSistema).orElse(null);
        } catch (Exception e) {
            LogUtil.error(LOG, "ConfiguracionSistemaService.buscarPorId", e);
            return null;
        }
    }

    public boolean crearConfiguracionSistema(ConfiguracionSistema c) {
        try {
            ConfiguracionSistema guardada = repository.save(c);
            if (guardada != null) {
                c.setIdConfiguracionSistema(guardada.getIdConfiguracionSistema());
                return true;
            }
        } catch (Exception e) {
            LogUtil.error(LOG, "ConfiguracionSistemaService.crearConfiguracionSistema", e);
        }
        return false;
    }

    public boolean actualizarConfiguracionSistema(ConfiguracionSistema c) {
        try {
            if (c == null || c.getIdConfiguracionSistema() <= 0
                    || !repository.existsById(c.getIdConfiguracionSistema())) {
                return false;
            }
            repository.save(c);
            return true;
        } catch (Exception e) {
            LogUtil.error(LOG, "ConfiguracionSistemaService.actualizarConfiguracionSistema", e);
            return false;
        }
    }

    public boolean eliminarConfiguracionSistema(int idConfiguracionSistema) {
        try {
            if (!repository.existsById(idConfiguracionSistema)) return false;
            repository.deleteById(idConfiguracionSistema);
            return true;
        } catch (Exception e) {
            LogUtil.error(LOG, "ConfiguracionSistemaService.eliminarConfiguracionSistema", e);
            return false;
        }
    }

    public boolean validarConfiguracionSistema(int idConfiguracionSistema) {
        ConfiguracionSistema c = buscarPorId(idConfiguracionSistema);
        return c != null && c.proveedorIAConfiguracionSistema != null
                && !c.proveedorIAConfiguracionSistema.trim().isEmpty();
    }
}
