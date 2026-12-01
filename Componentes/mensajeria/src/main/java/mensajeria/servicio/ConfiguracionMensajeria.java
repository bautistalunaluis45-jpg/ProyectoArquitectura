package mensajeria.servicio;

import java.util.Objects;
import mensajeria.modelo.DireccionFisica;

/** Parámetros del nodo. El puerto de ServidorTCP sale de direccionLocal. */
public final class ConfiguracionMensajeria {
    private final String nombreLocal;
    private final DireccionFisica direccionLocal;
    private final DireccionFisica direccionDirectorio;
    private final int intervaloAliveSegundos;
    private final int timeoutEnvioMs;

    public static final int TIMEOUT_ENVIO_MS_POR_OMISION = 3000;

    public ConfiguracionMensajeria(String nombreLocal, DireccionFisica direccionLocal,
                                   DireccionFisica direccionDirectorio, int intervaloAliveSegundos) {
        this(nombreLocal, direccionLocal, direccionDirectorio, intervaloAliveSegundos, TIMEOUT_ENVIO_MS_POR_OMISION);
    }

    public ConfiguracionMensajeria(String nombreLocal, DireccionFisica direccionLocal,
                                   DireccionFisica direccionDirectorio, int intervaloAliveSegundos, int timeoutEnvioMs) {
        if (nombreLocal == null || nombreLocal.isBlank()) throw new IllegalArgumentException("nombreLocal vacío");
        if (intervaloAliveSegundos <= 0) throw new IllegalArgumentException("intervaloAliveSegundos debe ser > 0");
        if (timeoutEnvioMs <= 0) throw new IllegalArgumentException("timeoutEnvioMs debe ser > 0");
        this.nombreLocal = nombreLocal;
        this.direccionLocal = Objects.requireNonNull(direccionLocal);
        this.direccionDirectorio = Objects.requireNonNull(direccionDirectorio);
        this.intervaloAliveSegundos = intervaloAliveSegundos;
        this.timeoutEnvioMs = timeoutEnvioMs;
    }

    public String getNombreLocal() { return nombreLocal; }
    public DireccionFisica getDireccionLocal() { return direccionLocal; }
    public DireccionFisica getDireccionDirectorio() { return direccionDirectorio; }
    public int getIntervaloAliveSegundos() { return intervaloAliveSegundos; }
    public int getTimeoutEnvioMs() { return timeoutEnvioMs; }
}
