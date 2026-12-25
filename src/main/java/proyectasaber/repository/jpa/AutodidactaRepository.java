package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import proyectasaber.domain.Autodidacta;

/** Repositorio Spring Data JPA de la tabla autodidacta. */
public interface AutodidactaRepository extends JpaRepository<Autodidacta, Integer> {

    @Modifying
    @Transactional
    @Query("update Autodidacta a set a.cargoAutodidacta = :cargo, "
            + "a.areaInteresAutodidacta = :area where a.idAutodidacta = :id")
    int actualizarCampos(@Param("id") int id,
                         @Param("cargo") String cargo,
                         @Param("area") String area);
}
