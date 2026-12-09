package ModeloJuego.eda;

/**
 * Recibe los mensajes de un tópico. Se los entrega el conector de su nodo, que es el que está suscrito en el Broker.
 *
 * @author luisb
 */
public interface IConsumer {

    void recibir(Topicos topico, String mensaje);
}
