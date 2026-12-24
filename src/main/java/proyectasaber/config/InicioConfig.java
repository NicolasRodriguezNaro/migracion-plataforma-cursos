package proyectasaber.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import proyectasaber.security.SesionCookie;

import java.util.logging.Logger;

/**
 * Tareas de arranque que antes hacia InicializadorConfig (ServletContextListener).
 * La carga del .env ocurre al crear el DataSource; aqui solo se advierte del estado.
 */
@Component
public class InicioConfig implements ApplicationRunner {

    private static final Logger LOG = Logger.getLogger("MiCurosSof.Seguridad");

    @Override
    public void run(ApplicationArguments args) {
        ConfiguracionBD.validarConfiguracionProxy();
        if (!ConfiguracionBD.estaConfigurada()) {
            System.err.println("[ConfiguracionBD] No se encontro un .env valido. "
                    + "La aplicacion respondera 503 hasta configurarlo.");
        }
        if (SesionCookie.devHttpLocalHabilitado()) {
            LOG.warning("-D" + SesionCookie.PROP_DEV_HTTP_LOCAL + "=true: se permite iniciar sesion"
                    + " por HTTP desde localhost. Use esta opcion solo en desarrollo.");
        }
    }
}
