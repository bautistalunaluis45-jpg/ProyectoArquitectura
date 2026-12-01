package directorio.contratos;

import java.util.List;
import directorio.modelo.EntradaDirectorio;

/**
 * Registro de buzones activos. Las implementaciones DEBEN ser thread-safe.
 * registrar() sobre un nombre existente reemplaza la dirección y reinicia ultimoAlive (reconexión).
 * desactivar() devuelve la entrada eliminada o null si no existía.
 * registrarAlive() ignora nombres no registrados.
 * removerExpirados() elimina y devuelve los buzones cuyo último ALIVE (hora de recepción del Central)
 * supera timeoutSegundos.
 */
public interface IRegistroBuzones {
    void registrar(EntradaDirectorio entrada);
    EntradaDirectorio desactivar(String nombreJugador);
    void registrarAlive(String nombreJugador);
    boolean existe(String nombreJugador);
    List<EntradaDirectorio> obtenerEntradas();
    List<EntradaDirectorio> removerExpirados(int timeoutSegundos);
}
