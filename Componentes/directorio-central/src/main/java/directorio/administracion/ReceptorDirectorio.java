package directorio.administracion;

import java.util.logging.Level;
import java.util.logging.Logger;
import directorio.modelo.Mensaje;
import directorio.modelo.MensajeJson;

/**
 * Consumidor del String JSON que entrega la red. IMPORTANTE: recibir() captura TODA excepción;
 * si el consumidor lanza, muere el hilo de ServidorTCP y el Directorio deja de recibir.
 */
public class ReceptorDirectorio {
    private static final Logger LOG = Logger.getLogger(ReceptorDirectorio.class.getName());
    private final ManejadorAdministracion manejador;

    public ReceptorDirectorio(ManejadorAdministracion manejador) { this.manejador = manejador; }

    public void recibir(String json) {
        try {
            Mensaje m = MensajeJson.desdeJson(json);
            manejador.manejar(m);
        } catch (Exception e) {
            LOG.log(Level.WARNING, "Mensaje entrante descartado: {0}", e.getMessage());
        }
    }
}
