package ensamblador;

import java.io.FileReader;
import java.io.IOException;
import java.net.ServerSocket;
import java.util.Properties;
import mensajeria.modelo.DireccionFisica;
import mensajeria.servicio.ConfiguracionMensajeria;

/**
 * Datos de red del nodo: dónde escucha y dónde está el Directorio Central.
 *
 * @author luisb
 */
public record ConfiguracionRed(String ipLocal, int puertoLocal, String ipDirectorio, int puertoDirectorio) {

    /** Cada cuántos segundos el nodo le avisa al Directorio que sigue vivo. */
    public static final int INTERVALO_ALIVE_SEGUNDOS = 5;

    /** Nombre del buzón del Broker. */
    public static final String BUZON_BROKER = "BROKER";

    ConfiguracionMensajeria paraMensajeria(String nombreBuzon) {
        return new ConfiguracionMensajeria(nombreBuzon,
                new DireccionFisica(ipLocal, puertoLocal),
                new DireccionFisica(ipDirectorio, puertoDirectorio),
                INTERVALO_ALIVE_SEGUNDOS);
    }

    /** Lee el archivo .config. Si nodo.puerto es 0 se usa un puerto libre. */
    public static ConfiguracionRed leer(String ruta) {
        Properties p = new Properties();
        try (FileReader lector = new FileReader(ruta)) {
            p.load(lector);
        } catch (IOException e) {
            throw new RuntimeException("No se pudo leer " + ruta, e);
        }
        int puerto = Integer.parseInt(p.getProperty("nodo.puerto").trim());
        if (puerto == 0) {
            puerto = puertoLibre();
        }
        return new ConfiguracionRed(p.getProperty("nodo.ip").trim(), puerto,
                p.getProperty("directorio.ip").trim(),
                Integer.parseInt(p.getProperty("directorio.puerto").trim()));
    }

    /** Pide al sistema un puerto libre, para abrir varios jugadores en la misma computadora. */
    private static int puertoLibre() {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
