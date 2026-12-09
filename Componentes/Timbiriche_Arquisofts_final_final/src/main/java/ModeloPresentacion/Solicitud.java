package ModeloPresentacion;

/**
 * Solicitud que un modelo mandó y que todavía no tiene respuesta.
 * Sirve para saber si un rechazo es para mí (los rechazos les llegan a todos los observadores) y
 * para darse cuenta, por el estado del dominio, de cuándo se aceptó.
 *
 * @author luisb
 */
public enum Solicitud {
    NINGUNA,
    SELECCION,
    VOTO,
    QUITAR_VOTO,
    PROPUESTA,
    ABANDONO
}
