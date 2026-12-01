package directorio.administracion;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import directorio.contratos.IRegistroBuzones;
import directorio.modelo.EntradaDirectorio;
import directorio.modelo.Mensaje;
import directorio.modelo.MensajeJson;
import directorio.modelo.TipoMensaje;

/** Procesa los mensajes de ADMINISTRACION en un hilo propio (serializa el procesamiento). */
public class ManejadorAdministracion {
    private static final Logger LOG = Logger.getLogger(ManejadorAdministracion.class.getName());

    private final IRegistroBuzones registro;
    private final NotificadorMensajeria notificador;
    private final ExecutorService ejecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "ManejadorAdministracion");
        t.setDaemon(true);
        return t;
    });

    public ManejadorAdministracion(IRegistroBuzones registro, NotificadorMensajeria notificador) {
        this.registro = registro;
        this.notificador = notificador;
    }

    public void manejar(Mensaje mensaje) {
        try { ejecutor.execute(() -> procesar(mensaje)); }
        catch (RejectedExecutionException e) { LOG.fine("Manejador detenido; mensaje ignorado"); }
    }

    /** Nunca lanza: NORMAL, acción desconocida o contenido inválido se descartan. */
    private void procesar(Mensaje mensaje) {
        try {
            if (mensaje.getTipo() != TipoMensaje.ADMINISTRACION || mensaje.getAccion() == null) {
                LOG.log(Level.FINE, "Mensaje descartado: {0}", mensaje);
                return;
            }
            switch (mensaje.getAccion()) {
                case REGISTRAR_BUZON -> registrarBuzon(MensajeJson.entradaDesdeJson(mensaje.getContenido()));
                case DESACTIVAR_BUZON -> desactivarBuzon(MensajeJson.entradaDesdeJson(mensaje.getContenido()));
                case ALIVE -> registrarAlive(mensaje.getRemitente());
            }
        } catch (Exception e) {
            LOG.log(Level.WARNING, "Mensaje de administración descartado: {0}", e.getMessage());
        }
    }

    void registrarBuzon(EntradaDirectorio entrada) {
        registro.registrar(entrada);
        notificador.sincronizar(entrada);
        notificador.notificarRegistro(entrada);
        LOG.log(Level.INFO, "Buzón registrado: {0}", entrada);
    }

    void desactivarBuzon(EntradaDirectorio entrada) {
        EntradaDirectorio eliminada = registro.desactivar(entrada.getNombreJugador());
        if (eliminada == null) return; // no existía: nada que difundir
        notificador.notificarBaja(eliminada);
        LOG.log(Level.INFO, "Buzón dado de baja: {0}", eliminada);
    }

    void registrarAlive(String remitente) { registro.registrarAlive(remitente); }

    public void detener() {
        ejecutor.shutdown();
        try {
            if (!ejecutor.awaitTermination(2, TimeUnit.SECONDS)) ejecutor.shutdownNow();
        } catch (InterruptedException e) {
            ejecutor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
