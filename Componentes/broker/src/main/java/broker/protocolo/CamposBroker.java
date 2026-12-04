package broker.protocolo;

/** Campos del JSON que el Broker lee o escribe. El resto del contenido no lo interpreta. */
public final class CamposBroker {
    private CamposBroker() { }

    public static final String OPERACION = "operacion";
    public static final String TOPICO = "topico";
    /** Lo AGREGA el Broker al reenviar: el buzón que publicó (si no, se perdería, porque el sobre dirá BROKER). */
    public static final String REMITENTE = "remitente";
    /** Si viene, el mensaje es solo para ese buzón (rechazos, respuesta de historial). */
    public static final String DESTINATARIO = "destinatario";
}
