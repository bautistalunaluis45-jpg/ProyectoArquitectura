package broker.protocolo;

/**
 * Lo que un nodo le puede pedir al Broker.
 */
public enum OperacionBroker {
    /** {"operacion":"SUSCRIBIR","topico":"EVENTOS"}: el remitente quiere recibir ese tópico. */
    SUSCRIBIR,
    /** {"operacion":"DESUSCRIBIR","topico":"EVENTOS"}: deja de recibirlo. */
    DESUSCRIBIR,
    /** {"operacion":"PUBLICAR","topico":"COMANDOS", ...}: reenviar a los suscritos (o solo al destinatario). */
    PUBLICAR
}
