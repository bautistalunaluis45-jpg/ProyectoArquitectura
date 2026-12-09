package ModeloJuego;

import java.util.List;

/**
 * Consultas del rol Registro: leen el estado del dominio sin modificarlo.
 *
 * @author luisb
 */
public interface IRegistroConsulta {

    public List<Avatar> getAvataresDisponibles();

    /** Lo usa el Modelo para saber si el registro aceptado es el suyo (nombre + avatar). */
    public List<Jugador> getJugadores();
}
