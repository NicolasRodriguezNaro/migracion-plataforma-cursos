package proyectasaber.config;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Component;
import proyectasaber.repository.jdbc.EsquemaVerificador;
import proyectasaber.service.SesionOralActiva;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Scheduler de las sesiones orales activas (cierres por duracion) y
 * verificacion unica del esquema al arrancar. Equivale a la parte de
 * OralSessionCleanupListener que configuraba SesionOralActiva y lanzaba
 * EsquemaVerificador a los 5 segundos.
 */
@Component
public class OralRuntime {

    private ScheduledExecutorService scheduler;

    @PostConstruct
    public void iniciar() {
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "micursos-oral-cleanup");
            t.setDaemon(true);
            return t;
        });
        SesionOralActiva.configurarScheduler(scheduler);
        // Revision unica del esquema en segundo plano; solo deja advertencias
        // en el log y no retrasa el arranque.
        scheduler.schedule(EsquemaVerificador::verificarAlArrancar, 5, TimeUnit.SECONDS);
    }

    @PreDestroy
    public void detener() {
        SesionOralActiva.configurarScheduler(null);
        if (scheduler != null) {
            scheduler.shutdownNow();
        }
    }
}
