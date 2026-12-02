package eda;

/**
 * Valor del campo "tipoEvento" de los mensajes del EDA. Lo comparten los dos nodos: el Emisor
 * arma los comandos, el servidor los ejecuta y el Aplicador repite los aceptados en la réplica.
 *
 * Un comando y el evento que lo confirma usan el mismo tipo; lo que distingue al evento es que
 * trae "secuencia" (ya fue aceptado y tiene un lugar en el historial).
 *
 * @author luisb
 */
public enum TipoEvento {

    // Acciones del juego (comando del jugador -> evento del servidor)
    REGISTRAR_JUGADOR,
    VOTAR,
    QUITAR_VOTO,
    ABANDONAR,
    PROPONER_FIN,
    SELECCIONAR_PUNTO,

    /** Primer evento del historial: lleva la semilla del sorteo de turnos. */
    PARTIDA_CREADA,

    /** Comando: "mándame el historial desde 'desde'". No cambia la partida. */
    SOLICITAR_HISTORIAL,

    /** Mensaje de ERRORES: el comando del jugador fue rechazado; "rechazo" trae el Event. */
    RECHAZO
}
