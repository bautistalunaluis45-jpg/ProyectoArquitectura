package ModeloJuego.eda;

/**
 * Recibe los mensajes de un tópico. Se los entrega el conector de su nodo, que es el que está
 * suscrito en el Broker. En el jugador, EVENTOS va al Aplicador y ERRORES a ReceptorRechazos;
 * en la Partida, COMANDOS va al Ejecutor.
 *
 * @author luisb
 */
public interface IConsumer {

    void recibir(Topicos topico, String mensaje);
}
