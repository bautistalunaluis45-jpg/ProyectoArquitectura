package ModeloJuego.eda.jugador;

import ModeloJuego.eda.Campos;
import ModeloJuego.eda.IConsumer;
import ModeloJuego.eda.IPublisher;
import ModeloJuego.eda.Json;
import ModeloJuego.eda.Topicos;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;
import mensajeria.contratos.IMensajeCliente;
import mensajeria.contratos.IMensajeria;
import mensajeria.contratos.IObservadorBuzones;
import mensajeria.contratos.IReceptorMensajes;

/**
 * Conecta el nodo jugador con el Broker. No es un broker, solo reparte lo que llega:
 * - iniciar() se suscribe a EVENTOS y ERRORES.
 * - recibirMensaje() manda EVENTOS al Aplicador y ERRORES a ReceptorRechazos.
 * - publicar() manda los comandos al buzón del Broker.
 * - buzonRegistrado() vuelve a suscribirse cuando el Directorio avisa que el Broker arrancó o se
 *   reinició. Así no importa si la primera suscripción se perdió.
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
     * Se llama después de crear el Aplicador, porque el Aplicador necesita al conector para
     * publicar y el conector lo necesita para entregarle los EVENTOS.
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
            // por ejemplo, "Destinatario desconocido" si el Directorio todavía no conoce al Broker
            LOG.warning("No se pudo enviar " + operacion + " de " + topico + " al Broker (" + e.getMessage()
                    + "); al suscribirse se reintenta cuando el Directorio anuncie al BROKER");
        }
    }
}
