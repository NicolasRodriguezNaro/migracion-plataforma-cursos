package proyectasaber.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

/**
 * Habilita las tareas programadas (@Scheduled) con un planificador propio,
 * equivalente a los listeners con ScheduledExecutorService de la version WAR.
 */
@Configuration
@EnableScheduling
public class SchedulingConfig {

    @Bean(name = "taskScheduler")
    public ThreadPoolTaskScheduler taskScheduler() {
        ThreadPoolTaskScheduler s = new ThreadPoolTaskScheduler();
        s.setPoolSize(2);
        s.setThreadNamePrefix("micursos-sched-");
        s.setDaemon(true);
        s.setWaitForTasksToCompleteOnShutdown(false);
        return s;
    }
}
