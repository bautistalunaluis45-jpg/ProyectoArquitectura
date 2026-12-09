package ModeloPresentacion;

/**
 * Lo que VistaJuego puede consultar de ModeloPresentacionJuego: los datos de sus tres paneles
 * y si el jugador sigue en la partida. No tiene comandos.
 *
 * @author luisb
 */
public interface IConsultaJuego extends IConsultaJugadores, IConsultaTablero, IConsultaVotacion {

    /** true desde que arranca la partida hasta que este jugador sale de ella o pasa a resultados. */
    public boolean isActivo();
}
