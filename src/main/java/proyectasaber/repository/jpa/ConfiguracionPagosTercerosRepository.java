package proyectasaber.repository.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import proyectasaber.domain.ConfiguracionPagosTercerosEntidad;

/** Repositorio Spring Data JPA de configuracion_pagos_terceros. */
public interface ConfiguracionPagosTercerosRepository
        extends JpaRepository<ConfiguracionPagosTercerosEntidad, Integer> {
}
