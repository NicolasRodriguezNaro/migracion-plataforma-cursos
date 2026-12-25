package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.repository.jpa.CertificadoRepository;
import proyectasaber.repository.jpa.CursoRepository;
import proyectasaber.repository.jpa.InscripcionRepository;
import proyectasaber.repository.jpa.UsuarioRegistroRepository;

/**
 * Indicadores globales del sistema para el resumen del administrador (CU-048).
 * Solo lectura; si una consulta falla su contador queda en cero.
 */
@Service
public class ResumenGlobalJpaService {

    public static class Resumen {
        public int usuarios;
        public int cursosActivos;
        public int inscripciones;
        public int certificados;
    }

    private final UsuarioRegistroRepository usuarioRepository;
    private final CursoRepository cursoRepository;
    private final InscripcionRepository inscripcionRepository;
    private final CertificadoRepository certificadoRepository;

    public ResumenGlobalJpaService(UsuarioRegistroRepository usuarioRepository,
                                   CursoRepository cursoRepository,
                                   InscripcionRepository inscripcionRepository,
                                   CertificadoRepository certificadoRepository) {
        this.usuarioRepository = usuarioRepository;
        this.cursoRepository = cursoRepository;
        this.inscripcionRepository = inscripcionRepository;
        this.certificadoRepository = certificadoRepository;
    }

    public Resumen obtener() {
        Resumen r = new Resumen();
        r.usuarios = contar(() -> usuarioRepository.count());
        r.cursosActivos = contar(() -> cursoRepository.contarCursosActivosGlobal());
        r.inscripciones = contar(() -> inscripcionRepository.count());
        r.certificados = contar(() -> certificadoRepository.count());
        return r;
    }

    private int contar(Conteo conteo) {
        try {
            return (int) conteo.contar();
        } catch (Exception e) {
            System.err.println("Error en resumen global: " + e.getMessage());
            return 0;
        }
    }

    @FunctionalInterface
    private interface Conteo {
        long contar();
    }
}
