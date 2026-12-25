package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import proyectasaber.domain.Modulo;

import java.util.List;

/**
 * Repositorio Spring Data JPA de modulo.
 */
public interface ModuloRepository extends JpaRepository<Modulo, Integer> {

    List<Modulo> findByIdCursoVersionOrderByOrdenModuloAsc(int idCursoVersion);

    @Modifying
    @Transactional
    @Query("update Modulo m set m.tituloModulo = :titulo, m.ordenModulo = :orden "
            + "where m.idModulo = :id")
    int actualizarCampos(@Param("id") int id,
                         @Param("titulo") String titulo,
                         @Param("orden") int orden);

    @Modifying
    @Transactional
    @Query("update Modulo m set m.idCursoVersion = :idCursoVersion where m.idModulo = :id")
    int asignarVersion(@Param("id") int id, @Param("idCursoVersion") int idCursoVersion);

    @Modifying
    @Transactional
    @Query(value = "UPDATE modulo SET id_curso_version = NULL WHERE id_modulo = :id", nativeQuery = true)
    int desasignarVersion(@Param("id") int id);

    @Modifying
    @Transactional
    @Query("update Modulo m set m.ordenModulo = :orden where m.idModulo = :id")
    int actualizarOrden(@Param("id") int id, @Param("orden") int orden);
}
