package mensajeria.contratos;

/** Interfaz pública del componente de mensajería. */
public interface IMensajeria {
    void iniciar();
    void detener();
    /** @throws IllegalArgumentException si el contenido no es JSON válido. */
    IMensajeCliente crearMensaje(String destinatario, String contenido);
    void enviarMensaje(IMensajeCliente mensaje);
    void activarBuzon();
    void desactivarBuzon();
    void agregarReceptor(IReceptorMensajes receptor);
    void removerReceptor(IReceptorMensajes receptor);
    void agregarObservadorBuzones(IObservadorBuzones observador);
    void removerObservadorBuzones(IObservadorBuzones observador);
}
