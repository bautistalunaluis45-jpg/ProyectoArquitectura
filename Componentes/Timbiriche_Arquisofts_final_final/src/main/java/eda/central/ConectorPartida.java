package eda.central;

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
 * Conexión FIJA del nodo partida con el NodoBroker. No es un broker: un solo consumidor.
 *  - iniciar(): manda SUSCRIBIR de COMANDOS (el tópico ya existe: lo creó el Broker).
 *  - recibirMensaje(): COMANDOS -> ejecutor. El "remitente" del JSON lo puso el Broker.
 *  - publicar(): manda PUBLICAR al buzón del Broker. EVENTOS sin destinatario (a todos los
 *    suscritos); ERRORES y respuesta de historial con destinatario (solo a ese jugador).
 *  - buzonRegistrado(BROKER): se vuelve a suscribir.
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
        this.mensajeria = Objects.requireNonNull(mensajeria);
        this.broker = Objects.requireNonNull(broker);
    }

    /** Segunda fase del ensamblado: el Ejecutor publica con este conector y el conector le entrega COMANDOS. */
    public void conectar(IConsumer ejecutor) {
        this.ejecutor = Objects.requireNonNull(ejecutor);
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
            LOG.warning("No se pudo enviar " + operacion + " de " + topico + " al Broker (" + e.getMessage()
                    + "); al suscribirse se reintenta cuando el Directorio anuncie al BROKER");
        }
    }
}
