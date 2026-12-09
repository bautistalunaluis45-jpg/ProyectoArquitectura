package ModeloPresentacion.dto;

/**
 * Voto que el jugador manda desde la Vista (terminar o seguir con la partida).
 * Es igual a ModeloJuego.Voto; existe para que la Vista y el Control no dependan del dominio.
 * DTOMapper hace la conversión.
 *
 * @author luisb
 */
public enum VotoDTO {
    FAVOR,
    EN_CONTRA
}
