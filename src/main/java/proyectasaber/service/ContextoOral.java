package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.domain.Evaluacion;
import proyectasaber.domain.Modulo;
import proyectasaber.domain.Tema;
import proyectasaber.repository.jpa.EvaluacionRepository;

/** Contexto academico que se envia a Gemini para la entrevista y la calificacion. */
@Service
public class ContextoOral {

    private final EvaluacionRepository evaluacionRepository;
    private final TemaService temaService;
    private final ModuloService moduloService;
    private final CursoVersionService cursoVersionService;

    public ContextoOral(EvaluacionRepository evaluacionRepository,
                        TemaService temaService,
                        ModuloService moduloService,
                        CursoVersionService cursoVersionService) {
        this.evaluacionRepository = evaluacionRepository;
        this.temaService = temaService;
        this.moduloService = moduloService;
        this.cursoVersionService = cursoVersionService;
    }

    public String construir(int evaluacionOralId) {
        Evaluacion e = evaluacionRepository.findById(evaluacionOralId).orElse(null);
        if (e == null) return "";
        Tema t = temaService.buscarPorId(e.idTema);
        Modulo m = t != null ? moduloService.buscarPorId(t.idModulo) : null;
        StringBuilder sb = new StringBuilder();
        if (m != null) {
            String contextoCurso = cursoVersionService.obtenerContextoIACursoVersion(m.idCursoVersion);
            if (esTexto(contextoCurso)) sb.append(contextoCurso);
            if (esTexto(m.tituloModulo)) sb.append("Modulo: ").append(m.tituloModulo.trim()).append("\n");
        }
        if (t != null) {
            if (esTexto(t.tituloTema)) sb.append("Tema: ").append(t.tituloTema.trim()).append("\n");
            if (esTexto(t.contenidoTema)) {
                String contenido = t.contenidoTema.trim();
                if (contenido.length() > 4000) contenido = contenido.substring(0, 4000) + "...";
                sb.append("Contenido del tema:\n").append(contenido).append("\n");
            }
        }
        if (e != null && esTexto(e.instruccionesEvaluacion)) {
            sb.append("Instrucciones de la evaluacion: ").append(e.instruccionesEvaluacion.trim()).append("\n");
        }
        return sb.toString();
    }

    private static boolean esTexto(String s) {
        return s != null && !s.trim().isEmpty();
    }
}
