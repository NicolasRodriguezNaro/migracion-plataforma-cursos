package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import proyectasaber.domain.Evaluacion;

import java.util.List;

/**
 * Repositorio Spring Data JPA de evaluacion (con herencia JOINED hacia
 * evaluacion_escrita y evaluacion_oral).
 */
public interface EvaluacionRepository extends JpaRepository<Evaluacion, Integer> {

    @Query("select e from Evaluacion e where e.idTema = :idTema")
    List<Evaluacion> buscarPorTema(@Param("idTema") int idTema);

    /** Ids de evaluaciones de todos los temas de una version de curso. */
    @Query(value = "SELECT ev.id_evaluacion FROM evaluacion ev "
            + "INNER JOIN tema t ON ev.id_tema = t.id_tema "
            + "INNER JOIN modulo m ON t.id_modulo = m.id_modulo "
            + "WHERE m.id_curso_version = :idCursoVersion", nativeQuery = true)
    List<Integer> buscarIdsPorCursoVersion(@Param("idCursoVersion") int idCursoVersion);

    @Modifying
    @Transactional
    @Query(value = "UPDATE evaluacion SET instrucciones_evaluacion = :instrucciones, "
            + "id_tema = :idTema WHERE id_evaluacion = :id", nativeQuery = true)
    int actualizarDatosBase(@Param("id") int id,
                            @Param("instrucciones") String instrucciones,
                            @Param("idTema") int idTema);

    @Modifying
    @Transactional
    @Query(value = "UPDATE evaluacion SET id_tema = :idTema WHERE id_evaluacion = :id", nativeQuery = true)
    int asignarTema(@Param("id") int id, @Param("idTema") int idTema);

    @Modifying
    @Transactional
    @Query(value = "UPDATE evaluacion SET id_tema = NULL WHERE id_evaluacion = :id", nativeQuery = true)
    int desasignarTema(@Param("id") int id);

    @Modifying
    @Transactional
    @Query(value = "DELETE FROM evaluacion WHERE id_evaluacion = :id", nativeQuery = true)
    int eliminarPorId(@Param("id") int id);
}
