package broker.protocolo;

/**
 * Lo mínimo de JSON que necesita el Broker, sobre objetos PLANOS (el formato que usan los nodos):
 * leer un campo de texto y agregar uno al principio. El Broker no depende del código del juego.
 *
 * {@link #agregar} pone el campo AL PRINCIPIO y {@link #extraer} lee la PRIMERA aparición: el
 * "remitente" que agrega el Broker es el que se lee, aunque el publicador haya puesto otro.
 */
public final class JsonMinimo {
    private JsonMinimo() { }

    /** Valor del campo como texto (los números tal cual), o null si no existe. */
    public static String extraer(String json, String campo) {
        int i = saltarEspacios(json, 0);
        if (i >= json.length() || json.charAt(i) != '{') {
            throw new IllegalArgumentException("No es un objeto JSON: " + json);
        }
        i = saltarEspacios(json, i + 1);
        while (i < json.length() && json.charAt(i) != '}') {
            if (json.charAt(i) != '"') {
                throw new IllegalArgumentException("Se esperaba una clave en la posición " + i + ": " + json);
            }
            String clave = leerTexto(json, i);
            i = saltarEspacios(json, finTexto(json, i));
            if (i >= json.length() || json.charAt(i) != ':') {
                throw new IllegalArgumentException("Falta ':' después de '" + clave + "': " + json);
            }
            int valor = saltarEspacios(json, i + 1);
            boolean esTexto = valor < json.length() && json.charAt(valor) == '"';
            if (clave.equals(campo)) {
                if (esTexto) return leerTexto(json, valor);
                String crudo = json.substring(valor, finValor(json, valor)).trim();
                return crudo.equals("null") ? null : crudo;
            }
            i = saltarEspacios(json, esTexto ? finTexto(json, valor) : finValor(json, valor));
            if (i < json.length() && json.charAt(i) == ',') i = saltarEspacios(json, i + 1);
        }
        return null;
    }

    /** Agrega un campo de texto al principio (si ya existía, el nuevo es el que se lee). */
    public static String agregar(String json, String campo, String valor) {
        String t = json.trim();
        if (!t.startsWith("{") || !t.endsWith("}")) {
            throw new IllegalArgumentException("No es un objeto JSON: " + json);
        }
        String cuerpo = t.substring(1, t.length() - 1).trim();
        String par = "\"" + escapar(campo) + "\":" + (valor == null ? "null" : "\"" + escapar(valor) + "\"");
        return "{" + par + (cuerpo.isEmpty() ? "" : "," + cuerpo) + "}";
    }

    private static String escapar(String texto) {
        StringBuilder sb = new StringBuilder(texto.length() + 8);
        for (char c : texto.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> sb.append(c < 0x20 ? String.format("\\u%04x", (int) c) : String.valueOf(c));
            }
        }
        return sb.toString();
    }

    private static int saltarEspacios(String json, int i) {
        while (i < json.length() && Character.isWhitespace(json.charAt(i))) i++;
        return i;
    }

    private static int finValor(String json, int i) {
        while (i < json.length() && json.charAt(i) != ',' && json.charAt(i) != '}') i++;
        return i;
    }

    private static int finTexto(String json, int i) {
        for (int j = i + 1; j < json.length(); j++) {
            char c = json.charAt(j);
            if (c == '\\') j++;
            else if (c == '"') return j + 1;
        }
        throw new IllegalArgumentException("Texto sin cerrar en la posición " + i + ": " + json);
    }

    private static String leerTexto(String json, int i) {
        StringBuilder sb = new StringBuilder();
        for (int j = i + 1; j < json.length(); j++) {
            char c = json.charAt(j);
            if (c == '"') return sb.toString();
            if (c != '\\') { sb.append(c); continue; }
            char e = json.charAt(++j);
            switch (e) {
                case 'n' -> sb.append('\n');
                case 'r' -> sb.append('\r');
                case 't' -> sb.append('\t');
                case 'b' -> sb.append('\b');
                case 'f' -> sb.append('\f');
                case 'u' -> { sb.append((char) Integer.parseInt(json.substring(j + 1, j + 5), 16)); j += 4; }
                default -> sb.append(e);
            }
        }
        throw new IllegalArgumentException("Texto sin cerrar en la posición " + i + ": " + json);
    }
}
