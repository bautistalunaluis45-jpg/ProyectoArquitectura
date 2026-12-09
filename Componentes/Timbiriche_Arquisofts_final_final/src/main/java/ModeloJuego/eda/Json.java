package ModeloJuego.eda;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Funciones para armar y leer los mensajes JSON (usa Gson).
 *
 * @author luisb
 */
public final class Json {

    private Json() {
    }

    public static String vacio() {
        return "{}";
    }

    /** Agrega el campo; si ya existía, lo reemplaza. */
    public static String agregar(String json, String campo, String valor) {
        JsonObject objeto = JsonParser.parseString(json).getAsJsonObject();
        objeto.addProperty(campo, valor);
        return objeto.toString();
    }

    public static String agregar(String json, String campo, long valor) {
        JsonObject objeto = JsonParser.parseString(json).getAsJsonObject();
        objeto.addProperty(campo, valor);
        return objeto.toString();
    }

    /** Valor del campo como texto, o null si no existe. */
    public static String extraer(String json, String campo) {
        JsonElement valor = JsonParser.parseString(json).getAsJsonObject().get(campo);
        if (valor == null || valor.isJsonNull()) {
            return null;
        }
        return valor.getAsString();
    }

    public static long extraerNumero(String json, String campo) {
        return JsonParser.parseString(json).getAsJsonObject().get(campo).getAsLong();
    }
}
