package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.domain.CursoEnRuta;
import proyectasaber.domain.CursoVersion;
import proyectasaber.domain.Inscripcion;
import proyectasaber.domain.RutaAprendizaje;
import proyectasaber.domain.enums.EstadoInscripcion;
import proyectasaber.repository.jpa.RutaAprendizajeRepository;
import proyectasaber.util.LogUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * Rutas de aprendizaje sobre Spring Data JPA. Conserva los nombres y la
 * semantica de RutaAprendizajeDAO para AutodidactaService.
 */
@Service
public class RutaAprendizajeService {

    private static final Logger LOG = Logger.getLogger(RutaAprendizajeService.class.getName());

    private final RutaAprendizajeRepository repository;
    private final CursoEnRutaService cursoEnRutaService;
    private final CursoVersionService versionService;
    private final InscripcionJpaService inscripcionJpaService;

    public RutaAprendizajeService(RutaAprendizajeRepository repository,
                                  CursoEnRutaService cursoEnRutaService,
                                  CursoVersionService versionService,
                                  InscripcionJpaService inscripcionJpaService) {
        this.repository = repository;
        this.cursoEnRutaService = cursoEnRutaService;
        this.versionService = versionService;
        this.inscripcionJpaService = inscripcionJpaService;
    }

    public RutaAprendizaje buscarPorId(int idRutaAprendizaje) {
        try {
            return repository.findById(idRutaAprendizaje).orElse(null);
        } catch (Exception e) {
            LogUtil.error(LOG, "RutaAprendizajeService.buscarPorId", e);
            return null;
        }
    }

    public List<RutaAprendizaje> buscarPorAutodidacta(int idAutodidacta) {
        try {
            return repository.findByIdAutodidacta(idAutodidacta);
        } catch (Exception e) {
            LogUtil.error(LOG, "RutaAprendizajeService.buscarPorAutodidacta", e);
            return new ArrayList<>();
        }
    }

    public boolean crearRutaAprendizaje(RutaAprendizaje r) {
        if (r == null) return false;
        try {
            RutaAprendizaje guardada = repository.saveAndFlush(r);
            if (guardada != null) {
                r.setIdRutaAprendizaje(guardada.getIdRutaAprendizaje());
                return true;
            }
        } catch (Exception e) {
            LogUtil.error(LOG, "RutaAprendizajeService.crearRutaAprendizaje", e);
        }
        return false;
    }

    public boolean actualizarRutaAprendizaje(RutaAprendizaje r) {
        if (r == null) return false;
        try {
            if (!repository.existsById(r.getIdRutaAprendizaje())) return false;
            int filas = repository.actualizarCampos(
                    r.getIdRutaAprendizaje(),
                    r.nombreRutaAprendizaje,
                    r.nivelRutaAprendizaje,
                    r.descripcionRutaAprendizaje,
                    r.idAutodidacta);
            return filas > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "RutaAprendizajeService.actualizarRutaAprendizaje", e);
            return false;
        }
    }

    public boolean eliminarRutaAprendizaje(int idRutaAprendizaje) {
        try {
            if (!repository.existsById(idRutaAprendizaje)) return false;
            repository.deleteById(idRutaAprendizaje);
            return true;
        } catch (Exception e) {
            LogUtil.error(LOG, "RutaAprendizajeService.eliminarRutaAprendizaje", e);
            return false;
        }
    }

    public float calcularAvanceRutaAprendizaje(int idRutaAprendizaje, int idAutodidacta) {
        List<CursoEnRuta> cursos = cursoEnRutaService.buscarPorRutaAprendizaje(idRutaAprendizaje);
        if (cursos.isEmpty()) return 0f;
        int completados = 0;
        for (CursoEnRuta ce : cursos) {
            CursoVersion cv = versionService.obtenerVersionAprobadaCurso(ce.idCurso);
            if (cv == null) {
                List<CursoVersion> versiones = versionService.buscarPorCurso(ce.idCurso);
                if (!versiones.isEmpty()) cv = versiones.get(0);
            }
            if (cv != null) {
                Inscripcion ins = inscripcionJpaService.buscarPorAprendizYCursoVersion(
                        idAutodidacta, cv.getIdCursoVersion());
                if (ins != null && ins.estadoInscripcion == EstadoInscripcion.COMPLETADO) {
                    completados++;
                }
            }
        }
        return Math.round((completados * 100f) / cursos.size());
    }

    public List<CursoEnRuta> obtenerSecuenciaRutaAprendizaje(int idRutaAprendizaje) {
        return cursoEnRutaService.buscarPorRutaAprendizaje(idRutaAprendizaje);
    }
}
