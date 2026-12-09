package ModeloJuego;

/**
 * Acciones del rol Juego: modifican el estado del dominio.
 *
 * @author luisb
 */
public interface IJuegoAcciones {

    public void seleccionarPunto(int x, int y, String nombre) throws Exception;
    public void abandonar(String nombre) throws Exception;
    public void votar(Voto voto, String nombre) throws Exception;
    public void proponerFin(String nombre) throws Exception;
}
