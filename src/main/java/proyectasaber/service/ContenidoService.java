package proyectasaber.service;

import org.springframework.stereotype.Service;
import proyectasaber.domain.ContenidoAyuda;
import proyectasaber.repository.jpa.ContenidoAyudaRepository;

import java.util.ArrayList;
import java.util.List;

/**
 * Contenido de las paginas informativas (centro de ayuda, contacto, terminos).
 */
@Service
public class ContenidoService {

    private final ContenidoAyudaRepository repository;
    private final ContenidoAyudaInitializer inicializador;

    public ContenidoService(ContenidoAyudaRepository repository,
                            ContenidoAyudaInitializer inicializador) {
        this.repository = repository;
        this.inicializador = inicializador;
    }

    public List<ContenidoAyuda> listarPorSeccion(String seccion) {
        inicializador.asegurar();
        List<ContenidoAyuda> lista = new ArrayList<>();
        if (seccion == null || seccion.trim().isEmpty()) return lista;
        try {
            lista = repository.listarActivosPorSeccion(seccion.trim().toUpperCase());
        } catch (Exception e) {
            System.err.println("Error leyendo centro_ayuda: " + e.getMessage());
        }
        return lista;
    }
}
