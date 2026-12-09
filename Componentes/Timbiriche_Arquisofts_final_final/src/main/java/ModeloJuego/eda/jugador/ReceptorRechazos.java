package ModeloJuego.eda.jugador;

import ModeloJuego.ObserverJuego;
import ModeloJuego.eda.Campos;
import ModeloJuego.eda.IConsumer;
import ModeloJuego.eda.Json;
import ModeloJuego.eda.Topicos;
import ModeloJuego.Event;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executor;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Consumidor de ERRORES del nodo jugador. Cuando la Partida central rechaza un comando de este
 * jugador, el rechazo se convierte en su Event (por ejemplo NO_ES_TU_TURNO) y se les avisa a los
 * modelos por ObserverJuego, como si lo hubiera mandado la Partida local.
 *
 * La réplica no cambia, porque un rechazo no modifica el juego.
 *
 * Usa el mismo hiloUI que el Aplicador para que rechazos y eventos lleguen en orden. Los modelos
 * se suscriben aquí en el mismo orden que a la réplica (ModeloRegistro primero).
 *
 * @author luisb
 */
public class ReceptorRechazos implements IConsumer {

    private static final Logger LOG = Logger.getLogger(ReceptorRechazos.class.getName());

    private final Executor hiloUI;
    private final List<ObserverJuego> observadores = new CopyOnWriteArrayList<>();

    public ReceptorRechazos(Executor hiloUI) {
        this.hiloUI = Objects.requireNonNull(hiloUI);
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
        if (!rechazo.esRechazo()) {
            LOG.warning("ERRORES trajo un evento que no es rechazo: " + mensaje);
            return;
        }
        hiloUI.execute(() -> {
            for (ObserverJuego observador : observadores) {
                observador.actualizar(rechazo);
            }
        });
    }
}
