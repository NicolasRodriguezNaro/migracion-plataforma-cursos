package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import proyectasaber.domain.Estudiante;

/** Repositorio Spring Data JPA de la tabla estudiante. */
public interface EstudianteRepository extends JpaRepository<Estudiante, Integer> {

    @Modifying
    @Transactional
    @Query("update Estudiante e set e.gradoEstudiante = :grado, "
            + "e.institucionEstudiante = :institucion where e.idEstudiante = :id")
    int actualizarCampos(@Param("id") int id,
                         @Param("grado") String grado,
                         @Param("institucion") String institucion);
}
