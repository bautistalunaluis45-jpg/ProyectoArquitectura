package eda.jugador;

import ModeloPresentacion.ObserverDominio;
import eda.Campos;
import eda.IConsumer;
import eda.Json;
import eda.Topicos;
import eventos.Event;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executor;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Consumidor de ERRORES del nodo jugador. El NodoPartida rechazó un comando de ESTE jugador: se
 * convierte en el Event de rechazo del dominio (p. ej. NO_ES_TU_TURNO) y se les avisa a los
 * Modelos por su ObserverDominio, igual que si lo hubiera emitido la Partida local.
 *
 * La réplica no se toca: un rechazo no cambia nada del juego.
 *
 * Debe usar el MISMO hiloUI que el Aplicador, para que rechazos y eventos lleguen a los Modelos
 * en el orden en que entraron. Los Modelos se suscriben aquí en el mismo orden que a la réplica
 * (ModeloRegistro primero).
 *
 * @author luisb
 */
public class ReceptorRechazos implements IConsumer {

    private static final Logger LOG = Logger.getLogger(ReceptorRechazos.class.getName());

    private final Executor hiloUI;
    private final List<ObserverDominio> observadores = new CopyOnWriteArrayList<>();

    public ReceptorRechazos(Executor hiloUI) {
        this.hiloUI = Objects.requireNonNull(hiloUI);
    }

    public void suscribir(ObserverDominio observador) {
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
            for (ObserverDominio observador : observadores) {
                observador.actualizar(rechazo);
            }
        });
    }
}
