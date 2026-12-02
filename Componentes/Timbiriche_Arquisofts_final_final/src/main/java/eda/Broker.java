package eda;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Bus de eventos LOCAL de un nodo: entrega cada mensaje a los consumidores suscritos a su tópico.
 * No cruza la red; eso lo hace el Puente con Mensajería. Cada nodo (jugador y servidor) tiene el
 * suyo, y el código es el mismo en los dos.
 *
 * La entrega es en el mismo hilo de quien publica y en el orden de suscripción. Si un consumidor
 * falla, se registra y se sigue con los demás: un consumidor con errores no tumba al publicador.
 *
 * @author luisb
 */
public class Broker implements IPublisher {

    private static final Logger LOG = Logger.getLogger(Broker.class.getName());

    private final Map<Topicos, List<IConsumer>> suscripciones = new EnumMap<>(Topicos.class);

    public Broker() {
        for (Topicos topico : Topicos.values()) {
            suscripciones.put(topico, new CopyOnWriteArrayList<>());
        }
    }

    public void suscribir(Topicos topico, IConsumer consumidor) {
        suscripciones.get(Objects.requireNonNull(topico)).add(Objects.requireNonNull(consumidor));
    }

    public void desuscribir(Topicos topico, IConsumer consumidor) {
        suscripciones.get(Objects.requireNonNull(topico)).remove(consumidor);
    }

    @Override
    public void publicar(Topicos topico, String mensaje) {
        for (IConsumer consumidor : suscripciones.get(Objects.requireNonNull(topico))) {
            try {
                consumidor.recibir(topico, mensaje);
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "Un consumidor de " + topico + " falló con: " + mensaje, e);
            }
        }
    }
}
