package broker;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import mensajeria.modelo.DireccionFisica;
import mensajeria.servicio.ConfiguracionMensajeria;

/**
 * Dónde escucha el Broker y dónde está el Directorio Central. Se lee de broker.config, igual que
 * los demás nodos: nodo.ip, nodo.puerto, directorio.ip, directorio.puerto.
 */
public record ConfiguracionBroker(String ipLocal, int puertoLocal, String ipDirectorio, int puertoDirectorio) {

    /** Cada cuántos segundos el Broker le avisa al Directorio que sigue vivo. */
    public static final int INTERVALO_ALIVE_SEGUNDOS = 5;

    public static ConfiguracionBroker leer(String ruta) {
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(Path.of(ruta), StandardCharsets.UTF_8)) {
            p.load(r);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer el archivo de configuración "
                    + Path.of(ruta).toAbsolutePath(), e);
        }
        return new ConfiguracionBroker(texto(p, ruta, "nodo.ip"), entero(p, ruta, "nodo.puerto"),
                texto(p, ruta, "directorio.ip"), entero(p, ruta, "directorio.puerto"));
    }

    public ConfiguracionMensajeria paraMensajeria(String nombreBuzon) {
        return new ConfiguracionMensajeria(nombreBuzon,
                new DireccionFisica(ipLocal, puertoLocal),
                new DireccionFisica(ipDirectorio, puertoDirectorio),
                INTERVALO_ALIVE_SEGUNDOS);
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
}
