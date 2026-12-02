package eda;

import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;
import mensajeria.contratos.IMensajeCliente;
import mensajeria.contratos.IMensajeria;
import mensajeria.contratos.IReceptorMensajes;

/**
 * Frontera entre el EDA (tópicos) y Mensajería (buzones). Es la MISMA clase en los dos nodos:
 * lo que cambia es a qué tópicos la suscribe cada Ensamblador.
 *  - Jugador:  suscrita a COMANDOS (salen hacia el servidor).
 *  - Servidor: suscrita a EVENTOS y ERRORES (salen hacia los jugadores).
 *
 * Broker -> red (IConsumer): el destino lo decide quien publicó, en el campo "destinatario"; el
 *   Puente le agrega "topico" para que el otro nodo sepa dónde publicarlo.
 * Red -> Broker (IReceptorMensajes): agrega "remitente" con el buzón real que reporta Mensajería
 *   (reemplaza cualquier "remitente" falsificado en el contenido) y publica en el tópico que trae.
 *
 * Ni el Emisor ni el Aplicador ni Mensajería conocen al otro mundo: solo el Puente.
 * Atrapa toda excepción: una falla de Mensajería no debe llegarle al publicador ni tumbar el hilo
 * de recepción de Mensajería.
 *
 * @author luisb
 */
public class PuenteMensajeria implements IConsumer, IReceptorMensajes {

    private static final Logger LOG = Logger.getLogger(PuenteMensajeria.class.getName());

    private final IMensajeria mensajeria;
    private final IPublisher publisher;

    /**
     * Tópico del mensaje que se está publicando en el Broker porque ACABA de llegar de la red
     * (null si ninguno). Evita reenviar a la red ESE MISMO mensaje si por error el Puente está
     * suscrito a su tópico (eco infinito). Solo bloquea ese tópico: las respuestas que el nodo
     * publique en otro tópico durante la misma llamada (p. ej. el servidor responde un COMANDO
     * con un EVENTO, en el mismo hilo) sí salen.
     */
    private final ThreadLocal<Topicos> entrando = new ThreadLocal<>();

    public PuenteMensajeria(IMensajeria mensajeria, IPublisher publisher) {
        this.mensajeria = Objects.requireNonNull(mensajeria);
        this.publisher = Objects.requireNonNull(publisher);
    }

    // ------------------------------------------------------------------ Broker -> red

    @Override
    public void recibir(Topicos topico, String mensaje) {
        if (topico == entrando.get()) {
            return;                                   // es el mismo mensaje que llegó: no se devuelve
        }
        try {
            String destino = Json.extraer(mensaje, Campos.DESTINATARIO);
            if (destino == null || destino.isBlank()) {
                LOG.warning("Mensaje de " + topico + " sin destinatario: " + mensaje);
                return;
            }
            String contenido = Json.agregar(mensaje, Campos.TOPICO, topico.name());
            mensajeria.enviarMensaje(mensajeria.crearMensaje(destino, contenido));
        } catch (RuntimeException e) {
            // p. ej. "Destinatario desconocido" mientras el directorio local aún no se sincroniza
            LOG.log(Level.WARNING, "No se pudo enviar por Mensajería: " + mensaje, e);
        }
    }

    // ------------------------------------------------------------------ red -> Broker

    @Override
    public void recibirMensaje(IMensajeCliente mensaje) {
        try {
            String contenido = Json.agregar(mensaje.getContenido(), Campos.REMITENTE, mensaje.getRemitente());
            Topicos topico = Topicos.valueOf(Json.extraer(contenido, Campos.TOPICO));
            entrando.set(topico);
            try {
                publisher.publicar(topico, contenido);
            } finally {
                entrando.remove();
            }
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "Mensaje recibido inválido de " + mensaje.getRemitente()
                    + ": " + mensaje.getContenido(), e);
        }
    }
}
