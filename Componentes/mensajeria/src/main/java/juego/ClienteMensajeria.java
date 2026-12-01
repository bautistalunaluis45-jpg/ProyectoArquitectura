package juego;

import mensajeria.contratos.IMensajeCliente;
import mensajeria.contratos.IMensajeria;
import mensajeria.contratos.IReceptorMensajes;

/** Ejemplo de cliente del componente dentro de la capa del juego (sustituir por el adaptador real del MVC). */
public class ClienteMensajeria implements IReceptorMensajes {
    private final IMensajeria mensajeria;

    public ClienteMensajeria(IMensajeria mensajeria) {
        this.mensajeria = mensajeria;
        mensajeria.agregarReceptor(this);
    }

    public void enviar(String destinatario, String contenido) {
        IMensajeCliente m = mensajeria.crearMensaje(destinatario, contenido);
        mensajeria.enviarMensaje(m);
    }

    @Override public void recibirMensaje(IMensajeCliente mensaje) {
        System.out.println("[" + mensaje.getRemitente() + " -> " + mensaje.getDestinatario() + "] " + mensaje.getContenido());
    }
}
