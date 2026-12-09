package ModeloJuego;

import java.util.List;

/**
 * Consultas del rol Final. Este rol no tiene acciones sobre el dominio.
 *
 * @author luisb
 */
public interface IFinalConsulta {

    public List<Jugador> getClasificacion() throws Exception;
    public List<Jugador> getGanadores() throws Exception;
}
