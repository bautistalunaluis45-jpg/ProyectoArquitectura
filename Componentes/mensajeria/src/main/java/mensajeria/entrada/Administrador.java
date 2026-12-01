package mensajeria.entrada;

import java.util.logging.Logger;
import mensajeria.interno.IActualizacionDirectorio;
import mensajeria.interno.IMensajeriaInterna;
import mensajeria.modelo.EntradaDirectorio;
import mensajeria.modelo.Mensaje;
import mensajeria.modelo.MensajeJson;
import mensajeria.modelo.TipoMensaje;
import mensajeria.salida.PingAlive;

/** 'Admon': actualiza el directorio local según los mensajes de ADMINISTRACION recibidos. */
public class Administrador {
    private static final Logger LOG = Logger.getLogger(Administrador.class.getName());

    private final IActualizacionDirectorio directorio;
    private final PingAlive pingAlive;
    private final IMensajeriaInterna mensajeria;

    public Administrador(IActualizacionDirectorio directorio, PingAlive pingAlive, IMensajeriaInterna mensajeria) {
        this.directorio = directorio;
        this.pingAlive = pingAlive;
        this.mensajeria = mensajeria;
    }

    public void procesar(Mensaje mensaje) {
        if (mensaje.getTipo() != TipoMensaje.ADMINISTRACION || mensaje.getAccion() == null) return;
        switch (mensaje.getAccion()) {
            case REGISTRAR_BUZON -> registrarBuzon(MensajeJson.entradaDesdeJson(mensaje.getContenido()));
            case DESACTIVAR_BUZON -> desactivarBuzon(MensajeJson.entradaDesdeJson(mensaje.getContenido()));
            default -> LOG.fine("Acción administrativa ignorada en el nodo: " + mensaje.getAccion());
        }
    }

    private void registrarBuzon(EntradaDirectorio entrada) {
        directorio.agregar(entrada);
        if (esBuzonLocal(entrada)) pingAlive.iniciar(); // confirmación de registro
    }

    private void desactivarBuzon(EntradaDirectorio entrada) {
        directorio.eliminar(entrada.getNombreJugador());
        if (esBuzonLocal(entrada)) pingAlive.detener();
    }

    private boolean esBuzonLocal(EntradaDirectorio entrada) {
        return entrada.getNombreJugador().equals(mensajeria.getNombreLocal());
    }
}
