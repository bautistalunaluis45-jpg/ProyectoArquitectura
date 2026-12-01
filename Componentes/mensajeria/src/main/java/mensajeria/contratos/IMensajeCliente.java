package mensajeria.contratos;

/** Vista restringida del mensaje para el cliente (juego). */
public interface IMensajeCliente {
    String getRemitente();
    String getDestinatario();
    void setDestinatario(String destinatario);
    String getContenido();
    void setContenido(String contenido);
}
