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

    // Transporte (los usan el Puente y el servidor, no el contenido del juego)
    public static final String DESTINATARIO = "destinatario";
    public static final String REMITENTE = "remitente";
    public static final String TOPICO = "topico";
}
