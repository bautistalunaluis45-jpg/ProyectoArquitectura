package ModeloJuego;

/**
 * Acciones del rol Registro: modifican el estado del dominio.
 *
 * @author luisb
 */
public interface IRegistroAcciones {

    public void registrarJugador(String nombre, Avatar avatar) throws Exception;
}
