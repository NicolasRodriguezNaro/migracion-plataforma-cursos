package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import proyectasaber.domain.Administrador;

/** Repositorio Spring Data JPA de la tabla administrador. */
public interface AdministradorRepository extends JpaRepository<Administrador, Integer> {

    @Modifying
    @Transactional
    @Query("update Administrador a set a.cargoAdministrador = :cargo where a.idAdministrador = :id")
    int actualizarCargo(@Param("id") int id, @Param("cargo") String cargo);
}
