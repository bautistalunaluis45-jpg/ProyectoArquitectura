package directorio.servicio;

import java.util.concurrent.TimeUnit;
import directorio.administracion.ManejadorAdministracion;
import directorio.administracion.ReceptorDirectorio;
import entrada.ServidorTCP;
import directorio.contratos.IDirectorioCentral;
import directorio.monitor.MonitorAlive;

/** Fachada del Directorio Central. Hacia afuera sólo se entrega como IDirectorioCentral. */
public class DirectorioCentral implements IDirectorioCentral {
    private final ConfiguracionDirectorioCentral config;
    private final ReceptorDirectorio receptor;
    private final ManejadorAdministracion manejador;
    private final MonitorAlive monitor;
    private final ServidorTCP servidor;
    private volatile boolean iniciado;

    DirectorioCentral(ConfiguracionDirectorioCentral config, ReceptorDirectorio receptor,
                      ManejadorAdministracion manejador, MonitorAlive monitor, ServidorTCP servidor) {
        this.config = config;
        this.receptor = receptor;
        this.manejador = manejador;
        this.monitor = monitor;
        this.servidor = servidor;
    }

    @Override public synchronized void iniciar() {
        if (iniciado) return;
        servidor.iniciar();
        try {
            if (!servidor.esperarInicio(5, TimeUnit.SECONDS))
                throw new IllegalStateException("ServidorTCP no arrancó en el puerto " + config.getDireccionLocal().getPuerto());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrumpido al iniciar", e);
        }
        monitor.iniciar();
        iniciado = true;
    }

    /** Detiene MonitorAlive, ManejadorAdministracion y ServidorTCP. No es reiniciable. */
    @Override public synchronized void detener() {
        if (!iniciado) return;
        monitor.detener();
        manejador.detener();
        servidor.detener();
        iniciado = false;
    }
}
