package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.domain.Curso;
import proyectasaber.domain.CursoVersion;
import proyectasaber.domain.Evaluacion;
import proyectasaber.domain.Inscripcion;
import proyectasaber.domain.Modulo;
import proyectasaber.domain.Pregunta;
import proyectasaber.domain.RecursoMultimedia;
import proyectasaber.domain.ReporteDesempeno;
import proyectasaber.domain.ResultadoEvaluacion;
import proyectasaber.domain.Tema;
import proyectasaber.domain.UsuarioRegistro;
import proyectasaber.domain.enums.EstadoCursoVersion;
import proyectasaber.domain.enums.Rol;
import proyectasaber.repository.jpa.CursoRepository;
import proyectasaber.repository.jpa.CursoVersionRepository;
import proyectasaber.repository.jpa.EvaluacionRepository;
import proyectasaber.repository.jpa.InscripcionRepository;
import proyectasaber.repository.jpa.ModuloRepository;
import proyectasaber.repository.jpa.PreguntaRepository;
import proyectasaber.repository.jpa.RecursoMultimediaRepository;
import proyectasaber.repository.jpa.ReporteDesempenoRepository;
import proyectasaber.repository.jpa.ResultadoEvaluacionRepository;
import proyectasaber.repository.jpa.RolSistemaRepository;
import proyectasaber.repository.jpa.TemaRepository;
import proyectasaber.repository.jpa.UsuarioRegistroRepository;
import proyectasaber.util.LogUtil;

import java.util.List;
import java.util.logging.Logger;

/**
 * Consultas de propiedad para autorizacion sobre Spring Data JPA. Conserva la
 * semantica fail-closed de AutorizacionDAO: ante cualquier error devuelve
 * null/false.
 */
@Service
public class AutorizacionJpaService {

    private static final Logger LOG = Logger.getLogger(AutorizacionJpaService.class.getName());

    private final CursoRepository cursoRepository;
    private final CursoVersionRepository cursoVersionRepository;
    private final ModuloRepository moduloRepository;
    private final TemaRepository temaRepository;
    private final EvaluacionRepository evaluacionRepository;
    private final PreguntaRepository preguntaRepository;
    private final ResultadoEvaluacionRepository resultadoRepository;
    private final InscripcionRepository inscripcionRepository;
    private final ReporteDesempenoRepository reporteRepository;
    private final RecursoMultimediaRepository recursoRepository;
    private final UsuarioRegistroRepository usuarioRepository;
    private final RolSistemaRepository rolRepository;

    public AutorizacionJpaService(CursoRepository cursoRepository,
                                  CursoVersionRepository cursoVersionRepository,
                                  ModuloRepository moduloRepository,
                                  TemaRepository temaRepository,
                                  EvaluacionRepository evaluacionRepository,
                                  PreguntaRepository preguntaRepository,
                                  ResultadoEvaluacionRepository resultadoRepository,
                                  InscripcionRepository inscripcionRepository,
                                  ReporteDesempenoRepository reporteRepository,
                                  RecursoMultimediaRepository recursoRepository,
                                  UsuarioRegistroRepository usuarioRepository,
                                  RolSistemaRepository rolRepository) {
        this.cursoRepository = cursoRepository;
        this.cursoVersionRepository = cursoVersionRepository;
        this.moduloRepository = moduloRepository;
        this.temaRepository = temaRepository;
        this.evaluacionRepository = evaluacionRepository;
        this.preguntaRepository = preguntaRepository;
        this.resultadoRepository = resultadoRepository;
        this.inscripcionRepository = inscripcionRepository;
        this.reporteRepository = reporteRepository;
        this.recursoRepository = recursoRepository;
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
    }

    public Integer docenteDeCurso(int cursoId) {
        try {
            Curso c = cursoRepository.findById(cursoId).orElse(null);
            return c != null ? c.idDocente : null;
        } catch (Exception e) {
            LogUtil.error(LOG, "AutorizacionJpaService.docenteDeCurso", e);
            return null;
        }
    }

    public Integer docenteDeVersion(int versionId) {
        try {
            CursoVersion cv = cursoVersionRepository.findById(versionId).orElse(null);
            return cv != null ? docenteDeCurso(cv.idCurso) : null;
        } catch (Exception e) {
            LogUtil.error(LOG, "AutorizacionJpaService.docenteDeVersion", e);
            return null;
        }
    }

    public Integer docenteDeModulo(int moduloId) {
        try {
            Modulo m = moduloRepository.findById(moduloId).orElse(null);
            return m != null ? docenteDeVersion(m.idCursoVersion) : null;
        } catch (Exception e) {
            LogUtil.error(LOG, "AutorizacionJpaService.docenteDeModulo", e);
            return null;
        }
    }

    public Integer docenteDeTema(int temaId) {
        try {
            Tema t = temaRepository.findById(temaId).orElse(null);
            return t != null ? docenteDeModulo(t.idModulo) : null;
        } catch (Exception e) {
            LogUtil.error(LOG, "AutorizacionJpaService.docenteDeTema", e);
            return null;
        }
    }

    public Integer docenteDeEvaluacion(int evaluacionId) {
        try {
            Evaluacion e = evaluacionRepository.findById(evaluacionId).orElse(null);
            return e != null ? docenteDeTema(e.idTema) : null;
        } catch (Exception e) {
            LogUtil.error(LOG, "AutorizacionJpaService.docenteDeEvaluacion", e);
            return null;
        }
    }

    public Integer docenteDePregunta(int preguntaId) {
        try {
            Pregunta p = preguntaRepository.findById(preguntaId).orElse(null);
            return p != null ? docenteDeEvaluacion(p.idEvaluacion) : null;
        } catch (Exception e) {
            LogUtil.error(LOG, "AutorizacionJpaService.docenteDePregunta", e);
            return null;
        }
    }

    public Integer docenteDeResultado(int resultadoId) {
        try {
            ResultadoEvaluacion r = resultadoRepository.findById(resultadoId).orElse(null);
            return r != null ? docenteDeEvaluacion(r.idEvaluacion) : null;
        } catch (Exception e) {
            LogUtil.error(LOG, "AutorizacionJpaService.docenteDeResultado", e);
            return null;
        }
    }

    public Integer docenteDeInscripcion(int inscripcionId) {
        try {
            Inscripcion i = inscripcionRepository.findById(inscripcionId).orElse(null);
            return i != null ? docenteDeVersion(i.idCursoVersion) : null;
        } catch (Exception e) {
            LogUtil.error(LOG, "AutorizacionJpaService.docenteDeInscripcion", e);
            return null;
        }
    }

    public Integer versionDeEvaluacion(int evaluacionId) {
        try {
            Evaluacion e = evaluacionRepository.findById(evaluacionId).orElse(null);
            return e != null ? versionDeTema(e.idTema) : null;
        } catch (Exception e) {
            LogUtil.error(LOG, "AutorizacionJpaService.versionDeEvaluacion", e);
            return null;
        }
    }

    public Integer versionDeTema(int temaId) {
        try {
            Tema t = temaRepository.findById(temaId).orElse(null);
            return t != null ? versionDeModulo(t.idModulo) : null;
        } catch (Exception e) {
            LogUtil.error(LOG, "AutorizacionJpaService.versionDeTema", e);
            return null;
        }
    }

    public Integer versionDeModulo(int moduloId) {
        try {
            Modulo m = moduloRepository.findById(moduloId).orElse(null);
            return m != null ? m.idCursoVersion : null;
        } catch (Exception e) {
            LogUtil.error(LOG, "AutorizacionJpaService.versionDeModulo", e);
            return null;
        }
    }

    public Integer cursoDeVersion(int versionId) {
        try {
            CursoVersion cv = cursoVersionRepository.findById(versionId).orElse(null);
            return cv != null ? cv.idCurso : null;
        } catch (Exception e) {
            LogUtil.error(LOG, "AutorizacionJpaService.cursoDeVersion", e);
            return null;
        }
    }

    public Integer docenteDeReporte(int reporteId) {
        try {
            ReporteDesempeno r = reporteRepository.findById(reporteId).orElse(null);
            return r != null ? docenteDeVersion(r.idCursoVersion) : null;
        } catch (Exception e) {
            LogUtil.error(LOG, "AutorizacionJpaService.docenteDeReporte", e);
            return null;
        }
    }

    public Integer versionDePregunta(int preguntaId) {
        try {
            Pregunta p = preguntaRepository.findById(preguntaId).orElse(null);
            return p != null ? versionDeEvaluacion(p.idEvaluacion) : null;
        } catch (Exception e) {
            LogUtil.error(LOG, "AutorizacionJpaService.versionDePregunta", e);
            return null;
        }
    }

    public Integer versionDeRecurso(int recursoId) {
        try {
            RecursoMultimedia r = recursoRepository.findById(recursoId).orElse(null);
            return r != null ? versionDeTema(r.idTema) : null;
        } catch (Exception e) {
            LogUtil.error(LOG, "AutorizacionJpaService.versionDeRecurso", e);
            return null;
        }
    }

    public Integer versionDeInscripcion(int inscripcionId) {
        try {
            Inscripcion i = inscripcionRepository.findById(inscripcionId).orElse(null);
            return i != null ? i.idCursoVersion : null;
        } catch (Exception e) {
            LogUtil.error(LOG, "AutorizacionJpaService.versionDeInscripcion", e);
            return null;
        }
    }

    public Integer estudianteDeInscripcion(int inscripcionId) {
        try {
            Inscripcion i = inscripcionRepository.findById(inscripcionId).orElse(null);
            return i != null ? i.idAprendiz : null;
        } catch (Exception e) {
            LogUtil.error(LOG, "AutorizacionJpaService.estudianteDeInscripcion", e);
            return null;
        }
    }

    public String estadoVersion(int versionId) {
        try {
            CursoVersion cv = cursoVersionRepository.findById(versionId).orElse(null);
            return cv != null && cv.estadoCursoVersion != null
                    ? cv.estadoCursoVersion.name() : null;
        } catch (Exception e) {
            LogUtil.error(LOG, "AutorizacionJpaService.estadoVersion", e);
            return null;
        }
    }

    public boolean cursoActivo(int cursoId) {
        try {
            Curso c = cursoRepository.findById(cursoId).orElse(null);
            return c != null && c.activoCurso;
        } catch (Exception e) {
            LogUtil.error(LOG, "AutorizacionJpaService.cursoActivo", e);
            return false;
        }
    }

    public boolean estudianteEnVersion(int estudianteId, int versionId) {
        try {
            return inscripcionRepository
                    .findFirstByIdAprendizAndIdCursoVersion(estudianteId, versionId)
                    .isPresent();
        } catch (Exception e) {
            LogUtil.error(LOG, "AutorizacionJpaService.estudianteEnVersion", e);
            return false;
        }
    }

    public boolean estudianteEnCursoDeDocente(int estudianteId, int docenteId) {
        try {
            return inscripcionRepository
                    .contarEstudianteEnCursoDeDocente(estudianteId, docenteId) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "AutorizacionJpaService.estudianteEnCursoDeDocente", e);
            return false;
        }
    }

    public boolean versionPerteneceACurso(int versionId, int cursoId) {
        try {
            CursoVersion cv = cursoVersionRepository.findById(versionId).orElse(null);
            return cv != null && cv.idCurso == cursoId;
        } catch (Exception e) {
            LogUtil.error(LOG, "AutorizacionJpaService.versionPerteneceACurso", e);
            return false;
        }
    }

    public boolean esColaboradorDeCurso(int idUsuario, int idCurso) {
        try {
            return rolRepository.contarColaboradorDeCurso(idUsuario, idCurso) > 0;
        } catch (Exception e) {
            LogUtil.error(LOG, "AutorizacionJpaService.esColaboradorDeCurso", e);
            return false;
        }
    }

    public Integer versionAprobadaDeCurso(int cursoId) {
        try {
            List<CursoVersion> versiones = cursoVersionRepository
                    .listarPorCursoYEstado(cursoId, EstadoCursoVersion.APROBADO);
            return versiones.isEmpty() ? null : versiones.get(0).getIdCursoVersion();
        } catch (Exception e) {
            LogUtil.error(LOG, "AutorizacionJpaService.versionAprobadaDeCurso", e);
            return null;
        }
    }

    public boolean existeUsuarioDocente(int usuarioId) {
        try {
            UsuarioRegistro u = usuarioRepository.findById(usuarioId).orElse(null);
            return u != null && u.rolUsuario == Rol.DOCENTE;
        } catch (Exception e) {
            LogUtil.error(LOG, "AutorizacionJpaService.existeUsuarioDocente", e);
            return false;
        }
    }
}
