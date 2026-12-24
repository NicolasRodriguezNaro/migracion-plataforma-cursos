package proyectasaber.domain;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Hash de contrasenas PBKDF2-HMAC-SHA256.
 *
 * Formato: pbkdf2$&lt;iteraciones&gt;$&lt;saltBase64&gt;$&lt;hashBase64&gt;
 *
 * No se aceptan contrasenas en texto plano. Las bases antiguas deben migrarse
 * antes de desplegar esta version.
 */
public final class PasswordUtil {

    private static final String PREFIJO = "pbkdf2$";
    private static final int ITERACIONES = 210000;
    private static final int LONGITUD_BITS = 256;
    private static final int LONGITUD_SALT = 16;
    private static final int LONGITUD_MINIMA = 8;
    private static final int LONGITUD_MAXIMA = 128;
    private static final SecureRandom RANDOM = new SecureRandom();
    /** Sal fija y no secreta para igualar el tiempo de un correo inexistente. */
    private static final byte[] SALT_FICTICIO = {
        (byte) 0x4d, (byte) 0x69, (byte) 0x43, (byte) 0x75,
        (byte) 0x72, (byte) 0x73, (byte) 0x6f, (byte) 0x73,
        (byte) 0x53, (byte) 0x6f, (byte) 0x66, (byte) 0x2d,
        (byte) 0x54, (byte) 0x69, (byte) 0x6d, (byte) 0x65
    };

    private PasswordUtil() {
    }

    public static boolean esHash(String valor) {
        return valor != null && valor.startsWith(PREFIJO);
    }

    /** Devuelve null si la contrasena cumple la politica. */
    public static String validar(String contrasena) {
        if (contrasena == null || contrasena.isEmpty()) {
            return "La contrasena es obligatoria";
        }
        if (contrasena.length() < LONGITUD_MINIMA) {
            return "La contrasena debe tener al menos " + LONGITUD_MINIMA + " caracteres";
        }
        if (contrasena.length() > LONGITUD_MAXIMA) {
            return "La contrasena no puede superar " + LONGITUD_MAXIMA + " caracteres";
        }
        return null;
    }

    public static String hashear(String contrasena) {
        byte[] salt = new byte[LONGITUD_SALT];
        RANDOM.nextBytes(salt);
        byte[] hash = pbkdf2(contrasena.toCharArray(), salt, ITERACIONES);
        return PREFIJO + ITERACIONES + "$"
                + Base64.getEncoder().encodeToString(salt) + "$"
                + Base64.getEncoder().encodeToString(hash);
    }

    /** True si el hash existe pero fue generado con menos iteraciones que las actuales. */
    public static boolean necesitaRehash(String almacenado) {
        if (!esHash(almacenado)) return false;
        try {
            String[] partes = almacenado.split("\\$");
            if (partes.length != 4) return false;
            return Integer.parseInt(partes[1]) < ITERACIONES;
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean verificar(String contrasena, String almacenado) {
        if (contrasena == null || almacenado == null || !esHash(almacenado)) return false;
        try {
            String[] partes = almacenado.split("\\$");
            if (partes.length != 4) return false;
            int iteraciones = Integer.parseInt(partes[1]);
            if (iteraciones < 10000 || iteraciones > 5000000) return false;
            byte[] salt = Base64.getDecoder().decode(partes[2]);
            byte[] esperado = Base64.getDecoder().decode(partes[3]);
            byte[] calculado = pbkdf2(contrasena.toCharArray(), salt, iteraciones);
            return MessageDigest.isEqual(esperado, calculado);
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * JAVA-03: ejecuta el mismo costo criptografico que una verificacion real
     * para que un correo inexistente no se distinga por tiempo. No valida
     * ninguna credencial y no debe usarse en otro contexto.
     */
    public static void verificarFicticio(String contrasena) {
        byte[] calculado = pbkdf2(
                (contrasena == null ? "" : contrasena).toCharArray(),
                SALT_FICTICIO, ITERACIONES);
        if (calculado.length != LONGITUD_BITS / 8) {
            throw new IllegalStateException("Resultado PBKDF2 ficticio inesperado");
        }
    }

    private static byte[] pbkdf2(char[] contrasena, byte[] salt, int iteraciones) {
        try {
            PBEKeySpec spec = new PBEKeySpec(contrasena, salt, iteraciones, LONGITUD_BITS);
            try {
                return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                        .generateSecret(spec).getEncoded();
            } finally {
                spec.clearPassword();
            }
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo procesar la contrasena", e);
        }
    }
}
