package ModeloPresentacion.dto;

/**
 * Avatar que la Vista muestra y que el jugador elige al registrarse.
 * Copia de presentación de ModeloJuego.Avatar: la Vista y el Control usan este enum para no depender
 * del dominio. DTOMapper traduce entre ambos.
 *
 * @author luisb
 */
public enum AvatarDTO {
    TORTUGA,
    DELFIN,
    LOBO,
    OSO
}
