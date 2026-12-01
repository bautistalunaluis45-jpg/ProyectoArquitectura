package directorio.servicio;

import java.util.Objects;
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

    public String getNombre() { return nombre; }
    public DireccionFisica getDireccionLocal() { return direccionLocal; }
    public int getTimeoutAliveSegundos() { return timeoutAliveSegundos; }
    public int getIntervaloRevisionSegundos() { return intervaloRevisionSegundos; }
    public int getTimeoutEnvioMs() { return timeoutEnvioMs; }
}
