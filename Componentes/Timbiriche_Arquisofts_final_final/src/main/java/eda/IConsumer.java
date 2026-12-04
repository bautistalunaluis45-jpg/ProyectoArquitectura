package eda;

/**
 * Un consumidor recibe los mensajes de un tópico. Se los entrega el Conector de su nodo, que es el
 * que se suscribió por red en el NodoBroker (ConectorJugador: EVENTOS -> Aplicador, ERRORES ->
 * ReceptorRechazos; ConectorPartida: COMANDOS -> Ejecutor).
 *
 * @author luisb
 */
public interface IConsumer {

    void recibir(Topicos topico, String mensaje);
}
