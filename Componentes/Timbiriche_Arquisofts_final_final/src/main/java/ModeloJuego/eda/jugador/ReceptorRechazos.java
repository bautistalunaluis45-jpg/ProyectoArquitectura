package ModeloJuego.eda.jugador;

import ModeloJuego.ObserverJuego;
import ModeloJuego.eda.Campos;
import ModeloJuego.eda.IConsumer;
import ModeloJuego.eda.Json;
import ModeloJuego.eda.Topicos;
import ModeloJuego.Event;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executor;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Consumidor de ERRORES del nodo jugador.
 *
 * @author luisb
 */
public class ReceptorRechazos implements IConsumer {

    private static final Logger LOG = Logger.getLogger(ReceptorRechazos.class.getName());

    private final Executor hiloUI;
    private final List<ObserverJuego> observadores = new CopyOnWriteArrayList<>();

    public ReceptorRechazos(Executor hiloUI) {
        this.hiloUI = hiloUI;
    }

    public void suscribir(ObserverJuego observador) {
        if (observador != null && !observadores.contains(observador)) {
            observadores.add(observador);
        }
    }

    @Override
    public void recibir(Topicos topico, String mensaje) {
        if (topico != Topicos.ERRORES) {
            return;
        }
        Event rechazo;
        try {
            rechazo = Event.valueOf(Json.extraer(mensaje, Campos.RECHAZO));
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "Rechazo ilegible: " + mensaje, e);
            return;
        }
        hiloUI.execute(() -> {
            for (ObserverJuego observador : observadores) {
                observador.actualizar(rechazo);
            }
        });
    }
}
