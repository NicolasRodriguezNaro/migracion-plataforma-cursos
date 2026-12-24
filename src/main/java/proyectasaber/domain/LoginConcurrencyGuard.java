package proyectasaber.domain;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

/**
 * JAVA-003 (auditoria 9): limita la concurrencia de PBKDF2 sin bloquear
 * cuentas. Hay un limite global para proteger el CPU y uno por IP para que
 * una sola direccion no ocupe todos los permisos. Si no se consigue permiso
 * dentro de la espera, el login responde 429/5 y puede reintentar.
 */
public final class LoginConcurrencyGuard {

    private static final int PERMISOS_GLOBALES = Math.max(1,
            Math.min(4, Runtime.getRuntime().availableProcessors()));
    private static final long ESPERA_MS = 3000L;
    private static final int MAX_IPS = 4096;

    // Semaforos no justos: una solicitud legitima que llega tarde puede
    // colarse cuando se libera un permiso, en lugar de quedar detras de una
    // rafaga de atacantes. El limite global sigue acotando el CPU.
    private static final Semaphore GLOBAL = new Semaphore(PERMISOS_GLOBALES, false);
    private static final ConcurrentHashMap<String, Semaphore> POR_IP =
            new ConcurrentHashMap<>();

    private LoginConcurrencyGuard() {
    }

    public static Token adquirir(String ip) {
        String clave = (ip == null || ip.trim().isEmpty()) ? "desconocida" : ip.trim();
        limpiarSiGrande();
        Semaphore ipSem = POR_IP.computeIfAbsent(clave, k -> new Semaphore(1, false));
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(ESPERA_MS);
        boolean ipOk = false;
        boolean globalOk = false;
        try {
            ipOk = ipSem.tryAcquire(restante(deadline), TimeUnit.NANOSECONDS);
            if (!ipOk) return null;
            globalOk = GLOBAL.tryAcquire(restante(deadline), TimeUnit.NANOSECONDS);
            if (!globalOk) return null;
            return new Token(clave, ipSem);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        } finally {
            if (ipOk && !globalOk) ipSem.release();
        }
    }

    public static void liberar(Token token) {
        if (token == null) return;
        try {
            GLOBAL.release();
        } finally {
            token.ipSem.release();
            POR_IP.computeIfPresent(token.ip, (k, v) ->
                    (v.availablePermits() == 1 && !v.hasQueuedThreads()) ? null : v);
        }
    }

    private static long restante(long deadline) {
        long restante = deadline - System.nanoTime();
        return restante > 0L ? restante : 0L;
    }

    private static void limpiarSiGrande() {
        if (POR_IP.size() <= MAX_IPS) return;
        POR_IP.entrySet().removeIf(e -> {
            Semaphore s = e.getValue();
            return s.availablePermits() == 1 && !s.hasQueuedThreads();
        });
    }

    public static final class Token {
        private final String ip;
        private final Semaphore ipSem;

        private Token(String ip, Semaphore ipSem) {
            this.ip = ip;
            this.ipSem = ipSem;
        }
    }
}
