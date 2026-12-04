package eda.jugador;

import eda.Campos;
import eda.IConsumer;
import eda.IPublisher;
import eda.Json;
import eda.Topicos;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;
import mensajeria.contratos.IMensajeCliente;
import mensajeria.contratos.IMensajeria;
import mensajeria.contratos.IObservadorBuzones;
import mensajeria.contratos.IReceptorMensajes;

/**
 * Conexión FIJA del nodo jugador con el NodoBroker. No es un broker: no hay mapa ni lista de
 * consumidores, solo "si llega esto, llamo a este".
 *  - iniciar(): manda SUSCRIBIR de EVENTOS y ERRORES (los tópicos ya existen: los creó el Broker).
 *  - recibirMensaje(): EVENTOS -> aplicador; ERRORES -> receptorRechazos.
 *  - publicar(): manda PUBLICAR al buzón del Broker (el Emisor y el Aplicador publican COMANDOS).
 *  - buzonRegistrado(BROKER): el Directorio anunció al Broker (arrancó o se reinició): se vuelve a
 *    suscribir. Así no importa si el primer SUSCRIBIR se perdió porque aún no se sabía dónde estaba.
 *
 * @author luisb
 */
public class ConectorJugador implements IPublisher, IReceptorMensajes, IObservadorBuzones {

    private static final Logger LOG = Logger.getLogger(ConectorJugador.class.getName());

    private final IMensajeria mensajeria;
    /** Nombre del buzón del Broker (lo da el Ensamblador). */
    private final String broker;
    private IConsumer aplicador;
    private IConsumer receptorRechazos;

    public ConectorJugador(IMensajeria mensajeria, String broker) {
        this.mensajeria = Objects.requireNonNull(mensajeria);
        this.broker = Objects.requireNonNull(broker);
    }

    /**
     * Segunda fase del ensamblado: el Aplicador necesita al conector para publicar y el conector
     * necesita al Aplicador para entregarle los EVENTOS.
     */
    public void conectar(IConsumer aplicador, IConsumer receptorRechazos) {
        this.aplicador = Objects.requireNonNull(aplicador);
        this.receptorRechazos = Objects.requireNonNull(receptorRechazos);
    }

    /** Se suscribe en el Broker a lo que este nodo consume. */
    public void iniciar() {
        enviarAlBroker("SUSCRIBIR", Topicos.EVENTOS, Json.vacio());
        enviarAlBroker("SUSCRIBIR", Topicos.ERRORES, Json.vacio());
    }

    @Override
    public void publicar(Topicos topico, String mensaje) {
        enviarAlBroker("PUBLICAR", topico, mensaje);
    }

    @Override
    public void recibirMensaje(IMensajeCliente mensaje) {
        if (!broker.equals(mensaje.getRemitente())) {
            LOG.warning("Mensaje que no viene del Broker (" + mensaje.getRemitente() + "); se ignora");
            return;
        }
        try {
            Topicos topico = Topicos.valueOf(Json.extraer(mensaje.getContenido(), Campos.TOPICO));
            switch (topico) {
                case EVENTOS -> aplicador.recibir(topico, mensaje.getContenido());
                case ERRORES -> receptorRechazos.recibir(topico, mensaje.getContenido());
                default -> LOG.warning("Tópico inesperado en el nodo jugador: " + topico);
            }
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "Mensaje inválido del Broker: " + mensaje.getContenido(), e);
        }
    }

    @Override
    public void buzonRegistrado(String nombreBuzon) {
        if (broker.equals(nombreBuzon)) {
            iniciar();
        }
    }

    @Override
    public void buzonDesactivado(String nombreBuzon) {
        if (broker.equals(nombreBuzon)) {
            LOG.warning("El Broker se dio de baja: no llegarán eventos hasta que vuelva");
        }
    }

    /** Agrega "topico" y "operacion" al mensaje y lo manda al buzón del Broker. */
    private void enviarAlBroker(String operacion, Topicos topico, String json) {
        try {
            String contenido = Json.agregar(Json.agregar(json, Campos.TOPICO, topico.name()), Campos.OPERACION, operacion);
            mensajeria.enviarMensaje(mensajeria.crearMensaje(broker, contenido));
        } catch (RuntimeException e) {
            // p. ej. "Destinatario desconocido" mientras el Directorio aún no anuncia al Broker
            LOG.warning("No se pudo enviar " + operacion + " de " + topico + " al Broker (" + e.getMessage()
                    + "); al suscribirse se reintenta cuando el Directorio anuncie al BROKER");
        }
    }
}
