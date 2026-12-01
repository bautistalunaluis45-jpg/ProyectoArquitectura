package mensajeria.comunes;

import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Level;
import java.util.logging.Logger;
import mensajeria.interno.IObservadorCola;
import mensajeria.modelo.Mensaje;

/** Cola thread-safe de Mensaje; Sujeto del patrón Observer. Se instancia como cola de salida y de entrada. */
public class ColaMensajes {
    private static final Logger LOG = Logger.getLogger(ColaMensajes.class.getName());

    private final Queue<Mensaje> mensajes = new ConcurrentLinkedQueue<>();
    private final List<IObservadorCola> observadores = new CopyOnWriteArrayList<>();

    public void encolar(Mensaje mensaje) {
        if (mensaje == null) throw new IllegalArgumentException("mensaje nulo");
        mensajes.add(mensaje);
        notificarObservadores();
    }

    /** @return el siguiente mensaje o null si la cola está vacía. */
    public Mensaje desencolar() { return mensajes.poll(); }

    public boolean estaVacia() { return mensajes.isEmpty(); }

    public void agregarObservador(IObservadorCola o) { if (o != null) observadores.add(o); }
    public void removerObservador(IObservadorCola o) { observadores.remove(o); }

    private void notificarObservadores() {
        for (IObservadorCola o : observadores) {
            try { o.alEncolarMensaje(); }
            catch (Exception e) { LOG.log(Level.WARNING, "Observador de cola falló", e); }
        }
    }
}
