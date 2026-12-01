package mensajeria.entrada;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Level;
import java.util.logging.Logger;
import mensajeria.contratos.IReceptorMensajes;
import mensajeria.modelo.Mensaje;

/** Entrega al cliente los mensajes NORMAL notificando a los IReceptorMensajes registrados. */
public class BuzonCliente {
    private static final Logger LOG = Logger.getLogger(BuzonCliente.class.getName());
    private final List<IReceptorMensajes> receptores = new CopyOnWriteArrayList<>();

    public void agregarReceptor(IReceptorMensajes r) { if (r != null) receptores.add(r); }
    public void removerReceptor(IReceptorMensajes r) { receptores.remove(r); }

    public void entregar(Mensaje mensaje) {
        for (IReceptorMensajes r : receptores) {
            try { r.recibirMensaje(mensaje); }
            catch (Exception e) { LOG.log(Level.WARNING, "Receptor del cliente lanzó excepción", e); }
        }
    }
}
