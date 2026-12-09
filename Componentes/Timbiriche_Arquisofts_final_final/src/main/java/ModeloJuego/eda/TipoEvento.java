package ModeloJuego.eda;

/**
 * Valores del campo "tipoEvento". Los usan los dos nodos: el Emisor arma los comandos, el
 * servidor los ejecuta y el Aplicador repite en la réplica los que se aceptaron.
 *
 * Un comando y su evento usan el mismo tipo. La diferencia es que el evento trae "secuencia",
 * porque ya se aceptó y tiene su lugar en el historial.
 *
 * @author luisb
 */
public enum TipoEvento {

    // Acciones del juego (el jugador manda el comando y el servidor responde con el evento)
    REGISTRAR_JUGADOR,
    VOTAR,
    QUITAR_VOTO,
    ABANDONAR,
    PROPONER_FIN,
    SELECCIONAR_PUNTO,

    /** Primer evento del historial: lleva la semilla del sorteo de turnos. */
    PARTIDA_CREADA,

    /** Comando para pedir el historial a partir de 'desde'. No cambia la partida. */
    SOLICITAR_HISTORIAL,

    /** Se manda por ERRORES cuando se rechaza un comando; el campo "rechazo" trae el Event. */
    RECHAZO
}
