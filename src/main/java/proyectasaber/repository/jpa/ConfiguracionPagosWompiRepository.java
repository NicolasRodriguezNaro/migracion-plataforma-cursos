package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import proyectasaber.domain.ConfiguracionPagosWompi;

import java.util.Optional;

/**
 * Repositorio Spring Data JPA de servicio_pagos_wompi.
 */
public interface ConfiguracionPagosWompiRepository extends JpaRepository<ConfiguracionPagosWompi, Integer> {

    Optional<ConfiguracionPagosWompi> findFirstByOrderByIdServicioPagosWompiAsc();
}
