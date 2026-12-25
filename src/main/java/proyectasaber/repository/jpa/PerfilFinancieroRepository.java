package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import proyectasaber.domain.PerfilFinancieroEntidad;

import java.time.LocalDate;
import java.util.List;

/** Repositorio Spring Data JPA de perfil_financiero_creador. */
public interface PerfilFinancieroRepository extends JpaRepository<PerfilFinancieroEntidad, Integer> {

    boolean existsByIdUsuarioAndCodigoDirecto(int idUsuario, String codigoDirecto);

    @Query("select p from PerfilFinancieroEntidad p where p.proximoCorte is not null "
            + "and p.proximoCorte <= :hoy order by p.proximoCorte asc, p.idUsuario asc")
    List<PerfilFinancieroEntidad> buscarConCorteVencido(@Param("hoy") LocalDate hoy);
}
