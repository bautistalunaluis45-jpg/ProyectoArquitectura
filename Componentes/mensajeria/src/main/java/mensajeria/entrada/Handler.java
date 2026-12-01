package mensajeria.entrada;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import mensajeria.comunes.ColaMensajes;
import mensajeria.interno.IObservadorCola;
import mensajeria.modelo.Mensaje;

/** Observer de la cola de entrada: NORMAL -> BuzonCliente; ADMINISTRACION -> Administrador. */
public class Handler implements IObservadorCola {
    private static final Logger LOG = Logger.getLogger(Handler.class.getName());

    private final ColaMensajes colaEntrada;
    private final Administrador administrador;
    private final BuzonCliente buzonCliente;
    private final ExecutorService ejecutor;

    public Handler(ColaMensajes colaEntrada, Administrador administrador, BuzonCliente buzonCliente) {
        this.colaEntrada = colaEntrada;
        this.administrador = administrador;
        this.buzonCliente = buzonCliente;
        this.ejecutor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "Handler");
            t.setDaemon(true);
            return t;
        });
        colaEntrada.agregarObservador(this);
    }

    @Override public void alEncolarMensaje() {
        try { ejecutor.execute(this::procesarSiguiente); }
        catch (RejectedExecutionException e) { LOG.fine("Handler detenido; notificación ignorada"); }
    }

    private void procesarSiguiente() {
        try {
            Mensaje m = colaEntrada.desencolar();
            if (m != null) procesar(m);
        } catch (Exception e) {
            LOG.log(Level.WARNING, "Handler: error procesando mensaje", e);
        }
    }

    private void procesar(Mensaje mensaje) {
        switch (mensaje.getTipo()) {
            case NORMAL -> buzonCliente.entregar(mensaje);
            case ADMINISTRACION -> administrador.procesar(mensaje);
        }
    }

    public void detener() {
        colaEntrada.removerObservador(this);
        ejecutor.shutdown();
        try {
            if (!ejecutor.awaitTermination(2, TimeUnit.SECONDS)) ejecutor.shutdownNow();
        } catch (InterruptedException e) {
            ejecutor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
