package mensajeria.servicio;

import mensajeria.comunes.ColaMensajes;
import mensajeria.contratos.IMensajeria;
import mensajeria.directorio.DirectorioLocal;
import mensajeria.entrada.Administrador;
import mensajeria.entrada.BuzonCliente;
import mensajeria.entrada.Handler;
import mensajeria.entrada.ReceptorMensajes;
import org.timbiriche.ensamblador.ComponentesEnsamblados;
import org.timbiriche.ensamblador.EnsambladorGlobal;
import mensajeria.salida.Buzon;
import mensajeria.salida.Dispatcher;
import mensajeria.salida.DispatcherConTimeout;
import mensajeria.salida.PingAlive;
import mensajeria.salida.Sender;

/** Crea y conecta TODOS los componentes internos y devuelve sólo IMensajeria. */
public final class MensajeriaFactory {
    private MensajeriaFactory() { }

    public static IMensajeria crearMensajeria(ConfiguracionMensajeria config) {
        // (1) colas, directorio y componentes que no dependen de la red
        ColaMensajes colaSalida = new ColaMensajes();
        ColaMensajes colaEntrada = new ColaMensajes();
        DirectorioLocal directorio = new DirectorioLocal();
        Mensajeria mensajeria = new Mensajeria(config);

        PingAlive pingAlive = new PingAlive(colaSalida, mensajeria);
        Buzon buzon = new Buzon(colaSalida, pingAlive, mensajeria);
        Dispatcher dispatcher = new Dispatcher(directorio, colaSalida, mensajeria);
        Administrador administrador = new Administrador(directorio, pingAlive, mensajeria);
        BuzonCliente buzonCliente = new BuzonCliente();
        Handler handler = new Handler(colaEntrada, administrador, buzonCliente);
        ReceptorMensajes receptor = new ReceptorMensajes(colaEntrada);

        // (2) red del equipo de red (no inicia el servidor)
        ComponentesEnsamblados<String> red = EnsambladorGlobal.ensamblar(
                config.getDireccionLocal().getPuerto(), String.class, receptor::recibir);

        // (3) Sender con serializador y dispatcher de red (decorado con timeout de envío)
        Sender sender = new Sender(colaSalida, red.serializador(),
                new DispatcherConTimeout(red.dispatcher(), config.getTimeoutEnvioMs()));

        // (4) fachada
        mensajeria.conectar(dispatcher, buzon, buzonCliente, sender, handler, red.servidor(), directorio);
        return mensajeria;
    }
}
