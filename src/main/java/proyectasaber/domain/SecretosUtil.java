package proyectasaber.domain;

import proyectasaber.config.ConfiguracionBD;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Cifrado de secretos en BD (API keys de IA, llaves de Wompi).
 *
 * Formato: enc:v1:&lt;base64(iv + ciphertext)&gt;
 * La clave maestra vive en el archivo externo, fuera del WAR.
 */
public final class SecretosUtil {

    private static final String PREFIJO = "enc:v1:";
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;
    private static final SecureRandom RANDOM = new SecureRandom();

    private SecretosUtil() {
    }

    public static String cifrar(String texto) {
        if (texto == null || texto.isEmpty()) return texto;
        if (esCifrado(texto)) return texto;
        String clave = ConfiguracionBD.getMasterKey();
        if (clave == null || clave.trim().isEmpty()) {
            throw new IllegalStateException("No hay clave maestra configurada. Define SECRETS_MASTER_KEY en .env.");
        }
        try {
            byte[] key = Base64.getDecoder().decode(clave.trim());
            if (key.length != 16 && key.length != 24 && key.length != 32) {
                throw new IllegalStateException("La clave maestra debe ser de 16, 24 o 32 bytes");
            }
            byte[] iv = new byte[IV_BYTES];
            RANDOM.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"),
                    new GCMParameterSpec(TAG_BITS, iv));
            byte[] cifrado = cipher.doFinal(texto.getBytes(StandardCharsets.UTF_8));
            byte[] salida = new byte[iv.length + cifrado.length];
            System.arraycopy(iv, 0, salida, 0, iv.length);
            System.arraycopy(cifrado, 0, salida, iv.length, cifrado.length);
            return PREFIJO + Base64.getEncoder().encodeToString(salida);
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo cifrar el secreto", e);
        }
    }

    public static String descifrar(String texto) {
        if (texto == null || texto.isEmpty()) return texto;
        if (!esCifrado(texto)) {
            // JAVA-002: ya no se aceptan secretos heredados en texto claro.
            // Devuelve vacio para no exponer el secreto y registra la advertencia.
            // Ejecuta la migracion de secretos (Admin -> migrarSecretos) para
            // cifrar los valores antiguos.
            System.err.println("Secreto sin cifrar detectado; se requiere migracion a AES-GCM.");
            return "";
        }
        String clave = ConfiguracionBD.getMasterKey();
        if (clave == null || clave.trim().isEmpty()) return "";
        try {
            byte[] key = Base64.getDecoder().decode(clave.trim());
            byte[] datos = Base64.getDecoder().decode(texto.substring(PREFIJO.length()));
            if (datos.length <= IV_BYTES) return "";
            byte[] iv = new byte[IV_BYTES];
            System.arraycopy(datos, 0, iv, 0, IV_BYTES);
            byte[] cifrado = new byte[datos.length - IV_BYTES];
            System.arraycopy(datos, IV_BYTES, cifrado, 0, cifrado.length);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"),
                    new GCMParameterSpec(TAG_BITS, iv));
            return new String(cipher.doFinal(cifrado), StandardCharsets.UTF_8);
        } catch (Exception e) {
            System.err.println("No se pudo descifrar un secreto: " + e.getMessage());
            return "";
        }
    }

    public static boolean esCifrado(String texto) {
        return texto != null && texto.startsWith(PREFIJO);
    }
}
