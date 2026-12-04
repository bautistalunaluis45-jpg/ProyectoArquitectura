package mensajeria.directorio;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import mensajeria.contratos.IObservadorBuzones;
import mensajeria.interno.IActualizacionDirectorio;
import mensajeria.interno.IConsultaDirectorio;
import mensajeria.modelo.DireccionFisica;
import mensajeria.modelo.EntradaDirectorio;

/**
 * Réplica local del directorio: nombre de jugador -> DireccionFisica. Thread-safe.
 * Avisa a los IObservadorBuzones cada alta y baja que anuncia el Directorio Central.
 */
public class DirectorioLocal implements IConsultaDirectorio, IActualizacionDirectorio {
    private static final Logger LOG = Logger.getLogger(DirectorioLocal.class.getName());

    private final Map<String, DireccionFisica> entradas = new ConcurrentHashMap<>();
    private final List<IObservadorBuzones> observadores = new CopyOnWriteArrayList<>();

    @Override public boolean existe(String nombreJugador) {
        return nombreJugador != null && entradas.containsKey(nombreJugador);
    }
    @Override public DireccionFisica obtenerDireccionFisica(String nombreJugador) {
        return nombreJugador == null ? null : entradas.get(nombreJugador);
    }
    @Override public void agregar(EntradaDirectorio entrada) {
        entradas.put(entrada.getNombreJugador(), entrada.getDireccion());
        avisar(o -> o.buzonRegistrado(entrada.getNombreJugador()));
    }
    @Override public void eliminar(String nombreJugador) {
        if (nombreJugador != null && entradas.remove(nombreJugador) != null) {
            avisar(o -> o.buzonDesactivado(nombreJugador));
        }
    }

    public void agregarObservador(IObservadorBuzones observador) {
        if (observador != null) observadores.add(observador);
    }
    public void removerObservador(IObservadorBuzones observador) {
        observadores.remove(observador);
    }

    /** Un observador con errores no debe impedir que el directorio se actualice ni que avisen los demás. */
    private void avisar(Consumer<IObservadorBuzones> aviso) {
        for (IObservadorBuzones o : observadores) {
            try {
                aviso.accept(o);
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "Un IObservadorBuzones falló", e);
            }
        }
    }
}
