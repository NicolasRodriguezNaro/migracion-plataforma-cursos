package proyectasaber.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import proyectasaber.domain.TicketOral;
import proyectasaber.domain.TokenUtil;
import proyectasaber.repository.jpa.TicketOralRepository;
import proyectasaber.util.LogUtil;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Date;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * Tickets de un solo uso para autenticar el WebSocket de la evaluacion oral.
 *
 * JAVA-002: se persisten en MySQL (solo el hash) para que varias instancias
 * del servidor compartan el ticket. Expiran a los 60 segundos y son de un
 * solo uso. La persistencia usa Spring Data JPA.
 */
@Service
public class TicketOralStore {

    private static final Logger LOG = Logger.getLogger(TicketOralStore.class.getName());
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final long TTL_MS = 60_000L;

    private final TicketOralRepository repository;

    public TicketOralStore(TicketOralRepository repository) {
        this.repository = repository;
    }

    public String crear(int idSesion, int idUsuario, String rol) {
        limpiarExpirados();
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Date expira = new Date(System.currentTimeMillis() + TTL_MS);
        try {
            TicketOral t = new TicketOral();
            t.hashTicket = TokenUtil.hashToken(token);
            t.idSesionEvaluacionOral = idSesion;
            t.idUsuario = idUsuario;
            t.rolTicket = rol;
            t.fechaExpiracionTicket = expira;
            t.usoTicket = false;
            repository.saveAndFlush(t);
        } catch (Exception e) {
            LogUtil.error(LOG, "TicketOralStore.crear", e);
            return null;
        }
        return token;
    }

    /**
     * Consume el ticket de forma atomica: SELECT ... FOR UPDATE + UPDATE.
     * Devuelve null si no existe, ya se uso o expiro.
     */
    @Transactional
    public Ticket consumir(String token) {
        if (token == null || token.trim().isEmpty()) return null;
        String hash = TokenUtil.hashToken(token.trim());
        Optional<TicketOral> opt = repository.buscarPorHashParaActualizar(hash);
        if (opt.isEmpty()) return null;
        TicketOral t = opt.get();
        if (t.usoTicket || t.fechaExpiracionTicket == null
                || t.fechaExpiracionTicket.before(new Date())) {
            return null;
        }
        t.usoTicket = true;
        t.fechaUsoTicket = new Date();
        repository.save(t);
        return new Ticket(t.idSesionEvaluacionOral, t.idUsuario, t.rolTicket, 0L);
    }

    public void limpiarExpirados() {
        try {
            repository.limpiarExpirados();
        } catch (Exception e) {
            System.err.println("[TicketOral] No se pudieron limpiar tickets: "
                    + e.getMessage());
        }
    }

    public static final class Ticket {
        public final int idSesion;
        public final int idUsuario;
        public final String rol;
        public final long expira;

        Ticket(int idSesion, int idUsuario, String rol, long expira) {
            this.idSesion = idSesion;
            this.idUsuario = idUsuario;
            this.rol = rol;
            this.expira = expira;
        }
    }
}
