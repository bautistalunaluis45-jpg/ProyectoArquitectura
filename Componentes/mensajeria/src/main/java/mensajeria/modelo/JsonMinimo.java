package mensajeria.modelo;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parser/escritor JSON mínimo (RFC 8259) sin dependencias. Árbol: Map&lt;String,Object&gt;,
 * List&lt;Object&gt;, String, BigDecimal, Boolean o null. Se puede sustituir por Gson (JsonElement)
 * sin cambiar el formato del sobre.
 */
public final class JsonMinimo {
    private static final int PROFUNDIDAD_MAX = 200;
    private static final Pattern NUMERO = Pattern.compile("-?(0|[1-9][0-9]*)(\\.[0-9]+)?([eE][+-]?[0-9]+)?");

    private final String s;
    private int i;

    private JsonMinimo(String s) { this.s = s; }

    /** @throws IllegalArgumentException si el texto no es JSON válido. */
    public static Object parsear(String texto) {
        if (texto == null) throw new IllegalArgumentException("JSON nulo");
        JsonMinimo p = new JsonMinimo(texto);
        p.ws();
        Object v = p.valor(0);
        p.ws();
        if (p.i != texto.length()) throw p.error("texto sobrante");
        return v;
    }

    public static boolean esValido(String texto) {
        try { parsear(texto); return true; } catch (IllegalArgumentException e) { return false; }
    }

    public static String escribir(Object v) {
        StringBuilder sb = new StringBuilder();
        escribir(v, sb);
        return sb.toString();
    }

    // ---------------- escritura ----------------
    @SuppressWarnings("unchecked")
    private static void escribir(Object v, StringBuilder sb) {
        if (v == null) sb.append("null");
        else if (v instanceof String str) cadena(str, sb);
        else if (v instanceof Boolean || v instanceof Number) sb.append(v);
        else if (v instanceof Map<?, ?> m) {
            sb.append('{');
            boolean primero = true;
            for (Map.Entry<String, Object> e : ((Map<String, Object>) m).entrySet()) {
                if (!primero) sb.append(',');
                primero = false;
                cadena(e.getKey(), sb);
                sb.append(':');
                escribir(e.getValue(), sb);
            }
            sb.append('}');
        } else if (v instanceof List<?> l) {
            sb.append('[');
            for (int k = 0; k < l.size(); k++) {
                if (k > 0) sb.append(',');
                escribir(l.get(k), sb);
            }
            sb.append(']');
        } else throw new IllegalArgumentException("tipo no serializable: " + v.getClass());
    }

    private static void cadena(String str, StringBuilder sb) {
        sb.append('"');
        for (int k = 0; k < str.length(); k++) {
            char c = str.charAt(k);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                default -> {
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
                }
            }
        }
        sb.append('"');
    }

    // ---------------- lectura ----------------
    private IllegalArgumentException error(String msg) {
        return new IllegalArgumentException("JSON inválido (" + msg + ") en posición " + i);
    }

    private void ws() {
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c == ' ' || c == '\t' || c == '\n' || c == '\r') i++; else break;
        }
    }

    private Object valor(int prof) {
        if (prof > PROFUNDIDAD_MAX) throw error("anidación excesiva");
        if (i >= s.length()) throw error("fin inesperado");
        char c = s.charAt(i);
        switch (c) {
            case '{': return objeto(prof);
            case '[': return arreglo(prof);
            case '"': return cadena();
            case 't': literal("true"); return Boolean.TRUE;
            case 'f': literal("false"); return Boolean.FALSE;
            case 'n': literal("null"); return null;
            default:
                if (c == '-' || (c >= '0' && c <= '9')) return numero();
                throw error("carácter inesperado '" + c + "'");
        }
    }

    private void literal(String lit) {
        if (!s.startsWith(lit, i)) throw error("literal inválido");
        i += lit.length();
    }

    private Object numero() {
        Matcher m = NUMERO.matcher(s);
        m.region(i, s.length());
        if (!m.lookingAt()) throw error("número inválido");
        i = m.end();
        return new BigDecimal(m.group());
    }

    private Map<String, Object> objeto(int prof) {
        Map<String, Object> mapa = new LinkedHashMap<>();
        i++; ws();
        if (i < s.length() && s.charAt(i) == '}') { i++; return mapa; }
        while (true) {
            ws();
            if (i >= s.length() || s.charAt(i) != '"') throw error("se esperaba nombre de campo");
            String k = cadena();
            ws();
            if (i >= s.length() || s.charAt(i) != ':') throw error("se esperaba ':'");
            i++; ws();
            mapa.put(k, valor(prof + 1));
            ws();
            if (i >= s.length()) throw error("objeto sin cerrar");
            char c = s.charAt(i++);
            if (c == '}') return mapa;
            if (c != ',') throw error("se esperaba ',' o '}'");
        }
    }

    private List<Object> arreglo(int prof) {
        List<Object> lista = new ArrayList<>();
        i++; ws();
        if (i < s.length() && s.charAt(i) == ']') { i++; return lista; }
        while (true) {
            ws();
            lista.add(valor(prof + 1));
            ws();
            if (i >= s.length()) throw error("arreglo sin cerrar");
            char c = s.charAt(i++);
            if (c == ']') return lista;
            if (c != ',') throw error("se esperaba ',' o ']'");
        }
    }

    private String cadena() {
        i++; // comilla de apertura
        StringBuilder sb = new StringBuilder();
        while (true) {
            if (i >= s.length()) throw error("cadena sin cerrar");
            char c = s.charAt(i++);
            if (c == '"') return sb.toString();
            if (c < 0x20) throw error("carácter de control en cadena");
            if (c != '\\') { sb.append(c); continue; }
            if (i >= s.length()) throw error("escape incompleto");
            char e = s.charAt(i++);
            switch (e) {
                case '"' -> sb.append('"');
                case '\\' -> sb.append('\\');
                case '/' -> sb.append('/');
                case 'b' -> sb.append('\b');
                case 'f' -> sb.append('\f');
                case 'n' -> sb.append('\n');
                case 'r' -> sb.append('\r');
                case 't' -> sb.append('\t');
                case 'u' -> {
                    if (i + 4 > s.length()) throw error("\\u incompleto");
                    try { sb.append((char) Integer.parseInt(s.substring(i, i + 4), 16)); }
                    catch (NumberFormatException ex) { throw error("\\u inválido"); }
                    i += 4;
                }
                default -> throw error("escape inválido");
            }
        }
    }
}
