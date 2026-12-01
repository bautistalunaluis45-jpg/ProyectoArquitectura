package directorio.administracion;

import contratos.IDispatcher;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Decorador de {@link IDispatcher} (el de ComponenteConexion, que no se modifica): limita cuánto
 * espera quien envía. El dispatcher real no tiene timeout de conexión; si el destino es
 * inalcanzable puede bloquear al llamador hasta ~2 min. Aquí el envío corre en otro hilo y,
 * si no termina en {@code timeoutMs}, se lanza {@link IllegalStateException} (el llamador la registra y sigue).
 * Nota: el hilo bloqueado en el socket no se puede interrumpir; termina solo cuando el SO cierra el intento.
 */
public class DispatcherConTimeout implements IDispatcher {
    private final IDispatcher destino;
    private final long timeoutMs;
    private final ExecutorService ejecutor = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "DispatcherConTimeout");
        t.setDaemon(true);
        return t;
    });

    public DispatcherConTimeout(IDispatcher destino, long timeoutMs) {
        if (destino == null) throw new IllegalArgumentException("destino nulo");
        if (timeoutMs <= 0) throw new IllegalArgumentException("timeoutMs debe ser > 0");
        this.destino = destino;
        this.timeoutMs = timeoutMs;
    }

    @Override public void dispatch(String host, int puerto, byte[] bytes) {
        Future<?> envio = ejecutor.submit(() -> destino.dispatch(host, puerto, bytes));
        try {
            envio.get(timeoutMs, TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            envio.cancel(true);
            throw new IllegalStateException("Timeout (" + timeoutMs + " ms) enviando a " + host + ":" + puerto, e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("Fallo enviando a " + host + ":" + puerto + ": " + e.getCause(), e.getCause());
        } catch (InterruptedException e) {
            envio.cancel(true);
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Envío interrumpido hacia " + host + ":" + puerto, e);
        }
    }
}
