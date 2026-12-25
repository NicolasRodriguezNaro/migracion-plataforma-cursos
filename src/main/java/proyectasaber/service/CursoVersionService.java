package proyectasaber.service;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import proyectasaber.domain.CursoVersion;
import proyectasaber.domain.enums.EstadoCursoVersion;
import proyectasaber.repository.jpa.CursoVersionRepository;
import proyectasaber.util.LogUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * Persistencia de versiones de curso sobre Spring Data JPA. Conserva la API y
 * semantica de CursoVersionDAO.
 */
@Service
public class CursoVersionService {

    private static final Logger LOG = Logger.getLogger(CursoVersionService.class.getName());

    private final CursoVersionRepository repository;

    public CursoVersionService(CursoVersionRepository repository) {
        this.repository = repository;
    }

    public CursoVersion buscarPorId(int idCursoVersion) {
        try {
            return repository.findById(idCursoVersion).orElse(null);
        } catch (Exception e) {
            LogUtil.error(LOG, "CursoVersionService.buscarPorId", e);
            return null;
        }
    }

    public List<CursoVersion> buscarPorCurso(int idCurso) {
        try {
            return repository.buscarPorCurso(idCurso);
        } catch (Exception e) {
            LogUtil.error(LOG, "CursoVersionService.buscarPorCurso", e);
            return new ArrayList<>();
        }
    }

    public List<CursoVersion> listarAprobadas() {
        try {
            return repository.listarPorEstado(EstadoCursoVersion.APROBADO);
        } catch (Exception e) {
            LogUtil.error(LOG, "CursoVersionService.listarAprobadas", e);
            return new ArrayList<>();
        }
    }

    public boolean tieneVersionAprobada(int idCurso) {
        try {
            return repository.existsByIdCursoAndEstadoCursoVersion(
                    idCurso, EstadoCursoVersion.APROBADO);
        } catch (Exception e) {
            LogUtil.error(LOG, "CursoVersionService.tieneVersionAprobada", e);
            return false;
        }
    }

    public List<CursoVersion> listarTodas() {
        try {
            return repository.findAll(Sort.by(Sort.Direction.DESC, "idCursoVersion"));
        } catch (Exception e) {
            LogUtil.error(LOG, "CursoVersionService.listarTodas", e);
            return new ArrayList<>();
        }
    }

    public boolean crearCursoVersion(int idCurso, CursoVersion cv) {
        if (cv == null) return false;
        try {
            cv.idCurso = idCurso;
            if (cv.estadoCursoVersion == null) cv.estadoCursoVersion = EstadoCursoVersion.PENDIENTE;
            CursoVersion guardada = repository.saveAndFlush(cv);
            if (guardada != null) {
                cv.setIdCursoVersion(guardada.getIdCursoVersion());
                return true;
            }
        } catch (Exception e) {
            LogUtil.error(LOG, "CursoVersionService.crearCursoVersion", e);
        }
        return false;
    }

    public boolean actualizarCursoVersion(CursoVersion cv) {
        if (cv == null) return false;
        try {
            if (!repository.existsById(cv.getIdCursoVersion())) return false;
            return repository.actualizarCampos(
                    cv.getIdCursoVersion(), cv.numeroVersionCursoVersion, cv.tituloCursoVersion,
                    cv.descripcionCursoVersion, cv.nivelDificultadCursoVersion,
                    cv.estadoCursoVersion, cv.fechaAprobacionCursoVersion,
                    cv.umbralAprobacionCursoVersion, cv.idCurso) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "CursoVersionService.actualizarCursoVersion", e);
            return false;
        }
    }

    public boolean eliminarCursoVersion(int idCursoVersion) {
        try {
            if (!repository.existsById(idCursoVersion)) return false;
            repository.deleteById(idCursoVersion);
            return true;
        } catch (Exception e) {
            LogUtil.error(LOG, "CursoVersionService.eliminarCursoVersion", e);
            return false;
        }
    }

    public boolean asignarCursoVersion(int idCursoVersion, int idCurso) {
        try {
            return repository.asignarCurso(idCursoVersion, idCurso) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "CursoVersionService.asignarCursoVersion", e);
            return false;
        }
    }

    public boolean desasignarCursoVersion(int idCursoVersion) {
        try {
            return repository.desasignarCurso(idCursoVersion) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "CursoVersionService.desasignarCursoVersion", e);
            return false;
        }
    }

    public boolean actualizarUmbralCursoVersion(int idCursoVersion, float umbralCursoVersion) {
        try {
            return repository.actualizarUmbral(idCursoVersion, umbralCursoVersion) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "CursoVersionService.actualizarUmbralCursoVersion", e);
            return false;
        }
    }

    public boolean aprobarCursoVersion(int idCursoVersion) {
        try {
            return repository.aprobar(idCursoVersion) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "CursoVersionService.aprobarCursoVersion", e);
            return false;
        }
    }

    public boolean devolverAPendienteCursoVersion(int idCursoVersion) {
        try {
            return repository.devolverAPendiente(idCursoVersion) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "CursoVersionService.devolverAPendienteCursoVersion", e);
            return false;
        }
    }

    public boolean enviarARevisionCursoVersion(int idCursoVersion) {
        try {
            return repository.enviarARevision(idCursoVersion) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "CursoVersionService.enviarARevisionCursoVersion", e);
            return false;
        }
    }

    public boolean marcarBorradorCursoVersion(int idCursoVersion) {
        try {
            return repository.marcarBorrador(idCursoVersion) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "CursoVersionService.marcarBorradorCursoVersion", e);
            return false;
        }
    }

    public boolean estaAprobadoCursoVersion(int idCursoVersion) {
        CursoVersion cv = buscarPorId(idCursoVersion);
        return cv != null && cv.estadoCursoVersion == EstadoCursoVersion.APROBADO;
    }

    public CursoVersion obtenerVersionAprobadaCurso(int idCurso) {
        try {
            List<CursoVersion> lista = repository.listarPorCursoYEstado(
                    idCurso, EstadoCursoVersion.APROBADO);
            return lista.isEmpty() ? null : lista.get(0);
        } catch (Exception e) {
            LogUtil.error(LOG, "CursoVersionService.obtenerVersionAprobadaCurso", e);
            return null;
        }
    }

    public String obtenerContextoIACursoVersion(int idCursoVersion) {
        CursoVersion cv = buscarPorId(idCursoVersion);
        if (cv == null) return "";
        StringBuilder sb = new StringBuilder();
        sb.append("Curso: ").append(cv.tituloCursoVersion).append("\n");
        sb.append("Descripcion: ").append(cv.descripcionCursoVersion).append("\n");
        sb.append("Nivel: ").append(cv.nivelDificultadCursoVersion).append("\n");
        return sb.toString();
    }
}
