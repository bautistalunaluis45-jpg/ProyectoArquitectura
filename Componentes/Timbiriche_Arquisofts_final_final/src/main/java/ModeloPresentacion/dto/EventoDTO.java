package ModeloPresentacion.dto;

/**
 * Lo que los modelos de presentación les avisan a las vistas. Tiene los mismos valores que
 * ModeloJuego.Event; existe para que la Vista no dependa del dominio. DTOMapper hace la conversión.
 *
 * @author luisb
 */
public enum EventoDTO {

    // Avisos que vienen de la Partida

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

    // Eventos entre modelos y vistas (la Partida no los manda)

    /**
     * El jugador pasa a la pantalla de resultados. Lo manda ModeloPresentacionJuego, solo a los
     * jugadores que siguen en la partida, y lo reciben VistaJuego y ModeloFinal.
     */
    RESULTADOS_SOLICITADOS,

    // Rechazos: la Partida los manda en lugar de lanzar excepciones.
    // Les llegan a todos los observadores, pero solo los atiende el modelo que tenía una solicitud
    // pendiente. El texto que se muestra lo decide la Vista (View.MensajesError) a partir de EventoDTO.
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

    EventoDTO() {
        this(false);
    }

    EventoDTO(boolean rechazo) {
        this.rechazo = rechazo;
    }

    /** true si el evento avisa que una solicitud fue rechazada. */
    public boolean esRechazo() {
        return rechazo;
    }
}
