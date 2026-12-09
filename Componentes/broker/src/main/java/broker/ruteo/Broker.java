package broker.ruteo;

import broker.protocolo.CamposBroker;
import broker.protocolo.JsonMinimo;
import broker.protocolo.OperacionBroker;
import java.util.logging.Level;
import java.util.logging.Logger;
import mensajeria.contratos.IMensajeCliente;
import mensajeria.contratos.IMensajeria;
import mensajeria.contratos.IObservadorBuzones;
import mensajeria.contratos.IReceptorMensajes;

/**
 * Reenvía mensajes según su tópico.
 */
public class Broker implements IReceptorMensajes, IObservadorBuzones {

    private static final Logger LOG = Logger.getLogger(Broker.class.getName());

    private final IMensajeria mensajeria;
    private final TablaSuscripciones suscripciones;

    public Broker(IMensajeria mensajeria, TablaSuscripciones suscripciones) {
        this.mensajeria = mensajeria;
        this.suscripciones = suscripciones;
    }

    /** Da de alta un tópico. Solo lo llama el EnsambladorBroker al arrancar. */
    public void crearTopico(String topico) {
        suscripciones.crearTopico(topico);
    }

    // Métodos de IReceptorMensajes

    @Override
    public synchronized void recibirMensaje(IMensajeCliente mensaje) {
        String remitente = mensaje.getRemitente();
        String contenido = mensaje.getContenido();
        try {
            OperacionBroker operacion = OperacionBroker.valueOf(JsonMinimo.extraer(contenido, CamposBroker.OPERACION));
            String topico = JsonMinimo.extraer(contenido, CamposBroker.TOPICO);
            if (!suscripciones.existe(topico)) {
                LOG.warning("Tópico inexistente '" + topico + "' (" + operacion + " de " + remitente + "); se descarta");
                return;
            }
            switch (operacion) {
                case SUSCRIBIR -> suscripciones.agregar(topico, remitente);
                case DESUSCRIBIR -> suscripciones.quitar(topico, remitente);
                case PUBLICAR -> rutear(topico, JsonMinimo.agregar(contenido, CamposBroker.REMITENTE, remitente));
            }
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "Mensaje inválido de " + remitente + ": " + contenido, e);
        }
    }

    // Métodos de IObservadorBuzones

    @Override
    public void buzonRegistrado(String nombreBuzon) {
        LOG.fine("Buzón registrado en el Directorio: " + nombreBuzon);
    }

    @Override
    public synchronized void buzonDesactivado(String nombreBuzon) {
        suscripciones.quitarBuzon(nombreBuzon);
        LOG.info("Buzón dado de baja; se quitan sus suscripciones: " + nombreBuzon);
    }


    private void rutear(String topico, String contenido) {
        String destinatario = JsonMinimo.extraer(contenido, CamposBroker.DESTINATARIO);
        if (destinatario != null && !destinatario.isBlank()) {
            if (suscripciones.estaSuscrito(topico, destinatario)) {
                reenviar(destinatario, contenido);
            } else {
                LOG.warning(destinatario + " no está suscrito a " + topico + "; se descarta: " + contenido);
            }
            return;
        }
        for (String buzon : suscripciones.suscritos(topico)) {
            reenviar(buzon, contenido);
        }
    }

    private void reenviar(String buzon, String contenido) {
        try {
            mensajeria.enviarMensaje(mensajeria.crearMensaje(buzon, contenido));
        } catch (RuntimeException e) {
            // por ejemplo, "Destinatario desconocido" si el buzón ya se dio de baja
            LOG.log(Level.WARNING, "No se pudo reenviar a " + buzon, e);
        }
    }
}
