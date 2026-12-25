package proyectasaber.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import proyectasaber.repository.jpa.IntentoLoginRepository;

import java.sql.SQLException;
import java.util.List;

/**
 * Limite de intentos de login persistido en MySQL. Conserva la semantica y las
 * consultas SQL de IntentoLoginDAO (reloj de BD, transaccion unica para los
 * tres contadores y fallo cerrado ante errores).
 */
@Service
public class IntentoLoginService {

    private final IntentoLoginRepository repository;
    private final TransactionTemplate tx;

    public IntentoLoginService(IntentoLoginRepository repository,
                               PlatformTransactionManager transactionManager) {
        this.repository = repository;
        this.tx = new TransactionTemplate(transactionManager);
    }

    public boolean estaBloqueado(String clave, int maxIntentos, long ventanaMs)
            throws SQLException {
        if (clave == null || clave.isEmpty()) return false;
        try {
            return estaBloqueadoInterno(clave, maxIntentos, ventanaMs);
        } catch (Exception e) {
            throw comoSql(e);
        }
    }

    public void registrarFallo(String clave, long ventanaMs) throws SQLException {
        if (clave == null || clave.isEmpty()) return;
        try {
            repository.registrarFallo(clave, Math.max(1L, ventanaMs / 1000L));
        } catch (Exception e) {
            throw comoSql(e);
        }
    }

    public boolean registrarFallosYEstaBloqueado(String claveLocal, String claveCuenta,
            String claveIp, int maxLocal, int maxCuenta, int maxIp, long ventanaMs)
            throws SQLException {
        long ventanaSeg = Math.max(1L, ventanaMs / 1000L);
        try {
            Boolean bloqueado = tx.execute(status -> {
                registrarSiClave(claveLocal, ventanaSeg);
                registrarSiClave(claveCuenta, ventanaSeg);
                registrarSiClave(claveIp, ventanaSeg);
                try {
                    return estaBloqueadoInterno(claveLocal, maxLocal, ventanaMs)
                            || estaBloqueadoInterno(claveCuenta, maxCuenta, ventanaMs)
                            || estaBloqueadoInterno(claveIp, maxIp, ventanaMs);
                } catch (SQLException e) {
                    throw new RuntimeException(e);
                }
            });
            return Boolean.TRUE.equals(bloqueado);
        } catch (Exception e) {
            throw comoSql(e);
        }
    }

    public void limpiar(String clave) {
        if (clave == null || clave.isEmpty()) return;
        try {
            repository.eliminarPorClave(clave);
        } catch (Exception e) {
            System.err.println("[IntentoLogin] No se pudo limpiar el intento: " + e.getMessage());
        }
    }

    public void limpiarAntiguos(long antiguedadMs) {
        long antiguedadSeg = Math.max(1L, antiguedadMs / 1000L);
        try {
            repository.eliminarAntiguos(antiguedadSeg);
        } catch (Exception e) {
            System.err.println("[IntentoLogin] No se pudo limpiar intentos antiguos: "
                    + e.getMessage());
        }
    }

    private void registrarSiClave(String clave, long ventanaSeg) {
        if (clave != null && !clave.isEmpty()) {
            repository.registrarFallo(clave, ventanaSeg);
        }
    }

    private boolean estaBloqueadoInterno(String clave, int maxIntentos, long ventanaMs)
            throws SQLException {
        if (clave == null || clave.isEmpty()) return false;
        List<Object[]> filas = repository.estado(clave);
        if (filas.isEmpty()) return false;
        Object[] fila = filas.get(0);
        int intentos = ((Number) fila[0]).intValue();
        if (fila[1] == null) return false;
        long segundos = ((Number) fila[1]).longValue();
        if (segundos < 0) return false;
        if (segundos > ventanaMs / 1000L) return false;
        return intentos >= maxIntentos;
    }

    private static SQLException comoSql(Exception e) {
        if (e instanceof SQLException sql) return sql;
        Throwable causa = e.getCause();
        if (causa instanceof SQLException sql) return sql;
        return new SQLException(e.getMessage(), e);
    }
}
