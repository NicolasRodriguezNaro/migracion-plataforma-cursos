package proyectasaber.service;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Date;
import proyectasaber.domain.TokenUtil;
import proyectasaber.repository.jdbc.TicketOralDAO;

/**
 * Tickets de un solo uso para autenticar el WebSocket de la evaluacion oral.
 *
 * JAVA-002: se persisten en MySQL (solo el hash) para que varias instancias
 * del servidor compartan el ticket. Expiran a los 60 segundos y son de un
 * solo uso.
 */
public final class TicketOralStore {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final long TTL_MS = 60_000L;
    private static final TicketOralDAO DAO = new TicketOralDAO();

    private TicketOralStore() {
    }

    public static String crear(int idSesion, int idUsuario, String rol) {
        DAO.limpiarExpirados();
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Date expira = new Date(System.currentTimeMillis() + TTL_MS);
        if (!DAO.crear(TokenUtil.hashToken(token), idSesion, idUsuario, rol, expira)) {
            return null;
        }
        return token;
    }

    public static Ticket consumir(String token) {
        if (token == null || token.trim().isEmpty()) return null;
        TicketOralDAO.Datos datos = DAO.consumir(TokenUtil.hashToken(token.trim()));
        if (datos == null) return null;
        return new Ticket(datos.idSesion, datos.idUsuario, datos.rol, 0L);
    }

    public static void limpiarExpirados() {
        DAO.limpiarExpirados();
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
