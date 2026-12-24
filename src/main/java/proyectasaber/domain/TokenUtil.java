package proyectasaber.domain;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/** Generacion y hash de tokens de sesion. */
public final class TokenUtil {

    private static final SecureRandom RANDOM = new SecureRandom();

    private TokenUtil() {
    }

    /** Token aleatorio de 256 bits, apto para URL/header. */
    public static String generarToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** SHA-256 en hexadecimal; esto es lo unico que se guarda en la BD. */
    public static String hashToken(String token) {
        if (token == null) return "";
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(64);
            for (byte b : hash) {
                String h = Integer.toHexString(0xff & b);
                if (h.length() == 1) sb.append('0');
                sb.append(h);
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo hashear el token", e);
        }
    }
}
