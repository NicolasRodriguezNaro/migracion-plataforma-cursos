package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import proyectasaber.domain.Pregunta;

import java.util.List;

/**
 * Repositorio Spring Data JPA de pregunta.
 */
public interface PreguntaRepository extends JpaRepository<Pregunta, Integer> {

    @Query("select p from Pregunta p where p.idEvaluacion = :idEvaluacion")
    List<Pregunta> buscarPorEvaluacion(@Param("idEvaluacion") int idEvaluacion);

    /** Actualizacion atomica de los campos editables (incluido el TEXT de opciones). */
    @Modifying
    @Transactional
    @Query("update Pregunta p set p.enunciadoPregunta = :enunciado, "
            + "p.opcionesPreguntaDb = :opciones, "
            + "p.respuestaCorrectaPregunta = :respuesta where p.idPregunta = :id")
    int actualizarCampos(@Param("id") int id,
                         @Param("enunciado") String enunciado,
                         @Param("opciones") String opciones,
                         @Param("respuesta") String respuesta);

    @Modifying
    @Transactional
    @Query("update Pregunta p set p.idEvaluacion = :idEvaluacion where p.idPregunta = :id")
    int asignarEvaluacion(@Param("id") int id, @Param("idEvaluacion") int idEvaluacion);

    @Modifying
    @Transactional
    @Query(value = "UPDATE pregunta SET id_evaluacion = NULL WHERE id_pregunta = :id", nativeQuery = true)
    int desasignarEvaluacion(@Param("id") int id);
}
