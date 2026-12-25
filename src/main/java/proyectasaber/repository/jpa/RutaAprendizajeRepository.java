package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import proyectasaber.domain.RutaAprendizaje;

import java.util.List;

/**
 * Repositorio Spring Data JPA de ruta_aprendizaje.
 */
public interface RutaAprendizajeRepository extends JpaRepository<RutaAprendizaje, Integer> {

    List<RutaAprendizaje> findByIdAutodidacta(int idAutodidacta);

    @Modifying
    @Transactional
    @Query("update RutaAprendizaje r set r.nombreRutaAprendizaje = :nombre, "
            + "r.nivelRutaAprendizaje = :nivel, r.descripcionRutaAprendizaje = :descripcion, "
            + "r.idAutodidacta = :idAutodidacta where r.idRutaAprendizaje = :id")
    int actualizarCampos(@Param("id") int id,
                         @Param("nombre") String nombre,
                         @Param("nivel") int nivel,
                         @Param("descripcion") String descripcion,
                         @Param("idAutodidacta") int idAutodidacta);
}
