package proyectasaber.service;

import proyectasaber.domain.ContenidoAyuda;
import org.springframework.stereotype.Service;
import proyectasaber.repository.jdbc.ContenidoAyudaDAO;

import java.util.List;

/**
 * Contenido de las paginas informativas (centro de ayuda, contacto, terminos).
 */
@Service
public class ContenidoService {

    private final ContenidoAyudaDAO dao = new ContenidoAyudaDAO();

    public List<ContenidoAyuda> listarPorSeccion(String seccion) {
        return dao.listarPorSeccion(seccion);
    }
}
