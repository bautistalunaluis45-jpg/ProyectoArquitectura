package broker.ruteo;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Guarda qué buzones están suscritos a cada tópico. Los tópicos los crea el Broker cuando se lo
 * pide su ensamblador (crearTopico). Se puede usar desde varios hilos.
 */
public class TablaSuscripciones {

    private final Map<String, Set<String>> suscritos = new ConcurrentHashMap<>();

    /** Da de alta el tópico. Si ya existía, no pasa nada. */
    public void crearTopico(String topico) {
        suscritos.computeIfAbsent(topico, t -> Collections.synchronizedSet(new LinkedHashSet<>()));
    }

    public boolean existe(String topico) {
        return topico != null && suscritos.containsKey(topico);
    }

    /** @return false si el tópico no existe (la suscripción se descarta). */
    public boolean agregar(String topico, String buzon) {
        Set<String> s = topico == null ? null : suscritos.get(topico);
        if (s == null) {
            return false;
        }
        s.add(buzon);
        return true;
    }

    public void quitar(String topico, String buzon) {
        Set<String> s = topico == null ? null : suscritos.get(topico);
        if (s != null) s.remove(buzon);
    }

    /** Quita el buzón de todos los tópicos (se desconectó). */
    public void quitarBuzon(String buzon) {
        suscritos.values().forEach(s -> s.remove(buzon));
    }

    /** Copia de los suscritos del tópico, en orden de suscripción (vacía si no existe). */
    public Set<String> suscritos(String topico) {
        Set<String> s = topico == null ? null : suscritos.get(topico);
        if (s == null) return Set.of();
        synchronized (s) {
            return new LinkedHashSet<>(s);
        }
    }

    public boolean estaSuscrito(String topico, String buzon) {
        Set<String> s = topico == null ? null : suscritos.get(topico);
        return s != null && s.contains(buzon);
    }
}
