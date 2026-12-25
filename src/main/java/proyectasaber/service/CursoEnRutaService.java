package proyectasaber.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import proyectasaber.domain.CursoEnRuta;
import proyectasaber.repository.jpa.CursoEnRutaRepository;
import proyectasaber.util.LogUtil;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * Cursos dentro de una ruta de aprendizaje sobre Spring Data JPA.
 * Conserva la semantica transaccional de CursoEnRutaDAO: alta con
 * desplazamiento de ordenes, reordenamiento con bloqueo y clave unica, y
 * reemplazo completo de la secuencia.
 */
@Service
public class CursoEnRutaService {

    private static final Logger LOG = Logger.getLogger(CursoEnRutaService.class.getName());

    private final CursoEnRutaRepository repository;
    private final TransactionTemplate tx;

    public CursoEnRutaService(CursoEnRutaRepository repository,
                              PlatformTransactionManager transactionManager) {
        this.repository = repository;
        this.tx = new TransactionTemplate(transactionManager);
    }

    public CursoEnRuta buscarPorId(int idCursoEnRuta) {
        try {
            return repository.findById(idCursoEnRuta).orElse(null);
        } catch (Exception e) {
            LogUtil.error(LOG, "CursoEnRutaService.buscarPorId", e);
            return null;
        }
    }

    public List<CursoEnRuta> buscarPorRutaAprendizaje(int idRutaAprendizaje) {
        try {
            return repository.findByIdRutaAprendizajeOrderByOrdenCursoEnRutaAsc(idRutaAprendizaje);
        } catch (Exception e) {
            LogUtil.error(LOG, "CursoEnRutaService.buscarPorRutaAprendizaje", e);
            return new ArrayList<>();
        }
    }

    public boolean existeCursoEnRuta(int idRutaAprendizaje, int idCurso) {
        try {
            return repository.existsByIdRutaAprendizajeAndIdCurso(idRutaAprendizaje, idCurso);
        } catch (Exception e) {
            LogUtil.error(LOG, "CursoEnRutaService.existeCursoEnRuta", e);
            return false;
        }
    }

    public boolean crearCursoEnRuta(CursoEnRuta c) {
        if (c == null || c.idRutaAprendizaje <= 0 || c.idCurso <= 0) return false;
        try {
            Boolean ok = tx.execute(status -> {
                if (repository.existsByIdRutaAprendizajeAndIdCurso(c.idRutaAprendizaje, c.idCurso)) {
                    return false;
                }
                int maximo = repository.maxOrden(c.idRutaAprendizaje);
                int orden = Math.max(1, Math.min(c.ordenCursoEnRuta, maximo + 1));
                repository.desplazarDesde(c.idRutaAprendizaje, orden);
                c.ordenCursoEnRuta = orden;
                repository.saveAndFlush(c);
                return true;
            });
            return Boolean.TRUE.equals(ok);
        } catch (Exception e) {
            LogUtil.error(LOG, "CursoEnRutaService.crearCursoEnRuta", e);
            return false;
        }
    }

    public boolean asignarCursoEnRuta(int idRutaAprendizaje, int idCurso, int ordenCursoEnRuta) {
        CursoEnRuta c = new CursoEnRuta();
        c.idRutaAprendizaje = idRutaAprendizaje;
        c.idCurso = idCurso;
        c.ordenCursoEnRuta = ordenCursoEnRuta;
        return crearCursoEnRuta(c);
    }

    public boolean desasignarCursoEnRuta(int idRutaAprendizaje) {
        try {
            return repository.eliminarPorRuta(idRutaAprendizaje) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "CursoEnRutaService.desasignarCursoEnRuta", e);
            return false;
        }
    }

    public boolean cambiarOrdenCursoEnRuta(int idCursoEnRuta, int nuevoOrdenCursoEnRuta) {
        try {
            Boolean ok = tx.execute(status -> {
                Optional<CursoEnRuta> opt = repository.buscarPorIdBloqueado(idCursoEnRuta);
                if (opt.isEmpty()) return false;
                int rutaId = opt.get().idRutaAprendizaje;

                List<CursoEnRuta> actuales = repository.buscarPorRutaBloqueado(rutaId);
                List<Integer> ids = new ArrayList<>();
                for (CursoEnRuta c : actuales) ids.add(c.getIdCursoEnRuta());
                if (!ids.remove(Integer.valueOf(idCursoEnRuta))) return false;

                int destino = Math.max(1, Math.min(nuevoOrdenCursoEnRuta, ids.size() + 1));
                ids.add(destino - 1, idCursoEnRuta);

                // Offset temporal para que la actualizacion final no choque con
                // la clave unica (id_ruta_aprendizaje, orden_curso_en_ruta).
                int offset = repository.maxOrden(rutaId) + 1000;
                repository.desplazarTodas(rutaId, offset);

                int orden = 1;
                for (Integer id : ids) {
                    repository.actualizarOrden(id, orden++);
                }
                return true;
            });
            return Boolean.TRUE.equals(ok);
        } catch (Exception e) {
            LogUtil.error(LOG, "CursoEnRutaService.cambiarOrdenCursoEnRuta", e);
            return false;
        }
    }

    public boolean eliminarCursoEnRuta(int idCursoEnRuta) {
        try {
            if (!repository.existsById(idCursoEnRuta)) return false;
            repository.deleteById(idCursoEnRuta);
            return true;
        } catch (Exception e) {
            LogUtil.error(LOG, "CursoEnRutaService.eliminarCursoEnRuta", e);
            return false;
        }
    }

    public boolean reemplazarCursosDeRuta(int idRutaAprendizaje, List<Integer> idsCursos) {
        try {
            Boolean ok = tx.execute(status -> {
                repository.eliminarPorRuta(idRutaAprendizaje);

                // Se descartan repeticiones conservando el orden de la primera aparicion.
                LinkedHashSet<Integer> unicos = new LinkedHashSet<>();
                if (idsCursos != null) {
                    for (Integer idCurso : idsCursos) {
                        if (idCurso != null && idCurso > 0) unicos.add(idCurso);
                    }
                }
                List<CursoEnRuta> nuevas = new ArrayList<>();
                int orden = 1;
                for (Integer idCurso : unicos) {
                    CursoEnRuta c = new CursoEnRuta();
                    c.ordenCursoEnRuta = orden++;
                    c.idRutaAprendizaje = idRutaAprendizaje;
                    c.idCurso = idCurso;
                    nuevas.add(c);
                }
                if (!nuevas.isEmpty()) repository.saveAll(nuevas);
                repository.flush();
                return true;
            });
            return Boolean.TRUE.equals(ok);
        } catch (Exception e) {
            LogUtil.error(LOG, "CursoEnRutaService.reemplazarCursosDeRuta", e);
            return false;
        }
    }
}
