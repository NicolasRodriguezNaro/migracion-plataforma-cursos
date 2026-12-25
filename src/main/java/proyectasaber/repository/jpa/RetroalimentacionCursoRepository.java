package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import proyectasaber.domain.RetroalimentacionCurso;

import java.util.Optional;

/**
 * Repositorio Spring Data JPA de retroalimentacion_curso.
 * La tabla tiene un indice unico por id_inscripcion, igual que el LIMIT 1 del DAO.
 */
public interface RetroalimentacionCursoRepository extends JpaRepository<RetroalimentacionCurso, Integer> {

    Optional<RetroalimentacionCurso> findByIdInscripcion(int idInscripcion);
}
