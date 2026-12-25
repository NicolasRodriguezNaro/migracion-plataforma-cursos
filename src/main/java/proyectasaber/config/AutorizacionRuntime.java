package proyectasaber.config;

import org.springframework.stereotype.Component;
import proyectasaber.security.Autorizacion;
import proyectasaber.service.AutorizacionJpaService;

/**
 * Conecta la utilidad estatica Autorizacion con el servicio JPA de consultas
 * de propiedad al arrancar la aplicacion.
 */
@Component
public class AutorizacionRuntime {

    public AutorizacionRuntime(AutorizacionJpaService autorizacionJpaService) {
        Autorizacion.configurar(autorizacionJpaService);
    }
}
