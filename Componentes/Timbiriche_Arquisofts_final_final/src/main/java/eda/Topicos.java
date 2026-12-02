package eda;

/**
 * Canales del EDA. El nombre del tópico viaja dentro del JSON (campo "topico") cuando el mensaje
 * cruza la red, para que el nodo que lo recibe lo publique en el mismo canal.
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
