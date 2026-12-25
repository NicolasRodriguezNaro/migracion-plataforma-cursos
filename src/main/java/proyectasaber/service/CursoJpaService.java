package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.domain.Curso;
import proyectasaber.repository.jpa.CursoRepository;
import proyectasaber.util.LogUtil;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.logging.Logger;

/**
 * Persistencia de cursos sobre Spring Data JPA. Conserva la API y semantica
 * de CursoDAO salvo obtenerVersionAprobadaCurso, que vive en CursoVersionService.
 */
@Service
public class CursoJpaService {

    private static final Logger LOG = Logger.getLogger(CursoJpaService.class.getName());

    private final CursoRepository repository;

    public CursoJpaService(CursoRepository repository) {
        this.repository = repository;
    }

    public Curso buscarPorId(int idCurso) {
        try {
            return repository.findById(idCurso).orElse(null);
        } catch (Exception e) {
            LogUtil.error(LOG, "CursoJpaService.buscarPorId", e);
            return null;
        }
    }

    public List<Curso> listarTodos() {
        try {
            return repository.findAll();
        } catch (Exception e) {
            LogUtil.error(LOG, "CursoJpaService.listarTodos", e);
            return new ArrayList<>();
        }
    }

    public List<Curso> listarPorDocente(int idDocente) {
        try {
            return repository.listarPorDocente(idDocente);
        } catch (Exception e) {
            LogUtil.error(LOG, "CursoJpaService.listarPorDocente", e);
            return new ArrayList<>();
        }
    }

    public boolean crearCurso(int idDocente, Curso c) {
        if (c == null) return false;
        try {
            c.idDocente = idDocente;
            if (c.fechaCreacionCurso == null) c.fechaCreacionCurso = new Date();
            if (c.precioCurso == null) c.precioCurso = BigDecimal.ZERO;
            Curso guardado = repository.saveAndFlush(c);
            if (guardado != null) {
                c.setIdCurso(guardado.getIdCurso());
                return true;
            }
        } catch (Exception e) {
            LogUtil.error(LOG, "CursoJpaService.crearCurso", e);
        }
        return false;
    }

    public boolean actualizarCurso(Curso c) {
        if (c == null) return false;
        try {
            if (!repository.existsById(c.getIdCurso())) return false;
            BigDecimal precio = c.precioCurso != null ? c.precioCurso : BigDecimal.ZERO;
            return repository.actualizarCampos(c.getIdCurso(), c.fechaCreacionCurso,
                    c.activoCurso, precio, c.idDocente) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "CursoJpaService.actualizarCurso", e);
            return false;
        }
    }

    public boolean eliminarCurso(int idCurso) {
        try {
            if (!repository.existsById(idCurso)) return false;
            repository.deleteById(idCurso);
            return true;
        } catch (Exception e) {
            LogUtil.error(LOG, "CursoJpaService.eliminarCurso", e);
            return false;
        }
    }

    public boolean tieneHistorialCurso(int idCurso) {
        try {
            return repository.contarInscripcionesCurso(idCurso) > 0
                    || repository.contarCertificadosCurso(idCurso) > 0
                    || repository.contarResultadosCurso(idCurso) > 0
                    || repository.contarReportesCurso(idCurso) > 0
                    || repository.contarRetroalimentacionCurso(idCurso) > 0
                    || repository.contarSesionesOralesCurso(idCurso) > 0;
        } catch (Exception e) {
            // Si no se puede comprobar, se bloquea el borrado por precaucion.
            LogUtil.error(LOG, "CursoJpaService.tieneHistorialCurso", e);
            return true;
        }
    }

    public boolean activarCurso(int idCurso) {
        try {
            return repository.cambiarActivo(idCurso, true) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "CursoJpaService.activarCurso", e);
            return false;
        }
    }

    public boolean desactivarCurso(int idCurso) {
        try {
            return repository.cambiarActivo(idCurso, false) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "CursoJpaService.desactivarCurso", e);
            return false;
        }
    }

    public int contarCursosActivos(int idDocente) {
        try {
            return (int) repository.contarCursosActivos(idDocente);
        } catch (Exception e) {
            LogUtil.error(LOG, "CursoJpaService.contarCursosActivos", e);
            return 0;
        }
    }

    public int contarInscritosTotales(int idDocente) {
        try {
            return (int) repository.contarInscritosTotales(idDocente);
        } catch (Exception e) {
            LogUtil.error(LOG, "CursoJpaService.contarInscritosTotales", e);
            return 0;
        }
    }

    public float promedioProgresoInscripciones(int idDocente) {
        try {
            return (float) repository.promedioProgresoInscripciones(idDocente);
        } catch (Exception e) {
            LogUtil.error(LOG, "CursoJpaService.promedioProgresoInscripciones", e);
            return 0f;
        }
    }

    public int contarCertificados(int idDocente) {
        try {
            return (int) repository.contarCertificados(idDocente);
        } catch (Exception e) {
            LogUtil.error(LOG, "CursoJpaService.contarCertificados", e);
            return 0;
        }
    }
}
