package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.domain.Modulo;
import proyectasaber.repository.jpa.ModuloRepository;
import proyectasaber.util.LogUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * Modulos de una version de curso sobre Spring Data JPA. Conserva los nombres
 * y la semantica de ModuloDAO.
 */
@Service
public class ModuloService {

    private static final Logger LOG = Logger.getLogger(ModuloService.class.getName());

    private final ModuloRepository repository;

    public ModuloService(ModuloRepository repository) {
        this.repository = repository;
    }

    public Modulo buscarPorId(int idModulo) {
        try {
            return repository.findById(idModulo).orElse(null);
        } catch (Exception e) {
            LogUtil.error(LOG, "ModuloService.buscarPorId", e);
            return null;
        }
    }

    public List<Modulo> buscarPorCursoVersion(int idCursoVersion) {
        try {
            return repository.findByIdCursoVersionOrderByOrdenModuloAsc(idCursoVersion);
        } catch (Exception e) {
            LogUtil.error(LOG, "ModuloService.buscarPorCursoVersion", e);
            return new ArrayList<>();
        }
    }

    public boolean crearModulo(Modulo m) {
        if (m == null) return false;
        try {
            Modulo guardado = repository.saveAndFlush(m);
            if (guardado != null) {
                m.setIdModulo(guardado.getIdModulo());
                return true;
            }
        } catch (Exception e) {
            LogUtil.error(LOG, "ModuloService.crearModulo", e);
        }
        return false;
    }

    public boolean actualizarModulo(Modulo m) {
        if (m == null) return false;
        try {
            if (!repository.existsById(m.getIdModulo())) return false;
            return repository.actualizarCampos(m.getIdModulo(), m.tituloModulo, m.ordenModulo) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "ModuloService.actualizarModulo", e);
            return false;
        }
    }

    public boolean eliminarModulo(int idModulo) {
        try {
            if (!repository.existsById(idModulo)) return false;
            repository.deleteById(idModulo);
            return true;
        } catch (Exception e) {
            LogUtil.error(LOG, "ModuloService.eliminarModulo", e);
            return false;
        }
    }

    public boolean asignarModulo(int idModulo, int idCursoVersion) {
        try {
            return repository.asignarVersion(idModulo, idCursoVersion) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "ModuloService.asignarModulo", e);
            return false;
        }
    }

    public boolean desasignarModulo(int idModulo) {
        try {
            return repository.desasignarVersion(idModulo) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "ModuloService.desasignarModulo", e);
            return false;
        }
    }

    public boolean actualizarOrdenModulo(int idModulo, int ordenModulo) {
        try {
            return repository.actualizarOrden(idModulo, ordenModulo) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "ModuloService.actualizarOrdenModulo", e);
            return false;
        }
    }
}
