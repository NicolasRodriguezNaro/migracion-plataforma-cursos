package proyectasaber.domain;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Serializador JSON minimo para respuestas de los servlets. Acepta Map,
 * Iterable, arreglos, String, Number, Boolean y null.
 */
public final class JsonWriter {

    private JsonWriter() {
    }

    public static String toJson(Object valor) {
        StringBuilder sb = new StringBuilder();
        escribir(valor, sb);
        return sb.toString();
    }

    private static void escribir(Object valor, StringBuilder sb) {
        if (valor == null) {
            sb.append("null");
        } else if (valor instanceof String) {
            sb.append('"').append(JsonUtil.escape((String) valor)).append('"');
        } else if (valor instanceof Character) {
            sb.append('"').append(JsonUtil.escape(String.valueOf(valor))).append('"');
        } else if (valor instanceof Boolean) {
            sb.append(valor.toString());
        } else if (valor instanceof BigDecimal) {
            sb.append(((BigDecimal) valor).toPlainString());
        } else if (valor instanceof Number) {
            double d = ((Number) valor).doubleValue();
            if (Double.isNaN(d) || Double.isInfinite(d)) sb.append("null");
            else sb.append(valor.toString());
        } else if (valor instanceof Map) {
            sb.append('{');
            boolean primero = true;
            for (Map.Entry<?, ?> e : ((Map<?, ?>) valor).entrySet()) {
                if (!primero) sb.append(',');
                primero = false;
                sb.append('"').append(JsonUtil.escape(String.valueOf(e.getKey()))).append("\":");
                escribir(e.getValue(), sb);
            }
            sb.append('}');
        } else if (valor instanceof Iterable) {
            sb.append('[');
            boolean primero = true;
            for (Object o : (Iterable<?>) valor) {
                if (!primero) sb.append(',');
                primero = false;
                escribir(o, sb);
            }
            sb.append(']');
        } else if (valor.getClass().isArray()) {
            sb.append('[');
            int n = java.lang.reflect.Array.getLength(valor);
            for (int i = 0; i < n; i++) {
                if (i > 0) sb.append(',');
                escribir(java.lang.reflect.Array.get(valor, i), sb);
            }
            sb.append(']');
        } else {
            sb.append('"').append(JsonUtil.escape(valor.toString())).append('"');
        }
    }
}
