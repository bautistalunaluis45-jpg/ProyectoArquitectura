package ModeloJuego;

/**
 * Acciones del rol Lobby: modifican el estado del dominio.
 *
 * @author luisb
 */
public interface ILobbyAcciones {

    public void votar(Voto voto, String nombre) throws Exception;
    public void quitarVoto(String nombre) throws Exception;
    public void abandonar(String nombre) throws Exception;
}
