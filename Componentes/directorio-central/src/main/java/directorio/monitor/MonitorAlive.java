package directorio.monitor;

import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import directorio.administracion.NotificadorMensajeria;
import directorio.contratos.IRegistroBuzones;
import directorio.modelo.EntradaDirectorio;

/** Hilo en background: da de baja los buzones sin ALIVE reciente y difunde la baja. */
public class MonitorAlive implements Runnable {
    private static final Logger LOG = Logger.getLogger(MonitorAlive.class.getName());

    private final IRegistroBuzones registro;
    private final NotificadorMensajeria notificador;
    private final int timeoutAliveSegundos;
    private final int intervaloRevisionSegundos;
    private volatile boolean activo;
    private Thread hilo;

    public MonitorAlive(IRegistroBuzones registro, NotificadorMensajeria notificador,
                        int timeoutAliveSegundos, int intervaloRevisionSegundos) {
        this.registro = registro;
        this.notificador = notificador;
        this.timeoutAliveSegundos = timeoutAliveSegundos;
        this.intervaloRevisionSegundos = intervaloRevisionSegundos;
    }

    public synchronized void iniciar() {
        if (activo) return;
        activo = true;
        hilo = new Thread(this, "MonitorAlive");
        hilo.setDaemon(true);
        hilo.start();
    }

    public synchronized void detener() {
        activo = false;
        if (hilo != null) { hilo.interrupt(); hilo = null; }
    }

    @Override public void run() {
        while (activo) {
            try {
                Thread.sleep(intervaloRevisionSegundos * 1000L);
                if (activo) revisarExpirados();
            } catch (InterruptedException e) {
                break;
            } catch (Exception e) {
                LOG.log(Level.WARNING, "MonitorAlive: error en la revisión", e);
            }
        }
    }

    private void revisarExpirados() {
        List<EntradaDirectorio> expirados = registro.removerExpirados(timeoutAliveSegundos);
        for (EntradaDirectorio e : expirados) {
            LOG.log(Level.INFO, "Buzón expirado por falta de ALIVE: {0}", e);
            notificador.notificarBaja(e);
        }
    }
}
