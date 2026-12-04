package eda;

/**
 * Tópicos que Jugador y Partida conocen de antemano (escritos en su código). Deben coincidir con
 * EnsambladorBroker.TOPICOS, que es donde se dan de alta. Para el Broker son solo texto: los
 * Conectores mandan topico.name() en el campo "topico".
 *
 * @author luisb
 */
public enum Topicos {

    /** Peticiones de un jugador al servidor. Pueden aceptarse o rechazarse. */
    COMANDOS,

    /** Hechos que el servidor ya aceptó, numerados con "secuencia". Van a todos los jugadores. */
    EVENTOS,

    /** Rechazos del servidor. Van solo al jugador que hizo la petición. */
    ERRORES
}
