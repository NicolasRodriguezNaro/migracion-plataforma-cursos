package proyectasaber.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import proyectasaber.repository.jpa.IntentoLoginRepository;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Limite de frecuencia atomico para acciones publicas que envian correo.
 * Conserva la transaccion con bloqueo (SELECT ... FOR UPDATE sobre claves
 * ordenadas) y el rollback cuando no se permite la accion, como
 * LimiteAccionDAO.
 */
@Service
public class LimiteAccionService {

    private static final class Regla {
        final String clave;
        final int max;
        final long ventanaMs;
        final long intervaloMinMs;

        Regla(String clave, int max, long ventanaMs, long intervaloMinMs) {
            this.clave = clave;
            this.max = max;
            this.ventanaMs = ventanaMs;
            this.intervaloMinMs = intervaloMinMs;
        }
    }

    private final IntentoLoginRepository repository;
    private final TransactionTemplate tx;

    public LimiteAccionService(IntentoLoginRepository repository,
                               PlatformTransactionManager transactionManager) {
        this.repository = repository;
        this.tx = new TransactionTemplate(transactionManager);
    }

    public boolean permitirYRegistrar(String claveEmail, int maxEmail,
            long ventanaEmail, long intervaloEmail,
            String claveIp, int maxIp, long ventanaIp) throws SQLException {
        if (claveEmail == null || claveEmail.isEmpty()
                || claveIp == null || claveIp.isEmpty()) {
            return false;
        }
        List<Regla> reglas = new ArrayList<>();
        reglas.add(new Regla(claveEmail, maxEmail, ventanaEmail, intervaloEmail));
        reglas.add(new Regla(claveIp, maxIp, ventanaIp, 0L));
        // Orden estable para que dos transacciones bloqueen en el mismo orden.
        reglas.sort(Comparator.comparing(r -> r.clave));

        try {
            Boolean permitido = tx.execute(status -> {
                for (Regla r : reglas) {
                    repository.insertarSiFalta(r.clave);
                }

                boolean okTodas = true;
                for (Regla r : reglas) {
                    List<Object[]> filas = repository.estadoBloqueado(r.clave);
                    int intentos = 0;
                    long segundos = Long.MAX_VALUE;
                    if (!filas.isEmpty()) {
                        Object[] fila = filas.get(0);
                        intentos = ((Number) fila[0]).intValue();
                        if (fila[1] != null) segundos = ((Number) fila[1]).longValue();
                    }
                    if (segundos < 0) segundos = 0;

                    boolean ok;
                    if (intentos <= 0) {
                        // Fila recien creada por INSERT IGNORE: es el primer
                        // intento y no debe quedar bloqueado por el intervalo.
                        ok = true;
                    } else if (r.intervaloMinMs > 0
                            && segundos < r.intervaloMinMs / 1000L) {
                        ok = false;
                    } else if (segundos > r.ventanaMs / 1000L) {
                        ok = true;
                    } else {
                        ok = intentos < r.max;
                    }
                    if (!ok) {
                        okTodas = false;
                        break;
                    }
                }

                if (!okTodas) {
                    // Equivale al rollback() del DAO cuando no se permite.
                    status.setRollbackOnly();
                    return false;
                }

                for (Regla r : reglas) {
                    repository.registrarIntento(r.clave, Math.max(1L, r.ventanaMs / 1000L));
                }
                return true;
            });
            return Boolean.TRUE.equals(permitido);
        } catch (Exception e) {
            if (e instanceof SQLException sql) throw sql;
            if (e.getCause() instanceof SQLException sql) throw sql;
            throw new SQLException(e.getMessage(), e);
        }
    }
}
