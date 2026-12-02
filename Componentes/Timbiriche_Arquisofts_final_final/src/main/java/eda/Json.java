package eda;

/**
 * Utilidad mínima para los mensajes del EDA: objetos JSON PLANOS (sin objetos ni arreglos
 * anidados) con valores de texto o numéricos.
 *
 * {@link #agregar} pone el campo AL PRINCIPIO y {@link #extraer} devuelve la PRIMERA aparición.
 * Así, agregar un campo que ya existe equivale a reemplazarlo: el último que se agregó es el que
 * se lee. Esto importa para "remitente", que pone el Puente: aunque un cliente lo falsifique en
 * su comando, se lee el que puso el Puente.
 *
 * @author luisb
 */
public final class Json {

    private Json() {
    }

    /** Objeto vacío. */
    public static String vacio() {
        return "{}";
    }

    /** Agrega (o reemplaza) un campo de texto. */
    public static String agregar(String json, String campo, String valor) {
        String v = (valor == null) ? "null" : "\"" + escapar(valor) + "\"";
        return insertar(json, "\"" + escapar(campo) + "\":" + v);
    }

    /** Agrega (o reemplaza) un campo numérico. */
    public static String agregar(String json, String campo, long valor) {
        return insertar(json, "\"" + escapar(campo) + "\":" + valor);
    }

    public static boolean tiene(String json, String campo) {
        return inicioValor(json, campo) >= 0;
    }

    /** Valor del campo como texto (los números se devuelven tal cual), o null si no existe. */
    public static String extraer(String json, String campo) {
        int i = inicioValor(json, campo);
        if (i < 0) {
            return null;
        }
        if (json.charAt(i) == '"') {
            return leerTexto(json, i);
        }
        String crudo = json.substring(i, finValor(json, i)).trim();
        return crudo.equals("null") ? null : crudo;
    }

    /** Valor numérico del campo. Lanza IllegalArgumentException si falta o no es número. */
    public static long extraerNumero(String json, String campo) {
        String valor = extraer(json, campo);
        if (valor == null) {
            throw new IllegalArgumentException("Falta el campo numérico '" + campo + "' en " + json);
        }
        try {
            return Long.parseLong(valor);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("El campo '" + campo + "' no es numérico en " + json, e);
        }
    }

    /** Escapa comillas, diagonales invertidas y caracteres de control. */
    public static String escapar(String texto) {
        StringBuilder sb = new StringBuilder(texto.length() + 8);
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------ internos

    private static String insertar(String json, String par) {
        String t = json.trim();
        if (!t.startsWith("{") || !t.endsWith("}")) {
            throw new IllegalArgumentException("No es un objeto JSON: " + json);
        }
        String cuerpo = t.substring(1, t.length() - 1).trim();
        return "{" + par + (cuerpo.isEmpty() ? "" : "," + cuerpo) + "}";
    }

    /** Recorre las claves del objeto y devuelve dónde empieza el valor de 'campo' (o -1). */
    private static int inicioValor(String json, String campo) {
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
                throw new IllegalArgumentException("Falta ':' después de la clave '" + clave + "': " + json);
            }
            int valor = saltarEspacios(json, i + 1);
            if (clave.equals(campo)) {
                return valor;
            }
            i = saltarEspacios(json, json.charAt(valor) == '"' ? finTexto(json, valor) : finValor(json, valor));
            if (i < json.length() && json.charAt(i) == ',') {
                i = saltarEspacios(json, i + 1);
            }
        }
        return -1;
    }

    private static int saltarEspacios(String json, int i) {
        while (i < json.length() && Character.isWhitespace(json.charAt(i))) {
            i++;
        }
        return i;
    }

    /** Fin de un valor no textual (número, true, false, null). */
    private static int finValor(String json, int i) {
        while (i < json.length() && json.charAt(i) != ',' && json.charAt(i) != '}') {
            i++;
        }
        return i;
    }

    /** Posición justo después de la comilla que cierra el texto que empieza en i. */
    private static int finTexto(String json, int i) {
        for (int j = i + 1; j < json.length(); j++) {
            char c = json.charAt(j);
            if (c == '\\') {
                j++;
            } else if (c == '"') {
                return j + 1;
            }
        }
        throw new IllegalArgumentException("Texto sin cerrar en la posición " + i + ": " + json);
    }

    /** Lee y desescapa el texto que empieza en i (en la comilla de apertura). */
    private static String leerTexto(String json, int i) {
        StringBuilder sb = new StringBuilder();
        for (int j = i + 1; j < json.length(); j++) {
            char c = json.charAt(j);
            if (c == '"') {
                return sb.toString();
            }
            if (c != '\\') {
                sb.append(c);
                continue;
            }
            char e = json.charAt(++j);
            switch (e) {
                case 'n' -> sb.append('\n');
                case 'r' -> sb.append('\r');
                case 't' -> sb.append('\t');
                case 'b' -> sb.append('\b');
                case 'f' -> sb.append('\f');
                case 'u' -> {
                    sb.append((char) Integer.parseInt(json.substring(j + 1, j + 5), 16));
                    j += 4;
                }
                default -> sb.append(e);   // \" \\ \/
            }
        }
        throw new IllegalArgumentException("Texto sin cerrar en la posición " + i + ": " + json);
    }
}
