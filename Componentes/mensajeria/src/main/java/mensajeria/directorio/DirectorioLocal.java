package mensajeria.directorio;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import mensajeria.interno.IActualizacionDirectorio;
import mensajeria.interno.IConsultaDirectorio;
import mensajeria.modelo.DireccionFisica;
import mensajeria.modelo.EntradaDirectorio;

/** Réplica local del directorio: nombre de jugador -> DireccionFisica. Thread-safe. */
public class DirectorioLocal implements IConsultaDirectorio, IActualizacionDirectorio {
    private final Map<String, DireccionFisica> entradas = new ConcurrentHashMap<>();

    @Override public boolean existe(String nombreJugador) {
        return nombreJugador != null && entradas.containsKey(nombreJugador);
    }
    @Override public DireccionFisica obtenerDireccionFisica(String nombreJugador) {
        return nombreJugador == null ? null : entradas.get(nombreJugador);
    }
    @Override public void agregar(EntradaDirectorio entrada) {
        entradas.put(entrada.getNombreJugador(), entrada.getDireccion());
    }
    @Override public void eliminar(String nombreJugador) {
        if (nombreJugador != null) entradas.remove(nombreJugador);
    }
}
