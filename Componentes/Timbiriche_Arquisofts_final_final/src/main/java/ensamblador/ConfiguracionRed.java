package ensamblador;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import mensajeria.modelo.DireccionFisica;
import mensajeria.servicio.ConfiguracionMensajeria;

/**
 * Dónde escucha este nodo y dónde está el Directorio Central. Se lee de un archivo .config
 * (ver {@link #leer(String)}); el nodo no sabe nada más de la red: a los demás (BROKER, PARTIDA,
 * jugadores) los encuentra por nombre a través del Directorio.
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

    /**
     * Nombre del buzón del NodoBroker. Los nodos lo conocen por NOMBRE (escrito aquí); su IP y
     * puerto los obtiene Mensajería del Directorio Central, no del .config.
     */
    public static final String BUZON_BROKER = "BROKER";

    ConfiguracionMensajeria paraMensajeria(String nombreBuzon) {
        return new ConfiguracionMensajeria(nombreBuzon,
                new DireccionFisica(ipLocal, puertoLocal),
                new DireccionFisica(ipDirectorio, puertoDirectorio),
                INTERVALO_ALIVE_SEGUNDOS);
    }

    /**
     * Lee la configuración de un archivo .config (formato properties):
     * <pre>
     * # IP y puerto con los que este nodo se registra en el Directorio (puerto 0 = uno libre)
     * nodo.ip           = 192.168.1.20
     * nodo.puerto       = 6000
     * directorio.ip     = 192.168.1.10
     * directorio.puerto = 5000
     * </pre>
     * Los comentarios van en su propia línea (en formato properties, un "#" al final de un valor
     * forma parte del valor).
     */
    public static ConfiguracionRed leer(String ruta) {
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(Path.of(ruta), StandardCharsets.UTF_8)) {
            p.load(r);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer el archivo de configuración "
                    + Path.of(ruta).toAbsolutePath(), e);
        }
        int puerto = entero(p, ruta, "nodo.puerto");
        return new ConfiguracionRed(
                texto(p, ruta, "nodo.ip"),
                puerto == 0 ? puertoLibre() : puerto,
                texto(p, ruta, "directorio.ip"),
                entero(p, ruta, "directorio.puerto"));
    }

    private static String texto(Properties p, String ruta, String clave) {
        String valor = p.getProperty(clave);
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("Falta '" + clave + "' en " + ruta);
        }
        return valor.strip();
    }

    private static int entero(Properties p, String ruta, String clave) {
        String valor = texto(p, ruta, clave);
        try {
            return Integer.parseInt(valor);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("'" + clave + "' debe ser un número en " + ruta + ": " + valor, e);
        }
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
