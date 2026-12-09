package broker.ruteo;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Guarda qué buzones están suscritos a cada tópico. Solo la usa el Broker, que ya está sincronizado.
 */
public class TablaSuscripciones {

    private final Map<String, Set<String>> suscritos = new HashMap<>();

    public void crearTopico(String topico) {
        suscritos.putIfAbsent(topico, new LinkedHashSet<>());
    }

    public boolean existe(String topico) {
        return suscritos.containsKey(topico);
    }

    public void agregar(String topico, String buzon) {
        suscritos.get(topico).add(buzon);
    }

    public void quitar(String topico, String buzon) {
        suscritos.get(topico).remove(buzon);
    }

    /** Quita el buzón de todos los tópicos. */
    public void quitarBuzon(String buzon) {
        for (Set<String> buzones : suscritos.values()) {
            buzones.remove(buzon);
        }
    }

    /** Copia de los suscritos, para poder recorrerla aunque alguien se dé de baja. */
    public Set<String> suscritos(String topico) {
        return new LinkedHashSet<>(suscritos.get(topico));
    }

    public boolean estaSuscrito(String topico, String buzon) {
        return suscritos.get(topico).contains(buzon);
    }
}
