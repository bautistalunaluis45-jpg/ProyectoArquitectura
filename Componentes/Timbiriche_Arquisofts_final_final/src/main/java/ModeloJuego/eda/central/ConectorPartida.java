package ModeloJuego.eda.central;

import ModeloJuego.eda.Campos;
import ModeloJuego.eda.IConsumer;
import ModeloJuego.eda.IPublisher;
import ModeloJuego.eda.Json;
import ModeloJuego.eda.Topicos;
import java.util.logging.Level;
import java.util.logging.Logger;
import mensajeria.contratos.IMensajeCliente;
import mensajeria.contratos.IMensajeria;
import mensajeria.contratos.IObservadorBuzones;
import mensajeria.contratos.IReceptorMensajes;

/**
 * Conecta el nodo de la Partida con el Broker. Solo tiene un consumidor.
 *
 * @author luisb
 */
public class ConectorPartida implements IPublisher, IReceptorMensajes, IObservadorBuzones {

    private static final Logger LOG = Logger.getLogger(ConectorPartida.class.getName());

    private final IMensajeria mensajeria;
    /** Nombre del buzón del Broker (lo da el Ensamblador). */
    private final String broker;
    private IConsumer ejecutor;

    public ConectorPartida(IMensajeria mensajeria, String broker) {
        this.mensajeria = mensajeria;
        this.broker = broker;
    }

    /**
     * Se llama después de crear el Ejecutor: el Ejecutor publica con este conector y el conector le entrega los COMANDOS.
     */
    public void conectar(IConsumer ejecutor) {
        this.ejecutor = ejecutor;
    }

    /** Se suscribe en el Broker a lo que este nodo consume. */
    public void iniciar() {
        enviarAlBroker("SUSCRIBIR", Topicos.COMANDOS, Json.vacio());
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
            if (topico == Topicos.COMANDOS) {
                ejecutor.recibir(topico, mensaje.getContenido());
            } else {
                LOG.warning("Tópico inesperado en el nodo partida: " + topico);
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
            LOG.warning("El Broker se dio de baja: no llegarán comandos hasta que vuelva");
        }
    }

    /** Agrega "topico" y "operacion" al mensaje y lo manda al buzón del Broker. */
    private void enviarAlBroker(String operacion, Topicos topico, String json) {
        try {
            String contenido = Json.agregar(Json.agregar(json, Campos.TOPICO, topico.name()), Campos.OPERACION, operacion);
            mensajeria.enviarMensaje(mensajeria.crearMensaje(broker, contenido));
        } catch (RuntimeException e) {
            LOG.warning("No se pudo enviar al Broker: " + e.getMessage());
        }
    }
}
