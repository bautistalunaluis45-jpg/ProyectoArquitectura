package ModeloJuego.eda;

/**
 * Publica un mensaje en un tópico. Quien publica no sabe quién lo va a recibir: el conector
 * lo manda al Broker y el Broker lo reenvía a los suscritos.
 *
 * @author luisb
 */
public interface IPublisher {

    void publicar(Topicos topico, String mensaje);
}
