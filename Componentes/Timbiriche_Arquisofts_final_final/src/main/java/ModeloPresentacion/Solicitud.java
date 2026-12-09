package ModeloPresentacion;

/**
 * Solicitud que un modelo mandó y que todavía no tiene respuesta.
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
