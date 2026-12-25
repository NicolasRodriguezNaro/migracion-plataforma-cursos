package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.domain.Tema;
import proyectasaber.repository.jpa.TemaRepository;
import proyectasaber.util.LogUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * Temas de un modulo sobre Spring Data JPA. Conserva los nombres y la
 * semantica de TemaDAO.
 */
@Service
public class TemaService {

    private static final Logger LOG = Logger.getLogger(TemaService.class.getName());

    private final TemaRepository repository;

    public TemaService(TemaRepository repository) {
        this.repository = repository;
    }

    public Tema buscarPorId(int idTema) {
        try {
            return repository.findById(idTema).orElse(null);
        } catch (Exception e) {
            LogUtil.error(LOG, "TemaService.buscarPorId", e);
            return null;
        }
    }

    public List<Tema> buscarPorModulo(int idModulo) {
        try {
            return repository.findByIdModuloOrderByOrdenTemaAsc(idModulo);
        } catch (Exception e) {
            LogUtil.error(LOG, "TemaService.buscarPorModulo", e);
            return new ArrayList<>();
        }
    }

    public boolean crearTema(Tema t) {
        if (t == null) return false;
        try {
            Tema guardado = repository.saveAndFlush(t);
            if (guardado != null) {
                t.setIdTema(guardado.getIdTema());
                return true;
            }
        } catch (Exception e) {
            LogUtil.error(LOG, "TemaService.crearTema", e);
        }
        return false;
    }

    public boolean actualizarTema(Tema t) {
        if (t == null) return false;
        try {
            if (!repository.existsById(t.getIdTema())) return false;
            return repository.actualizarCampos(
                    t.getIdTema(), t.tituloTema, t.contenidoTema, t.ordenTema) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "TemaService.actualizarTema", e);
            return false;
        }
    }

    public boolean eliminarTema(int idTema) {
        try {
            if (!repository.existsById(idTema)) return false;
            repository.deleteById(idTema);
            return true;
        } catch (Exception e) {
            LogUtil.error(LOG, "TemaService.eliminarTema", e);
            return false;
        }
    }

    public boolean asignarTema(int idTema, int idModulo) {
        try {
            return repository.asignarModulo(idTema, idModulo) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "TemaService.asignarTema", e);
            return false;
        }
    }

    public boolean desasignarTema(int idTema) {
        try {
            return repository.desasignarModulo(idTema) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "TemaService.desasignarTema", e);
            return false;
        }
    }

    public boolean actualizarOrdenTema(int idTema, int ordenTema) {
        try {
            return repository.actualizarOrden(idTema, ordenTema) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "TemaService.actualizarOrdenTema", e);
            return false;
        }
    }

    public boolean validarTema(int idTema) {
        Tema t = buscarPorId(idTema);
        return t != null && t.tituloTema != null && !t.tituloTema.trim().isEmpty();
    }
}
