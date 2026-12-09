package ModeloPresentacion.dto;

/**
 * Voto que el jugador emite desde la Vista (terminar o continuar la partida).
 * Copia de presentación de ModeloJuego.Voto: la Vista y el Control usan este enum para no depender
 * del dominio. DTOMapper traduce entre ambos.
 *
 * @author luisb
 */
public enum VotoDTO {
    FAVOR,
    EN_CONTRA
}
