package View;

import eventos.Event;

/**
 * Traduce un evento de solicitud rechazada al texto que ve el usuario. El dominio solo dice QUÉ
 * falló (el valor del evento); el texto es decisión de la Vista.
 *
 * @author luisb
 */
public final class MensajesError {

    private MensajesError() {
    }

    /** Texto del error, o null si el evento no es un error. */
    public static String de(Event evento) {
        return switch (evento) {
            case PARTIDA_EN_CURSO -> "La partida ya está en curso";
            case PARTIDA_COMPLETA -> "La partida ya está completa";
            case PARTIDA_NO_INICIADA -> "La partida aún no ha comenzado";
            case PARTIDA_TERMINADA -> "La partida ya terminó";
            case NOMBRE_VACIO -> "El nombre está vacío";
            case NOMBRE_MUY_LARGO -> "El nombre no puede superar los 15 caracteres";
            case NOMBRE_REPETIDO -> "Este nombre ya está registrado";
            case AVATAR_OCUPADO -> "Este avatar ya está ocupado";
            case JUGADOR_NO_EXISTE -> "Este jugador no existe en partida";
            case NO_ES_TU_TURNO -> "No estás en turno actualmente";
            case VISTA_DESACTUALIZADA -> "Tu vista está desactualizada";
            case JUGADA_INVALIDA -> "Esa jugada no es válida";
            case SIN_VOTACION -> "No hay una votación en curso";
            case VOTACION_EN_CURSO -> "Ya hay una votación en curso";
            case YA_VOTASTE -> "Usted ya ha votado";
            case NO_HAS_VOTADO -> "Usted no ha votado";
            case VOTO_EN_CONTRA_EN_LOBBY -> "En el lobby no se permiten votos en contra";
            case SOLO_EN_SALA_DE_ESPERA -> "Solo se puede quitar el voto en la sala de espera";
            default -> null;
        };
    }
}
