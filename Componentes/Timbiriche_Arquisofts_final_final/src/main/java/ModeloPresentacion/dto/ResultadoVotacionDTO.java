package ModeloPresentacion.dto;

/**
 * Estado de la votación para terminar la partida, tal como lo muestra la Vista.
 * Copia de presentación de ModeloJuego.ResultadoVotacion: la Vista y el Control usan este enum para no depender
 * del dominio. DTOMapper traduce entre ambos.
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
