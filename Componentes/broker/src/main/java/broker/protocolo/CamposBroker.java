package broker.protocolo;

/**
 * Campos del JSON que el Broker lee o escribe. El resto del contenido no lo interpreta.
 */
public final class CamposBroker {
    private CamposBroker() { }

    public static final String OPERACION = "operacion";
    public static final String TOPICO = "topico";
    /**
     * El Broker lo agrega al reenviar: es el buzón que publicó (si no, se perdería, porque el sobre dice BROKER).
     */
    public static final String REMITENTE = "remitente";
    /** Si viene, el mensaje es solo para ese buzón (rechazos, respuesta de historial). */
    public static final String DESTINATARIO = "destinatario";
}
