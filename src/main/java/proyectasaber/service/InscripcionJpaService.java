package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.domain.CursoVersion;
import proyectasaber.domain.Inscripcion;
import proyectasaber.domain.enums.EstadoInscripcion;
import proyectasaber.repository.jpa.InscripcionRepository;
import proyectasaber.repository.jpa.TemaCompletadoRepository;
import proyectasaber.util.LogUtil;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.logging.Logger;

/**
 * Persistencia de inscripciones sobre Spring Data JPA. Conserva la API y la
 * semantica de InscripcionDAO, incluyendo los triggers de tema_completado.
 */
@Service
public class InscripcionJpaService {

    private static final Logger LOG = Logger.getLogger(InscripcionJpaService.class.getName());

    private final InscripcionRepository repository;
    private final TemaCompletadoRepository temaCompletadoRepository;
    private final CursoVersionService cursoVersionService;

    public InscripcionJpaService(InscripcionRepository repository,
                                 TemaCompletadoRepository temaCompletadoRepository,
                                 CursoVersionService cursoVersionService) {
        this.repository = repository;
        this.temaCompletadoRepository = temaCompletadoRepository;
        this.cursoVersionService = cursoVersionService;
    }

    public Inscripcion buscarPorId(int idInscripcion) {
        try {
            return repository.findById(idInscripcion).orElse(null);
        } catch (Exception e) {
            LogUtil.error(LOG, "InscripcionJpaService.buscarPorId", e);
            return null;
        }
    }

    public List<Inscripcion> buscarPorAprendiz(int idAprendiz) {
        try {
            return repository.findByIdAprendiz(idAprendiz);
        } catch (Exception e) {
            LogUtil.error(LOG, "InscripcionJpaService.buscarPorAprendiz", e);
            return new ArrayList<>();
        }
    }

    public List<Inscripcion> buscarPorCursoVersion(int idCursoVersion) {
        try {
            return repository.findByIdCursoVersion(idCursoVersion);
        } catch (Exception e) {
            LogUtil.error(LOG, "InscripcionJpaService.buscarPorCursoVersion", e);
            return new ArrayList<>();
        }
    }

    public Inscripcion buscarPorAprendizYCursoVersion(int idAprendiz, int idCursoVersion) {
        try {
            return repository.findFirstByIdAprendizAndIdCursoVersion(idAprendiz, idCursoVersion)
                    .orElse(null);
        } catch (Exception e) {
            LogUtil.error(LOG, "InscripcionJpaService.buscarPorAprendizYCursoVersion", e);
            return null;
        }
    }

    public boolean crearInscripcion(int idAprendiz, int idCursoVersion) {
        Inscripcion i = new Inscripcion();
        i.fechaInscripcion = new Date();
        i.estadoInscripcion = EstadoInscripcion.EN_CURSO;
        i.progresoPorcentajeInscripcion = 0f;
        i.temasCompletadosInscripcion = 0;
        i.idAprendiz = idAprendiz;
        i.idCursoVersion = idCursoVersion;
        return crearInscripcion(i);
    }

    public boolean crearInscripcion(Inscripcion i) {
        if (i == null) return false;
        try {
            if (i.fechaInscripcion == null) i.fechaInscripcion = new Date();
            if (i.estadoInscripcion == null) i.estadoInscripcion = EstadoInscripcion.EN_CURSO;
            Inscripcion guardada = repository.saveAndFlush(i);
            if (guardada != null) {
                i.setIdInscripcion(guardada.getIdInscripcion());
                return true;
            }
        } catch (Exception e) {
            LogUtil.error(LOG, "InscripcionJpaService.crearInscripcion", e);
        }
        return false;
    }

    public boolean actualizarInscripcion(Inscripcion i) {
        if (i == null) return false;
        try {
            return repository.actualizarCampos(
                    i.getIdInscripcion(), i.fechaInscripcion, i.estadoInscripcion,
                    i.progresoPorcentajeInscripcion, i.temasCompletadosInscripcion,
                    i.idAprendiz, i.idCursoVersion) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "InscripcionJpaService.actualizarInscripcion", e);
            return false;
        }
    }

    public boolean eliminarInscripcion(int idInscripcion) {
        try {
            if (!repository.existsById(idInscripcion)) return false;
            repository.deleteById(idInscripcion);
            return true;
        } catch (Exception e) {
            LogUtil.error(LOG, "InscripcionJpaService.eliminarInscripcion", e);
            return false;
        }
    }

    public boolean actualizarProgresoInscripcion(int idInscripcion, int temasCompletadosInscripcion) {
        float progreso = calcularProgresoInscripcion(idInscripcion, temasCompletadosInscripcion);
        try {
            return repository.actualizarProgreso(idInscripcion,
                    temasCompletadosInscripcion, progreso) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "InscripcionJpaService.actualizarProgresoInscripcion", e);
            return false;
        }
    }

    public float calcularProgresoInscripcion(int idInscripcion) {
        Inscripcion i = buscarPorId(idInscripcion);
        if (i == null) return 0f;
        return calcularProgresoInscripcion(idInscripcion, i.temasCompletadosInscripcion);
    }

    private float calcularProgresoInscripcion(int idInscripcion, int temasCompletados) {
        Inscripcion i = buscarPorId(idInscripcion);
        if (i == null) return 0f;
        int totalTemas = contarTemasDeCursoVersion(i.idCursoVersion);
        if (totalTemas == 0) return 0f;
        return Math.round((temasCompletados * 100f) / totalTemas);
    }

    private int contarTemasDeCursoVersion(int idCursoVersion) {
        try {
            return repository.contarTemasDeCursoVersion(idCursoVersion);
        } catch (Exception e) {
            LogUtil.error(LOG, "InscripcionJpaService.contarTemasDeCursoVersion", e);
            return 0;
        }
    }

    public boolean cumpleUmbralInscripcion(int idInscripcion) {
        Inscripcion i = buscarPorId(idInscripcion);
        if (i == null) return false;
        Float umbral = obtenerUmbralCursoVersion(i.idCursoVersion);
        if (umbral == null) return false;
        return i.progresoPorcentajeInscripcion >= umbral;
    }

    private Float obtenerUmbralCursoVersion(int idCursoVersion) {
        CursoVersion cv = cursoVersionService.buscarPorId(idCursoVersion);
        return cv != null ? cv.umbralAprobacionCursoVersion : null;
    }

    public boolean finalizarInscripcion(int idInscripcion) {
        if (!estaCursoCompletado(idInscripcion)) return false;
        try {
            return repository.finalizar(idInscripcion) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "InscripcionJpaService.finalizarInscripcion", e);
            return false;
        }
    }

    /** JAVA-002: el tema debe pertenecer a la version de la inscripcion. */
    public boolean temaPerteneceAInscripcion(int idInscripcion, int idTema) {
        try {
            return repository.contarTemaDeInscripcion(idInscripcion, idTema) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "InscripcionJpaService.temaPerteneceAInscripcion", e);
            return false;
        }
    }

    /** Marca un tema como completado para la inscripcion (idempotente). */
    public boolean marcarTemaCompletado(int idInscripcion, int idTema) {
        if (!temaPerteneceAInscripcion(idInscripcion, idTema)) return false;
        try {
            temaCompletadoRepository.marcar(idInscripcion, idTema);
            return true;
        } catch (Exception e) {
            LogUtil.error(LOG, "InscripcionJpaService.marcarTemaCompletado", e);
            return false;
        }
    }

    public int contarTemasCompletados(int idInscripcion) {
        // Solo cuenta temas de la version de la inscripcion. Filas invalidas
        // de datos antiguos no inflan el progreso.
        try {
            return temaCompletadoRepository.contarTemasValidos(idInscripcion);
        } catch (Exception e) {
            LogUtil.error(LOG, "InscripcionJpaService.contarTemasCompletados", e);
            return 0;
        }
    }

    /**
     * Recalcula el progreso en el servidor a partir de los temas realmente
     * completados. Si llega al 100% la inscripcion pasa a COMPLETADO.
     */
    public float recalcularProgresoInscripcion(int idInscripcion) {
        Inscripcion i = buscarPorId(idInscripcion);
        if (i == null) return 0f;
        int completados = contarTemasCompletados(idInscripcion);
        int total = contarTemasDeCursoVersion(i.idCursoVersion);
        float progreso = total == 0 ? 0f : Math.round((completados * 100f) / total);
        if (progreso > 100f) progreso = 100f;
        try {
            repository.recalcularProgreso(idInscripcion, completados, progreso);
        } catch (Exception e) {
            LogUtil.error(LOG, "InscripcionJpaService.recalcularProgresoInscripcion", e);
        }
        return progreso;
    }

    public boolean puedeCertificarseInscripcion(int idInscripcion) {
        Inscripcion i = buscarPorId(idInscripcion);
        if (i == null) return false;
        int total = contarTemasDeCursoVersion(i.idCursoVersion);
        int completados = contarTemasCompletados(idInscripcion);
        if (total <= 0 || completados < total) return false;
        Float umbral = obtenerUmbralCursoVersion(i.idCursoVersion);
        if (umbral == null) return false;
        float progreso = Math.round((completados * 100f) / total);
        return progreso >= umbral;
    }

    /** JAVA-002: el curso esta realmente completo solo con temas de su version. */
    public boolean estaCursoCompletado(int idInscripcion) {
        Inscripcion i = buscarPorId(idInscripcion);
        if (i == null) return false;
        int total = contarTemasDeCursoVersion(i.idCursoVersion);
        int completados = contarTemasCompletados(idInscripcion);
        return total > 0 && completados >= total;
    }
}
