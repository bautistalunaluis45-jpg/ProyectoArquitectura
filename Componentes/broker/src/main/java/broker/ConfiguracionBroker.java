package broker;

import java.io.FileReader;
import java.io.IOException;
import java.util.Properties;
import mensajeria.modelo.DireccionFisica;
import mensajeria.servicio.ConfiguracionMensajeria;

/**
 * Lee broker.config: dónde escucha el Broker y dónde está el Directorio Central.
 */
public class ConfiguracionBroker {

    /** Cada cuántos segundos el Broker le avisa al Directorio que sigue vivo. */
    public static final int INTERVALO_ALIVE_SEGUNDOS = 5;

    private final String ipLocal;
    private final int puertoLocal;
    private final String ipDirectorio;
    private final int puertoDirectorio;

    public ConfiguracionBroker(String ruta) throws IOException {
        Properties p = new Properties();
        try (FileReader lector = new FileReader(ruta)) {
            p.load(lector);
        }
        ipLocal = p.getProperty("nodo.ip").trim();
        puertoLocal = Integer.parseInt(p.getProperty("nodo.puerto").trim());
        ipDirectorio = p.getProperty("directorio.ip").trim();
        puertoDirectorio = Integer.parseInt(p.getProperty("directorio.puerto").trim());
    }

    public ConfiguracionMensajeria paraMensajeria(String nombreBuzon) {
        return new ConfiguracionMensajeria(nombreBuzon,
                new DireccionFisica(ipLocal, puertoLocal),
                new DireccionFisica(ipDirectorio, puertoDirectorio),
                INTERVALO_ALIVE_SEGUNDOS);
    }

    public String getIpLocal() {
        return ipLocal;
    }

    public int getPuertoLocal() {
        return puertoLocal;
    }
}
