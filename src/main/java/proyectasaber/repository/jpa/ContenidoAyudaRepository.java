package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import proyectasaber.domain.ContenidoAyuda;

import java.util.List;

/**
 * Repositorio Spring Data JPA de centro_ayuda.
 */
public interface ContenidoAyudaRepository extends JpaRepository<ContenidoAyuda, Integer> {

    @Query("select c from ContenidoAyuda c "
            + "where c.seccion = :seccion and c.activo = true "
            + "order by c.orden asc, c.idContenido asc")
    List<ContenidoAyuda> listarActivosPorSeccion(@Param("seccion") String seccion);
}
