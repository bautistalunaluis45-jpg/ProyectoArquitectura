package mensajeria.salida;

import java.util.logging.Level;
import java.util.logging.Logger;
import mensajeria.comunes.ColaMensajes;
import mensajeria.interno.IMensajeriaInterna;
import mensajeria.modelo.AccionAdministrativa;
import mensajeria.modelo.Mensaje;
import mensajeria.modelo.TipoMensaje;

/** Hilo en background: cada N segundos genera un mensaje ALIVE hacia el Directorio Central. */
public class PingAlive implements Runnable {
    private static final Logger LOG = Logger.getLogger(PingAlive.class.getName());
    static final String DESTINATARIO_DIRECTORIO = "DirectorioCentral";

    private final ColaMensajes colaSalida;
    private final IMensajeriaInterna mensajeria;
    private final int intervaloSegundos;
    private volatile boolean activo;
    private Thread hilo;

    public PingAlive(ColaMensajes colaSalida, IMensajeriaInterna mensajeria) {
        this.colaSalida = colaSalida;
        this.mensajeria = mensajeria;
        this.intervaloSegundos = mensajeria.getIntervaloAlive();
    }

    public synchronized void iniciar() {
        if (activo) return;
        activo = true;
        hilo = new Thread(this, "PingAlive");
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
                Thread.sleep(intervaloSegundos * 1000L);
                if (!activo) break;
                colaSalida.encolar(crearMensajeAlive());
            } catch (InterruptedException e) {
                break;
            } catch (Exception e) {
                LOG.log(Level.WARNING, "PingAlive: error generando ALIVE", e);
            }
        }
    }

    private Mensaje crearMensajeAlive() {
        Mensaje m = new Mensaje(TipoMensaje.ADMINISTRACION, AccionAdministrativa.ALIVE,
                mensajeria.getNombreLocal(), DESTINATARIO_DIRECTORIO, null);
        m.setDireccionOrigen(mensajeria.getDireccionLocal());
        m.setDireccionDestino(mensajeria.getDireccionDirectorio());
        return m;
    }
}
