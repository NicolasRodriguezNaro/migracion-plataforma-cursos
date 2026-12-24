package proyectasaber.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Pool de conexiones de la aplicacion.
 *
 * La configuracion (.env / variables de entorno) sigue resolviendose con
 * ConfiguracionBD, de modo que una instalacion existente funciona sin cambios.
 * El pool reemplaza las conexiones nuevas por DriverManager que abria la
 * version anterior en cada operacion.
 */
@Configuration
public class DataSourceConfig {

    @Bean(destroyMethod = "close")
    public HikariDataSource dataSource() {
        if (!ConfiguracionBD.estaConfigurada()) {
            // La aplicacion sigue arrancando: HttpsFilter responde 503 a todo
            // hasta que exista un .env valido, igual que antes.
            System.err.println("[ConfiguracionBD] No se crea el pool de conexiones: falta un .env valido.");
            return null;
        }
        HikariConfig cfg = new HikariConfig();
        cfg.setPoolName("ProyectaSaberPool");
        cfg.setJdbcUrl(ConfiguracionBD.getUrl());
        cfg.setUsername(ConfiguracionBD.getUsuario());
        cfg.setPassword(ConfiguracionBD.getClave());
        // Todos los NOW()/CURRENT_TIMESTAMP de la sesion MySQL en UTC, igual que antes.
        cfg.setConnectionInitSql("SET time_zone = '+00:00'");
        // Si la base no responde al arrancar no se aborta el inicio: los errores
        // se informan en cada solicitud, como en la version con Tomcat.
        cfg.setInitializationFailTimeout(-1);
        cfg.setMaximumPoolSize(10);
        cfg.setMinimumIdle(2);
        cfg.setConnectionTimeout(15000);
        HikariDataSource ds = new HikariDataSource(cfg);
        Conexion.setDataSource(ds);
        return ds;
    }
}
