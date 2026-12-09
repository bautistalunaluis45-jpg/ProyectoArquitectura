package ModeloJuego;

import java.util.List;

/**
 * Consultas del rol Registro: leen el estado del dominio sin modificarlo.
 *
 * @author luisb
 */
public interface IRegistroConsulta {

    public List<Avatar> getAvataresDisponibles();

    /**
     * Lo usa el modelo para saber si el registro que se aceptó es el suyo (por nombre y avatar).
     */
    public List<Jugador> getJugadores();
}
