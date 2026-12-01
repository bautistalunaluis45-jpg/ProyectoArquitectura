package mensajeria.interno;

import mensajeria.modelo.DireccionFisica;

public interface IConsultaDirectorio {
    boolean existe(String nombreJugador);
    DireccionFisica obtenerDireccionFisica(String nombreJugador);
}
