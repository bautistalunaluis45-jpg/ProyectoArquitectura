package ModeloPresentacion;

/**
 * La solicitud propia que un Modelo envió al dominio y que todavía no tiene respuesta.
 * Sirve para saber si un evento de rechazo es MÍO (los rechazos les llegan a todos los
 * observadores) y para reconocer, por el estado del dominio, cuándo la solicitud se aceptó.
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
