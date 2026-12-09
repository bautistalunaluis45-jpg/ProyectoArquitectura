package ModeloPresentacion.dto;

/**
 * Estado de la votación para terminar la partida, como lo muestra la Vista.
 * Es igual a ModeloJuego.ResultadoVotacion; existe para que la Vista no dependa del dominio.
 * DTOMapper hace la conversión.
 *
 * @author luisb
 */
public enum ResultadoVotacionDTO {
    GANO_A_FAVOR,
    GANO_EN_CONTRA,
    EMPATE,
    EN_PROCESO,
    SIN_JUGADORES,
    SIN_VOTACION
}
