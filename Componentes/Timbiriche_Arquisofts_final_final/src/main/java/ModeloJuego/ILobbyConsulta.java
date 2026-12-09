package ModeloJuego;

import java.util.List;

/**
 * Consultas del rol Lobby: leen el estado del dominio sin modificarlo.
 *
 * @author luisb
 */
public interface ILobbyConsulta {

    public Votacion getVotacion();
    public List<Jugador> getJugadores() throws Exception;
}
