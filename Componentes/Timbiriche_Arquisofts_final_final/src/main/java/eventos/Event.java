package eventos;

/**
 * Hechos que viajan por el observer push. El evento solo dice QUÉ pasó;
 * quien lo recibe consulta el detalle con un get.
 */
public enum Event {

    // ------------------------------------------------------------------
    // Dominio -> Modelo (los 9 notificar que emite Partida)
    // ------------------------------------------------------------------

    /** Un jugador se registró. */
    JUGADOR_REGISTRADO,

    /** La partida arrancó: tablero creado y primer turno fijado. */
    JUEGO_INICIADO,

    /** Se seleccionó un punto. */
    PUNTO_SELECCIONADO,

    /** Se deseleccionó el punto, o se limpió por un abandono. */
    PUNTO_DESELECCIONADO,

    /** Se trazó una línea. */
    LINEA_TRAZADA,

    /** Cambió el jugador en turno. */
    CAMBIO_TURNO,

    /** Un jugador abandonó, en el lobby o en la partida. */
    JUGADOR_ABANDONO,

    /** Se registró, quitó o resolvió un voto. */
    VOTO_REGISTRADO,

    /** La partida terminó: tablero completo, acuerdo de fin o un solo jugador. */
    JUEGO_TERMINADO,

    // ------------------------------------------------------------------
    // Modelo -> Modelo / Vista (no los emite el Dominio)
    // ------------------------------------------------------------------

    /**
     * Este jugador pasa a la pantalla de resultados. Lo emite ModeloPresentacionJuego (solo para
     * los jugadores que siguen en la partida) y lo escuchan VistaJuego y ModeloFinal.
     */
    RESULTADOS_SOLICITADOS,

    // ------------------------------------------------------------------
    // Dominio -> Modelo: solicitud RECHAZADA (sustituyen a las excepciones).
    // Le llegan a todos los observadores; solo lo maneja el Modelo que tiene una solicitud
    // pendiente. El texto que ve el usuario lo decide la Vista (View.MensajesError).
    // ------------------------------------------------------------------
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
