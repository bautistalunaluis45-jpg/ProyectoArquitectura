package broker.protocolo;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Lo poco de JSON que necesita el Broker: leer un campo y agregar otro (usa Gson).
 */
public final class JsonMinimo {

    private JsonMinimo() { }

    /** Valor del campo como texto, o null si no existe. */
    public static String extraer(String json, String campo) {
        JsonElement valor = JsonParser.parseString(json).getAsJsonObject().get(campo);
        if (valor == null || valor.isJsonNull()) {
            return null;
        }
        return valor.getAsString();
    }

    /** Agrega el campo; si ya existía, lo reemplaza. Así nadie puede falsificar el remitente. */
    public static String agregar(String json, String campo, String valor) {
        JsonObject objeto = JsonParser.parseString(json).getAsJsonObject();
        objeto.addProperty(campo, valor);
        return objeto.toString();
    }
}
