package ModeloJuego;

/**
 * Eventos que se mandan a los observadores. Solo indican qué pasó; quien los recibe pide los detalles con los get.
 */
public enum Event {

    // Eventos que la Partida les manda a los modelos

    JUGADOR_REGISTRADO,

    JUEGO_INICIADO,

    PUNTO_SELECCIONADO,

    PUNTO_DESELECCIONADO,

    LINEA_TRAZADA,

    CAMBIO_TURNO,

    JUGADOR_ABANDONO,

    VOTO_REGISTRADO,

    JUEGO_TERMINADO,

    // Eventos entre modelos y vistas (la Partida no los manda)

    /**
     * El jugador pasa a la pantalla de resultados. Lo manda ModeloPresentacionJuego, solo a los
     * jugadores que siguen en la partida, y lo reciben VistaJuego y ModeloFinal.
     */
    RESULTADOS_SOLICITADOS,

    // Rechazos (en lugar de excepciones)
    PARTIDA_EN_CURSO(true),
    PARTIDA_COMPLETA(true),
    PARTIDA_NO_INICIADA(true),
    PARTIDA_TERMINADA(true),
    NOMBRE_VACIO(true),
    NOMBRE_MUY_LARGO(true),
    NOMBRE_REPETIDO(true),
    AVATAR_OCUPADO(true),
    JUGADOR_NO_EXISTE(true),
    NO_ES_TU_TURNO(true),
    VISTA_DESACTUALIZADA(true),
    JUGADA_INVALIDA(true),
    SIN_VOTACION(true),
    VOTACION_EN_CURSO(true),
    YA_VOTASTE(true),
    NO_HAS_VOTADO(true),
    VOTO_EN_CONTRA_EN_LOBBY(true),
    SOLO_EN_SALA_DE_ESPERA(true);

    private final boolean rechazo;

    Event() {
        this(false);
    }

    Event(boolean rechazo) {
        this.rechazo = rechazo;
    }

    /** true si el evento avisa que una solicitud fue rechazada. */
    public boolean esRechazo() {
        return rechazo;
    }
}
