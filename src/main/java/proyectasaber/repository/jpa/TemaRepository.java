package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import proyectasaber.domain.Tema;

import java.util.List;

/**
 * Repositorio Spring Data JPA de tema.
 */
public interface TemaRepository extends JpaRepository<Tema, Integer> {

    List<Tema> findByIdModuloOrderByOrdenTemaAsc(int idModulo);

    @Modifying
    @Transactional
    @Query("update Tema t set t.tituloTema = :titulo, t.contenidoTema = :contenido, "
            + "t.ordenTema = :orden where t.idTema = :id")
    int actualizarCampos(@Param("id") int id,
                         @Param("titulo") String titulo,
                         @Param("contenido") String contenido,
                         @Param("orden") int orden);

    @Modifying
    @Transactional
    @Query("update Tema t set t.idModulo = :idModulo where t.idTema = :id")
    int asignarModulo(@Param("id") int id, @Param("idModulo") int idModulo);

    @Modifying
    @Transactional
    @Query(value = "UPDATE tema SET id_modulo = NULL WHERE id_tema = :id", nativeQuery = true)
    int desasignarModulo(@Param("id") int id);

    @Modifying
    @Transactional
    @Query("update Tema t set t.ordenTema = :orden where t.idTema = :id")
    int actualizarOrden(@Param("id") int id, @Param("orden") int orden);
}
