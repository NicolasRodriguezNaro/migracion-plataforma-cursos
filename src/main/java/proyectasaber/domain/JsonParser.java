package proyectasaber.domain;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Parser JSON minimo sin dependencias externas, usado para validar los
 * eventos firmados de Wompi y para pequenas respuestas internas.
 */
public final class JsonParser {

    private final String texto;
    private int pos;

    private JsonParser(String texto) {
        this.texto = texto != null ? texto : "";
    }

    public static Object parse(String json) {
        JsonParser p = new JsonParser(json);
        p.espacios();
        Object v = p.valor();
        p.espacios();
        if (p.pos != p.texto.length()) {
            throw new IllegalArgumentException("JSON con caracteres sobrantes");
        }
        return v;
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> parseObjeto(String json) {
        Object v = parse(json);
        if (!(v instanceof Map)) throw new IllegalArgumentException("Se esperaba un objeto JSON");
        return (Map<String, Object>) v;
    }

    private void espacios() {
        while (pos < texto.length()) {
            char c = texto.charAt(pos);
            if (c == ' ' || c == '\t' || c == '\n' || c == '\r' || c == '\uFEFF') pos++;
            else break;
        }
    }

    private Object valor() {
        espacios();
        if (pos >= texto.length()) throw new IllegalArgumentException("JSON incompleto");
        char c = texto.charAt(pos);
        switch (c) {
            case '{': return objeto();
            case '[': return arreglo();
            case '"': return cadena();
            case 't': return literal("true", Boolean.TRUE);
            case 'f': return literal("false", Boolean.FALSE);
            case 'n': return literal("null", null);
            default:
                if (c == '-' || (c >= '0' && c <= '9')) return numero();
                throw new IllegalArgumentException("JSON no valido en posicion " + pos);
        }
    }

    private Object literal(String esperado, Object valor) {
        if (!texto.startsWith(esperado, pos)) {
            throw new IllegalArgumentException("Literal JSON no valido");
        }
        pos += esperado.length();
        return valor;
    }

    private Map<String, Object> objeto() {
        Map<String, Object> mapa = new LinkedHashMap<>();
        pos++; // {
        espacios();
        if (pos < texto.length() && texto.charAt(pos) == '}') {
            pos++;
            return mapa;
        }
        while (true) {
            espacios();
            if (pos >= texto.length() || texto.charAt(pos) != '"') {
                throw new IllegalArgumentException("Clave JSON no valida");
            }
            String clave = cadena();
            espacios();
            if (pos >= texto.length() || texto.charAt(pos) != ':') {
                throw new IllegalArgumentException("Falta ':' en JSON");
            }
            pos++;
            Object v = valor();
            mapa.put(clave, v);
            espacios();
            if (pos >= texto.length()) throw new IllegalArgumentException("Objeto JSON incompleto");
            char fin = texto.charAt(pos);
            if (fin == ',') {
                pos++;
                continue;
            }
            if (fin == '}') {
                pos++;
                return mapa;
            }
            throw new IllegalArgumentException("Separador JSON no valido");
        }
    }

    private List<Object> arreglo() {
        List<Object> lista = new ArrayList<>();
        pos++; // [
        espacios();
        if (pos < texto.length() && texto.charAt(pos) == ']') {
            pos++;
            return lista;
        }
        while (true) {
            lista.add(valor());
            espacios();
            if (pos >= texto.length()) throw new IllegalArgumentException("Arreglo JSON incompleto");
            char fin = texto.charAt(pos);
            if (fin == ',') {
                pos++;
                continue;
            }
            if (fin == ']') {
                pos++;
                return lista;
            }
            throw new IllegalArgumentException("Separador JSON no valido");
        }
    }

    private String cadena() {
        pos++; // "
        StringBuilder sb = new StringBuilder();
        while (pos < texto.length()) {
            char c = texto.charAt(pos++);
            if (c == '"') return sb.toString();
            if (c == '\\') {
                if (pos >= texto.length()) throw new IllegalArgumentException("Escape JSON incompleto");
                char e = texto.charAt(pos++);
                switch (e) {
                    case '"': sb.append('"'); break;
                    case '\\': sb.append('\\'); break;
                    case '/': sb.append('/'); break;
                    case 'b': sb.append('\b'); break;
                    case 'f': sb.append('\f'); break;
                    case 'n': sb.append('\n'); break;
                    case 'r': sb.append('\r'); break;
                    case 't': sb.append('\t'); break;
                    case 'u':
                        if (pos + 4 > texto.length()) throw new IllegalArgumentException("Unicode JSON incompleto");
                        String hex = texto.substring(pos, pos + 4);
                        try {
                            sb.append((char) Integer.parseInt(hex, 16));
                        } catch (NumberFormatException ex) {
                            throw new IllegalArgumentException("Unicode JSON no valido");
                        }
                        pos += 4;
                        break;
                    default:
                        throw new IllegalArgumentException("Escape JSON no valido");
                }
            } else {
                if (c < 0x20) throw new IllegalArgumentException("Control en cadena JSON");
                sb.append(c);
            }
        }
        throw new IllegalArgumentException("Cadena JSON sin cerrar");
    }

    private Object numero() {
        int inicio = pos;
        if (texto.charAt(pos) == '-') pos++;
        while (pos < texto.length() && Character.isDigit(texto.charAt(pos))) pos++;
        boolean decimal = false;
        if (pos < texto.length() && texto.charAt(pos) == '.') {
            decimal = true;
            pos++;
            while (pos < texto.length() && Character.isDigit(texto.charAt(pos))) pos++;
        }
        if (pos < texto.length() && (texto.charAt(pos) == 'e' || texto.charAt(pos) == 'E')) {
            decimal = true;
            pos++;
            if (pos < texto.length() && (texto.charAt(pos) == '+' || texto.charAt(pos) == '-')) pos++;
            while (pos < texto.length() && Character.isDigit(texto.charAt(pos))) pos++;
        }
        String num = texto.substring(inicio, pos);
        try {
            if (!decimal) {
                return Long.valueOf(num);
            }
            return new BigDecimal(num);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Numero JSON no valido");
        }
    }
}
