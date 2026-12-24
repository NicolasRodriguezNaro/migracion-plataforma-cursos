package proyectasaber.config;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import proyectasaber.service.FinanzasService;
import proyectasaber.service.PersistenciaOralSpool;
import proyectasaber.service.SesionOralActiva;

import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Tareas periodicas portadas de FinanzasSchedulerListener y
 * OralSessionCleanupListener:
 * - Mantenimiento financiero cada 60 minutos (arranque a los 2 minutos).
 * - Limpieza de sesiones orales expiradas y reintento de persistencia cada 30 s.
 */
@Component
public class TareasProgramadas {

    private static final Logger LOG = Logger.getLogger(TareasProgramadas.class.getName());

    private final FinanzasService finanzasService;

    public TareasProgramadas(FinanzasService finanzasService) {
        this.finanzasService = finanzasService;
    }

    @Scheduled(fixedDelayString = "${micursos.finanzas.mantenimiento-delay-ms:3600000}",
               initialDelayString = "${micursos.finanzas.mantenimiento-initial-ms:120000}")
    public void mantenimientoFinanciero() {
        try {
            if (!ConfiguracionBD.estaConfigurada()) return;
            Map<String, Object> r = finanzasService.ejecutarMantenimiento();
            LOG.info("Mantenimiento financiero: " + r);
        } catch (Throwable t) {
            LOG.log(Level.WARNING, "Mantenimiento financiero fallo", t);
        }
    }

    @Scheduled(fixedRateString = "${micursos.oral.limpieza-ms:30000}",
               initialDelayString = "${micursos.oral.limpieza-initial-ms:30000}")
    public void limpiezaSesionesOrales() {
        try {
            SesionOralActiva.limpiarExpiradas();
            PersistenciaOralSpool.reintentarPendientes();
        } catch (Throwable t) {
            LOG.log(Level.WARNING, "Limpieza de sesiones orales fallo", t);
        }
    }
}
