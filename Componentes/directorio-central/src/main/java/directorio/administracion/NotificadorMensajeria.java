package directorio.administracion;

import java.util.logging.Level;
import java.util.logging.Logger;
import org.codedesc.contratos.ISerializador;
import contratos.IDispatcher;
import directorio.contratos.IRegistroBuzones;
import directorio.modelo.AccionAdministrativa;
import directorio.modelo.EntradaDirectorio;
import directorio.modelo.Mensaje;
import directorio.modelo.MensajeJson;
import directorio.modelo.TipoMensaje;
import directorio.servicio.ConfiguracionDirectorioCentral;

/** Envía mensajes de ADMINISTRACION desde el Directorio Central hacia los nodos de Mensajería. */
public class NotificadorMensajeria {
    private static final Logger LOG = Logger.getLogger(NotificadorMensajeria.class.getName());

    private final ConfiguracionDirectorioCentral config;
    private final IRegistroBuzones registro;
    private volatile ISerializador<String> serializador;
    private volatile IDispatcher dispatcherRed;

    public NotificadorMensajeria(ConfiguracionDirectorioCentral config, IRegistroBuzones registro) {
        this.config = config;
        this.registro = registro;
    }

    /** Se llama tras EnsambladorGlobal.ensamblar() para romper la dependencia circular. */
    public void conectarRed(ISerializador<String> serializador, IDispatcher dispatcher) {
        this.serializador = serializador;
        this.dispatcherRed = dispatcher;
    }

    /** REGISTRAR_BUZON a todos los buzones registrados (el que coincide con la entrada es la confirmación). */
    public void notificarRegistro(EntradaDirectorio entrada) {
        for (EntradaDirectorio destino : registro.obtenerEntradas())
            enviar(crearMensaje(AccionAdministrativa.REGISTRAR_BUZON, entrada), destino);
    }

    /** Al buzón recién registrado: un REGISTRAR_BUZON por cada entrada ya existente (excepto la suya). */
    public void sincronizar(EntradaDirectorio destino) {
        for (EntradaDirectorio existente : registro.obtenerEntradas()) {
            if (existente.getNombreJugador().equals(destino.getNombreJugador())) continue;
            enviar(crearMensaje(AccionAdministrativa.REGISTRAR_BUZON, existente), destino);
        }
    }

    /** DESACTIVAR_BUZON a todos los buzones restantes y al propio buzón dado de baja. */
    public void notificarBaja(EntradaDirectorio entrada) {
        for (EntradaDirectorio destino : registro.obtenerEntradas())
            enviar(crearMensaje(AccionAdministrativa.DESACTIVAR_BUZON, entrada), destino);
        enviar(crearMensaje(AccionAdministrativa.DESACTIVAR_BUZON, entrada), entrada);
    }

    private Mensaje crearMensaje(AccionAdministrativa accion, EntradaDirectorio entrada) {
        Mensaje m = new Mensaje(TipoMensaje.ADMINISTRACION, accion, config.getNombre(), null,
                MensajeJson.entradaAJson(entrada));
        m.setDireccionOrigen(config.getDireccionLocal());
        return m;
    }

    /** Una falla al enviar a un nodo se registra y NO interrumpe el envío a los demás. */
    private void enviar(Mensaje mensaje, EntradaDirectorio destino) {
        try {
            mensaje.setDestinatario(destino.getNombreJugador());
            mensaje.setDireccionDestino(destino.getDireccion());
            byte[] bytes = serializador.objetoABytes(MensajeJson.aJson(mensaje));
            dispatcherRed.dispatch(destino.getDireccion().getIp(), destino.getDireccion().getPuerto(), bytes);
        } catch (Exception e) {
            LOG.log(Level.WARNING, "No se pudo notificar a {0}: {1}", new Object[]{destino, e.getMessage()});
        }
    }
}
