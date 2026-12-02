package ensamblador;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.ServerSocket;
import mensajeria.modelo.DireccionFisica;
import mensajeria.servicio.ConfiguracionMensajeria;

/**
 * Dónde escucha este nodo y dónde está el Directorio Central.
 *
 * @param ipLocal          IP de ESTA máquina como la ven los demás (127.0.0.1 si todo corre en una sola)
 * @param puertoLocal      puerto TCP donde este nodo recibe mensajes
 * @param ipDirectorio     IP del Directorio Central
 * @param puertoDirectorio puerto del Directorio Central
 *
 * @author luisb
 */
public record ConfiguracionRed(String ipLocal, int puertoLocal, String ipDirectorio, int puertoDirectorio) {

    /** Cada cuántos segundos el nodo le avisa al Directorio que sigue vivo. */
    public static final int INTERVALO_ALIVE_SEGUNDOS = 5;

    ConfiguracionMensajeria paraMensajeria(String nombreBuzon) {
        return new ConfiguracionMensajeria(nombreBuzon,
                new DireccionFisica(ipLocal, puertoLocal),
                new DireccionFisica(ipDirectorio, puertoDirectorio),
                INTERVALO_ALIVE_SEGUNDOS);
    }

    /** Un puerto libre de esta máquina (para abrir varios jugadores en la misma computadora). */
    public static int puertoLibre() {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        } catch (IOException e) {
            throw new UncheckedIOException("No hay puertos libres", e);
        }
    }
}
