package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.domain.ConfiguracionPagosWompi;
import proyectasaber.repository.jpa.ConfiguracionPagosWompiRepository;
import proyectasaber.util.LogUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * Configuracion de Wompi sobre Spring Data JPA. Conserva la API y semantica de
 * ServicioPagosWompiDAO (que trabajaba con instancias de ServicioPagosWompi).
 */
@Service
public class ConfiguracionPagosWompiService {

    private static final Logger LOG = Logger.getLogger(ConfiguracionPagosWompiService.class.getName());

    private final ConfiguracionPagosWompiRepository repository;

    public ConfiguracionPagosWompiService(ConfiguracionPagosWompiRepository repository) {
        this.repository = repository;
    }

    public ServicioPagosWompi buscar() {
        try {
            ConfiguracionPagosWompi e =
                    repository.findFirstByOrderByIdServicioPagosWompiAsc().orElse(null);
            return e != null ? aServicio(e) : null;
        } catch (Exception e) {
            LogUtil.error(LOG, "ConfiguracionPagosWompiService.buscar", e);
            return null;
        }
    }

    public ServicioPagosWompi buscarPorId(int idServicioPagosWompi) {
        try {
            return repository.findById(idServicioPagosWompi)
                    .map(this::aServicio).orElse(null);
        } catch (Exception e) {
            LogUtil.error(LOG, "ConfiguracionPagosWompiService.buscarPorId", e);
            return null;
        }
    }

    public List<ServicioPagosWompi> listarTodos() {
        List<ServicioPagosWompi> lista = new ArrayList<>();
        try {
            for (ConfiguracionPagosWompi e : repository.findAll()) {
                lista.add(aServicio(e));
            }
        } catch (Exception e) {
            LogUtil.error(LOG, "ConfiguracionPagosWompiService.listarTodos", e);
        }
        return lista;
    }

    public boolean guardar(ServicioPagosWompi s) {
        if (s == null) return false;
        if (s.getIdServicioPagosWompi() > 0) {
            return actualizarServicioPagosWompi(s);
        }
        ServicioPagosWompi existente = buscar();
        if (existente != null) {
            s.setIdServicioPagosWompi(existente.getIdServicioPagosWompi());
            return actualizarServicioPagosWompi(s);
        }
        return crearServicioPagosWompi(s);
    }

    public boolean crearServicioPagosWompi(ServicioPagosWompi s) {
        if (s == null) return false;
        try {
            ConfiguracionPagosWompi e = new ConfiguracionPagosWompi();
            copiar(s, e);
            ConfiguracionPagosWompi guardada = repository.saveAndFlush(e);
            if (guardada != null) {
                s.setIdServicioPagosWompi(guardada.getIdServicioPagosWompi());
                return true;
            }
        } catch (Exception e) {
            LogUtil.error(LOG, "ConfiguracionPagosWompiService.crearServicioPagosWompi", e);
        }
        return false;
    }

    public boolean actualizarServicioPagosWompi(ServicioPagosWompi s) {
        if (s == null) return false;
        try {
            ConfiguracionPagosWompi e = repository.findById(s.getIdServicioPagosWompi()).orElse(null);
            if (e == null) return false;
            copiar(s, e);
            repository.saveAndFlush(e);
            return true;
        } catch (Exception e) {
            LogUtil.error(LOG, "ConfiguracionPagosWompiService.actualizarServicioPagosWompi", e);
            return false;
        }
    }

    public boolean eliminarServicioPagosWompi(int idServicioPagosWompi) {
        try {
            if (!repository.existsById(idServicioPagosWompi)) return false;
            repository.deleteById(idServicioPagosWompi);
            return true;
        } catch (Exception e) {
            LogUtil.error(LOG, "ConfiguracionPagosWompiService.eliminarServicioPagosWompi", e);
            return false;
        }
    }

    private ServicioPagosWompi aServicio(ConfiguracionPagosWompi e) {
        ServicioPagosWompi s = ServicioPagosWompi.vacio();
        s.setIdServicioPagosWompi(e.getIdServicioPagosWompi());
        s.proveedorServicioPagosWompi = e.proveedorServicioPagosWompi;
        s.urlBaseServicioPagosWompi = e.urlBaseServicioPagosWompi;
        s.publicKey = e.publicKey;
        s.privateKey = e.privateKey;
        s.integritySecret = e.integritySecret;
        s.eventsSecret = e.eventsSecret;
        s.activo = e.activo;
        return s;
    }

    private void copiar(ServicioPagosWompi s, ConfiguracionPagosWompi e) {
        e.proveedorServicioPagosWompi = s.proveedorServicioPagosWompi;
        e.urlBaseServicioPagosWompi = s.urlBaseServicioPagosWompi;
        e.publicKey = s.publicKey;
        e.privateKey = s.privateKey;
        e.integritySecret = s.integritySecret;
        e.eventsSecret = s.eventsSecret;
        e.activo = s.activo;
    }
}
