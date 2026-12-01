package mensajeria.interno;

import mensajeria.modelo.EntradaDirectorio;

public interface IActualizacionDirectorio {
    void agregar(EntradaDirectorio entrada);
    void eliminar(String nombreJugador);
}
