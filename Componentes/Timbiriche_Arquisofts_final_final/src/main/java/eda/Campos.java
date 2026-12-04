package eda;

/**
 * Nombres de los campos de los mensajes JSON, en un solo lugar para que los dos nodos coincidan.
 *
 * @author luisb
 */
public final class Campos {

    private Campos() {
    }

    // Contenido
    public static final String TIPO_EVENTO = "tipoEvento";
    public static final String JUGADOR = "jugador";
    public static final String AVATAR = "avatar";
    public static final String VOTO = "voto";
    public static final String X = "x";
    public static final String Y = "y";
    public static final String SEMILLA = "semilla";
    public static final String SECUENCIA = "secuencia";
    public static final String DESDE = "desde";
    public static final String RECHAZO = "rechazo";

    // Protocolo con el NodoBroker (los usan los Conectores y el Broker, no el contenido del juego)
    /** SUSCRIBIR, DESUSCRIBIR o PUBLICAR. */
    public static final String OPERACION = "operacion";
    public static final String TOPICO = "topico";
    /** Opcional: el mensaje es solo para ese buzón (rechazos, respuesta de historial). */
    public static final String DESTINATARIO = "destinatario";
    /** Lo agrega el Broker al reenviar: el buzón que publicó. */
    public static final String REMITENTE = "remitente";
}
