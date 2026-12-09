package ModeloPresentacion.dto;

/**
 * Avatar que el jugador elige al registrarse y que se muestra en la Vista.
 * Es igual a ModeloJuego.Avatar; existe para que la Vista y el Control no dependan del dominio.
 * DTOMapper hace la conversión.
 *
 * @author luisb
 */
public enum AvatarDTO {
    TORTUGA,
    DELFIN,
    LOBO,
    OSO
}
