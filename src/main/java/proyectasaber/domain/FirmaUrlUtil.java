package proyectasaber.domain;

import proyectasaber.config.ConfiguracionBD;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * URLs firmadas para archivos de cursos.
 * JAVA-004: la firma incluye recurso + expiracion + usuario, para que el
 * enlace no sea transferible a otra identidad.
 */
public final class FirmaUrlUtil {

    private FirmaUrlUtil() {
    }

    public static String firmar(String recurso, long expEpochSegundos) {
        return firmar(recurso, expEpochSegundos, 0);
    }

    public static String firmar(String recurso, long expEpochSegundos, int usuarioId) {
        if (recurso == null || recurso.isEmpty()) return "";
        String clave = ConfiguracionBD.getUrlSigningKey();
        if (clave == null || clave.isEmpty()) return "";
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(clave.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] firma = mac.doFinal((recurso + "|" + expEpochSegundos + "|" + usuarioId)
                    .getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(firma);
        } catch (Exception e) {
            return "";
        }
    }

    public static boolean validar(String recurso, String exp, String firma) {
        return validar(recurso, exp, "0", firma);
    }

    public static boolean validar(String recurso, String exp, String usuario, String firma) {
        if (recurso == null || exp == null || firma == null || firma.isEmpty()) return false;
        try {
            long expEpoch = Long.parseLong(exp);
            if (expEpoch < System.currentTimeMillis() / 1000L) return false;
            int uid = 0;
            try { uid = Integer.parseInt(usuario != null ? usuario : "0"); } catch (NumberFormatException e) { return false; }
            if (uid <= 0) return false;
            String esperada = firmar(recurso, expEpoch, uid);
            return esperada != null && MessageDigest.isEqual(
                    esperada.getBytes(StandardCharsets.UTF_8),
                    firma.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            return false;
        }
    }

    public static String urlFirmada(String url, int minutosVigencia) {
        return urlFirmada(url, minutosVigencia, 0);
    }

    public static String urlFirmada(String url, int minutosVigencia, int usuarioId) {
        if (url == null || !url.startsWith("/MiCurosSof/uploads/")) return url;
        if (url.indexOf('?') >= 0) return url; // ya viene firmada o con parametros
        String recurso = url.substring("/MiCurosSof/uploads/".length());
        long exp = System.currentTimeMillis() / 1000L + Math.max(1, minutosVigencia) * 60L;
        String firma = firmar(recurso, exp, usuarioId);
        if (firma.isEmpty()) return url;
        if (usuarioId > 0) {
            return url + "?exp=" + exp + "&usuario=" + usuarioId + "&firma=" + firma;
        }
        return url + "?exp=" + exp + "&firma=" + firma;
    }
}
