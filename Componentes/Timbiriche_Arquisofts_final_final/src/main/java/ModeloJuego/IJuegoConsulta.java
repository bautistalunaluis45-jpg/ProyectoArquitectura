package ModeloJuego;

import java.util.List;

/**
 * Consultas del rol Juego: leen el estado del dominio sin modificarlo.
 *
 * @author luisb
 */
public interface IJuegoConsulta {

    public List<Jugada> getJugadas() throws Exception;
    public Jugador getJugadorEnTurno() throws Exception;
    public List<Jugador> getJugadores() throws Exception;
    public PuntoSeleccionado getPuntoSeleccionado() throws Exception;
    public Jugada getUltimaJugada() throws Exception;
    public Votacion getVotacion();
    public ResultadoVotacion getResultadoVotacion();
    public int getDimension();
}
