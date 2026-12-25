package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import proyectasaber.domain.OrdenDetalleEntidad;

import java.util.List;

/** Repositorio Spring Data JPA de orden_detalle. */
public interface OrdenDetalleRepository extends JpaRepository<OrdenDetalleEntidad, Integer> {

    List<OrdenDetalleEntidad> findByIdOrdenOrderByIdDetalleAsc(int idOrden);
}
