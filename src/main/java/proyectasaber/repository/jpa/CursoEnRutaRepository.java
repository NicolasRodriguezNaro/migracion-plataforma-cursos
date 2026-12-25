package proyectasaber.repository.jpa;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import proyectasaber.domain.CursoEnRuta;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio Spring Data JPA de curso_en_ruta.
 */
public interface CursoEnRutaRepository extends JpaRepository<CursoEnRuta, Integer> {

    List<CursoEnRuta> findByIdRutaAprendizajeOrderByOrdenCursoEnRutaAsc(int idRutaAprendizaje);

    boolean existsByIdRutaAprendizajeAndIdCurso(int idRutaAprendizaje, int idCurso);

    @Query("select coalesce(max(c.ordenCursoEnRuta), 0) from CursoEnRuta c "
            + "where c.idRutaAprendizaje = :ruta")
    int maxOrden(@Param("ruta") int idRutaAprendizaje);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CursoEnRuta c where c.idCursoEnRuta = :id")
    Optional<CursoEnRuta> buscarPorIdBloqueado(@Param("id") int idCursoEnRuta);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CursoEnRuta c where c.idRutaAprendizaje = :ruta "
            + "order by c.ordenCursoEnRuta asc, c.idCursoEnRuta asc")
    List<CursoEnRuta> buscarPorRutaBloqueado(@Param("ruta") int idRutaAprendizaje);

    /** Desplaza ordenes desde un punto, de mayor a menor para no chocar con la clave unica. */
    @Modifying
    @Transactional
    @Query(value = "UPDATE curso_en_ruta SET orden_curso_en_ruta = orden_curso_en_ruta + 1 "
            + "WHERE id_ruta_aprendizaje = :ruta AND orden_curso_en_ruta >= :desde "
            + "ORDER BY orden_curso_en_ruta DESC", nativeQuery = true)
    int desplazarDesde(@Param("ruta") int idRutaAprendizaje, @Param("desde") int desde);

    /** Desplaza temporalmente todas las filas para reordenar sin chocar con la clave unica. */
    @Modifying
    @Transactional
    @Query(value = "UPDATE curso_en_ruta SET orden_curso_en_ruta = orden_curso_en_ruta + :offset "
            + "WHERE id_ruta_aprendizaje = :ruta ORDER BY orden_curso_en_ruta DESC", nativeQuery = true)
    int desplazarTodas(@Param("ruta") int idRutaAprendizaje, @Param("offset") int offset);

    @Modifying
    @Transactional
    @Query(value = "UPDATE curso_en_ruta SET orden_curso_en_ruta = :orden "
            + "WHERE id_curso_en_ruta = :id", nativeQuery = true)
    int actualizarOrden(@Param("id") int idCursoEnRuta, @Param("orden") int orden);

    @Modifying
    @Transactional
    @Query("delete from CursoEnRuta c where c.idRutaAprendizaje = :ruta")
    int eliminarPorRuta(@Param("ruta") int idRutaAprendizaje);
}
