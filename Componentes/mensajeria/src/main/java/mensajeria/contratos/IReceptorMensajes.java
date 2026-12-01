package mensajeria.contratos;

/** Callback que implementa el cliente para ser notificado de mensajes NORMAL (Observer). */
public interface IReceptorMensajes {
    void recibirMensaje(IMensajeCliente mensaje);
}
