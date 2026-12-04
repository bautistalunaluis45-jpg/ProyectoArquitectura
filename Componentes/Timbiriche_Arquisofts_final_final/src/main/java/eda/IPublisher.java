package eda;

/**
 * Lo único que un productor conoce del EDA: publicar un mensaje en un tópico.
 * No sabe quién lo consume ni en qué nodo está: el Conector lo manda al NodoBroker, que lo reenvía
 * a los suscritos del tópico.
 *
 * @author luisb
 */
public interface IPublisher {

    void publicar(Topicos topico, String mensaje);
}
