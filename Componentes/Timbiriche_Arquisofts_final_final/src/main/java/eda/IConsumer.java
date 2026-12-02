package eda;

/**
 * Un consumidor recibe los mensajes de los tópicos a los que se suscribió en el Broker.
 * Se le entrega también el tópico, porque un mismo consumidor puede estar en varios.
 *
 * @author luisb
 */
public interface IConsumer {

    void recibir(Topicos topico, String mensaje);
}
