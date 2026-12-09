package ModeloPresentacion;

/**
 * Todo lo que VistaJuego puede consultar del ModeloPresentacionJuego: las consultas de sus tres paneles
 * más saber si este jugador sigue en la partida. No expone ningún comando del modelo.
 *
 * @author luisb
 */
public interface IConsultaJuego extends IConsultaJugadores, IConsultaTablero, IConsultaVotacion {

    /** true desde que arranca la partida hasta que este jugador sale de ella o pasa a resultados. */
    public boolean isActivo();
}
