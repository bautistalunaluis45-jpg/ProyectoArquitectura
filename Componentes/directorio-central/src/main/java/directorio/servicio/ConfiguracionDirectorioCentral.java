package directorio.servicio;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Properties;
import directorio.modelo.DireccionFisica;

/**
 * Parámetros del Directorio Central. Debe cumplirse timeoutAliveSegundos &gt; intervaloAliveSegundos
 * de los nodos (idealmente 3 veces).
 */
public final class ConfiguracionDirectorioCentral {
    private final String nombre;
    private final DireccionFisica direccionLocal;
    private final int timeoutAliveSegundos;
    private final int intervaloRevisionSegundos;
    private final int timeoutEnvioMs;

    public static final int TIMEOUT_ENVIO_MS_POR_OMISION = 3000;

    public ConfiguracionDirectorioCentral(String nombre, DireccionFisica direccionLocal,
                                          int timeoutAliveSegundos, int intervaloRevisionSegundos) {
        this(nombre, direccionLocal, timeoutAliveSegundos, intervaloRevisionSegundos, TIMEOUT_ENVIO_MS_POR_OMISION);
    }

    public ConfiguracionDirectorioCentral(String nombre, DireccionFisica direccionLocal,
                                          int timeoutAliveSegundos, int intervaloRevisionSegundos, int timeoutEnvioMs) {
        if (nombre == null || nombre.isBlank()) throw new IllegalArgumentException("nombre vacío");
        if (timeoutAliveSegundos <= 0) throw new IllegalArgumentException("timeoutAliveSegundos debe ser > 0");
        if (intervaloRevisionSegundos <= 0) throw new IllegalArgumentException("intervaloRevisionSegundos debe ser > 0");
        if (timeoutEnvioMs <= 0) throw new IllegalArgumentException("timeoutEnvioMs debe ser > 0");
        this.nombre = nombre;
        this.direccionLocal = Objects.requireNonNull(direccionLocal);
        this.timeoutAliveSegundos = timeoutAliveSegundos;
        this.intervaloRevisionSegundos = intervaloRevisionSegundos;
        this.timeoutEnvioMs = timeoutEnvioMs;
    }

    /**
     * Lee la configuración de un archivo .config (formato properties). Obligatorias:
     * <pre>
     * # IP y puerto donde escucha el Directorio (los mismos que ponen los nodos en directorio.ip/puerto)
     * directorio.ip     = 192.168.1.10
     * directorio.puerto = 5000
     * </pre>
     * Opcionales: directorio.nombre (DirectorioCentral), directorio.timeoutAliveSegundos (15),
     * directorio.intervaloRevisionSegundos (5). Los comentarios van en su propia línea.
     */
    public static ConfiguracionDirectorioCentral leer(String ruta) {
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(Path.of(ruta), StandardCharsets.UTF_8)) {
            p.load(r);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer el archivo de configuración "
                    + Path.of(ruta).toAbsolutePath(), e);
        }
        return new ConfiguracionDirectorioCentral(
                texto(p, ruta, "directorio.nombre", "DirectorioCentral"),
                new DireccionFisica(texto(p, ruta, "directorio.ip", null), entero(p, ruta, "directorio.puerto", null)),
                entero(p, ruta, "directorio.timeoutAliveSegundos", 15),
                entero(p, ruta, "directorio.intervaloRevisionSegundos", 5));
    }

    private static String texto(Properties p, String ruta, String clave, String porOmision) {
        String valor = p.getProperty(clave);
        if (valor == null || valor.isBlank()) {
            if (porOmision != null) return porOmision;
            throw new IllegalArgumentException("Falta '" + clave + "' en " + ruta);
        }
        return valor.strip();
    }

    private static int entero(Properties p, String ruta, String clave, Integer porOmision) {
        String valor = texto(p, ruta, clave, porOmision == null ? null : String.valueOf(porOmision));
        try {
            return Integer.parseInt(valor);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("'" + clave + "' debe ser un número en " + ruta + ": " + valor, e);
        }
    }

    public String getNombre() { return nombre; }
    public DireccionFisica getDireccionLocal() { return direccionLocal; }
    public int getTimeoutAliveSegundos() { return timeoutAliveSegundos; }
    public int getIntervaloRevisionSegundos() { return intervaloRevisionSegundos; }
    public int getTimeoutEnvioMs() { return timeoutEnvioMs; }
}
