package mensajeria.entrada;

import java.util.logging.Level;
import java.util.logging.Logger;
import mensajeria.comunes.ColaMensajes;
import mensajeria.modelo.Mensaje;
import mensajeria.modelo.MensajeJson;

/**
 * Consumidor del String JSON que entrega la red. IMPORTANTE: recibir() captura TODA excepción;
 * si el consumidor lanza, muere el hilo de ServidorTCP y el nodo deja de recibir.
 */
public class ReceptorMensajes {
    private static final Logger LOG = Logger.getLogger(ReceptorMensajes.class.getName());
    private final ColaMensajes colaEntrada;

    public ReceptorMensajes(ColaMensajes colaEntrada) { this.colaEntrada = colaEntrada; }

    public void recibir(String json) {
        try {
            Mensaje m = MensajeJson.desdeJson(json);
            colaEntrada.encolar(m);
        } catch (Exception e) {
            LOG.log(Level.WARNING, "Mensaje entrante descartado: {0}", e.getMessage());
        }
    }
}
