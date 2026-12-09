package mensajeria.servicio;

import mensajeria.directorio.DirectorioLocal;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import entrada.ServidorTCP;
import mensajeria.contratos.IMensajeCliente;
import mensajeria.contratos.IObservadorBuzones;
import mensajeria.contratos.IReceptorMensajes;
import mensajeria.entrada.BuzonCliente;
import mensajeria.entrada.Handler;
import mensajeria.interno.IMensajeriaInterna;
import mensajeria.modelo.DireccionFisica;
import mensajeria.modelo.Mensaje;
import mensajeria.modelo.MensajeJson;
import mensajeria.modelo.TipoMensaje;
import mensajeria.salida.Buzon;
import mensajeria.salida.Dispatcher;
import mensajeria.salida.Sender;

/** Fachada del componente. Hacia afuera sólo se entrega como IMensajeria. */
public class Mensajeria implements IMensajeriaInterna {
    private static final Logger LOG = Logger.getLogger(Mensajeria.class.getName());

    private final ConfiguracionMensajeria config;
    private Dispatcher dispatcher;
    private Buzon buzon;
    private BuzonCliente buzonCliente;
    private Sender sender;
    private Handler handler;
    private ServidorTCP servidor;
    private DirectorioLocal directorio;
    private volatile boolean iniciado;

    Mensajeria(ConfiguracionMensajeria config) { this.config = config; }

    /** Segunda fase del ensamblado (rompe la dependencia circular componentes <-> fachada). */
    void conectar(Dispatcher dispatcher, Buzon buzon, BuzonCliente buzonCliente,
                  Sender sender, Handler handler, ServidorTCP servidor, DirectorioLocal directorio) {
        this.dispatcher = dispatcher;
        this.buzon = buzon;
        this.buzonCliente = buzonCliente;
        this.sender = sender;
        this.handler = handler;
        this.servidor = servidor;
        this.directorio = directorio;
    }

    @Override public synchronized void iniciar() {
        if (iniciado) return;
        servidor.iniciar();
        try {
            if (!servidor.esperarInicio(5, TimeUnit.SECONDS))
                throw new IllegalStateException("ServidorTCP no arrancó en el puerto " + config.getDireccionLocal().getPuerto());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrumpido al iniciar", e);
        }
        iniciado = true;
    }

    /** Desactiva el buzón (si estaba activo) y detiene Sender, Handler y ServidorTCP. No es reiniciable. */
    @Override public synchronized void detener() {
        if (!iniciado) return;
        try { buzon.desactivar(); } catch (Exception e) { LOG.log(Level.WARNING, "Error al desactivar buzón", e); }
        sender.detener();
        handler.detener();
        servidor.detener();
        iniciado = false;
    }

    @Override public IMensajeCliente crearMensaje(String destinatario, String contenido) {
        if (!MensajeJson.esJsonValido(contenido))
            throw new IllegalArgumentException("El contenido no es JSON válido");
        return new Mensaje(TipoMensaje.NORMAL, null, config.getNombreLocal(), destinatario, contenido);
    }

    @Override public void enviarMensaje(IMensajeCliente mensaje) {
        if (!(mensaje instanceof Mensaje m))
            throw new IllegalArgumentException("El mensaje debe crearse con crearMensaje()");
        dispatcher.despachar(m);
    }

    @Override public void activarBuzon() {
        if (!iniciado) throw new IllegalStateException("Llame a iniciar() antes de activar el buzón");
        buzon.activar();
    }

    @Override public void desactivarBuzon() { buzon.desactivar(); }
    @Override public void agregarReceptor(IReceptorMensajes r) { buzonCliente.agregarReceptor(r); }
    @Override public void removerReceptor(IReceptorMensajes r) { buzonCliente.removerReceptor(r); }
    @Override public void agregarObservadorBuzones(IObservadorBuzones o) { directorio.agregarObservador(o); }
    @Override public void removerObservadorBuzones(IObservadorBuzones o) { directorio.removerObservador(o); }

    @Override public String getNombreLocal() { return config.getNombreLocal(); }
    @Override public DireccionFisica getDireccionLocal() { return config.getDireccionLocal(); }
    @Override public DireccionFisica getDireccionDirectorio() { return config.getDireccionDirectorio(); }
    @Override public int getIntervaloAlive() { return config.getIntervaloAliveSegundos(); }
}
