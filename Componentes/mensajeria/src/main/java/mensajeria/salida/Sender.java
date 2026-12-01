package mensajeria.salida;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.codedesc.contratos.ISerializador;
import mensajeria.comunes.ColaMensajes;
import contratos.IDispatcher;
import mensajeria.interno.IObservadorCola;
import mensajeria.modelo.DireccionFisica;
import mensajeria.modelo.Mensaje;
import mensajeria.modelo.MensajeJson;

/** Observer de la cola de salida: en su propio hilo desencola, serializa y envía por red. */
public class Sender implements IObservadorCola {
    private static final Logger LOG = Logger.getLogger(Sender.class.getName());

    private final ColaMensajes colaSalida;
    private final ISerializador<String> serializador;
    private final IDispatcher dispatcherRed;
    private final ExecutorService ejecutor;

    public Sender(ColaMensajes colaSalida, ISerializador<String> serializador, IDispatcher dispatcherRed) {
        this.colaSalida = colaSalida;
        this.serializador = serializador;
        this.dispatcherRed = dispatcherRed;
        this.ejecutor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "Sender");
            t.setDaemon(true);
            return t;
        });
        colaSalida.agregarObservador(this);
    }

    @Override public void alEncolarMensaje() {
        try { ejecutor.execute(this::procesarSiguiente); }
        catch (java.util.concurrent.RejectedExecutionException e) { LOG.fine("Sender detenido; notificación ignorada"); }
    }

    private void procesarSiguiente() {
        try {
            Mensaje m = colaSalida.desencolar();
            if (m != null) enviar(m);
        } catch (IllegalStateException e) {
            LOG.log(Level.WARNING, "Sender: {0}", e.getMessage()); // fallo de red: el destino no responde
        } catch (Exception e) {
            LOG.log(Level.WARNING, "Sender: error procesando mensaje", e);
        }
    }

    private void enviar(Mensaje mensaje) {
        DireccionFisica d = mensaje.getDireccionDestino();
        if (d == null) { LOG.warning("Mensaje sin dirección de destino descartado: " + mensaje); return; }
        byte[] bytes = serializador.objetoABytes(MensajeJson.aJson(mensaje));
        dispatcherRed.dispatch(d.getIp(), d.getPuerto(), bytes);
    }

    /** Termina los envíos ya encolados y detiene el hilo. */
    public void detener() {
        colaSalida.removerObservador(this);
        ejecutor.shutdown();
        try {
            if (!ejecutor.awaitTermination(3, TimeUnit.SECONDS)) ejecutor.shutdownNow();
        } catch (InterruptedException e) {
            ejecutor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
