package eda;

/**
 * Lo único que un productor conoce del EDA: publicar un mensaje en un tópico.
 * No sabe quién lo consume ni si el consumidor está en este nodo o en otro.
 *
 * @author luisb
 */
public interface IPublisher {

    void publicar(Topicos topico, String mensaje);
}
