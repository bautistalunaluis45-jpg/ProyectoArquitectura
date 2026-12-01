package Dominio;

import java.util.List;

/**
 * Consultas del rol Registro: leen el estado del dominio sin modificarlo.
 *
 * @author luisb
 */
public interface IRegistroConsulta {

    public List<Avatar> getAvataresDisponibles();
}
