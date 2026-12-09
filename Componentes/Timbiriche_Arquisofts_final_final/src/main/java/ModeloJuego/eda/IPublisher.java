package ModeloJuego.eda;

/**
 * Publica un mensaje en un tópico.
 *
 * @author luisb
 */
public interface IPublisher {

    void publicar(Topicos topico, String mensaje);
}
