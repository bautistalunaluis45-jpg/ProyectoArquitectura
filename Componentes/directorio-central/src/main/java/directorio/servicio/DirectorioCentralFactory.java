package directorio.servicio;

import directorio.administracion.DispatcherConTimeout;
import directorio.administracion.ManejadorAdministracion;
import directorio.administracion.NotificadorMensajeria;
import directorio.administracion.ReceptorDirectorio;
import directorio.contratos.IDirectorioCentral;
import org.timbiriche.ensamblador.ComponentesEnsamblados;
import org.timbiriche.ensamblador.EnsambladorGlobal;
import directorio.monitor.MonitorAlive;
import directorio.registro.RegistroBuzones;

/** Crea y conecta TODOS los componentes del Directorio Central y devuelve sólo IDirectorioCentral. */
public final class DirectorioCentralFactory {
    private DirectorioCentralFactory() { }

    public static IDirectorioCentral crearDirectorioCentral(ConfiguracionDirectorioCentral config) {
        // (1) registro y notificador (todavía sin red)
        RegistroBuzones registro = new RegistroBuzones();
        NotificadorMensajeria notificador = new NotificadorMensajeria(config, registro);

        // (2) manejador y receptor
        ManejadorAdministracion manejador = new ManejadorAdministracion(registro, notificador);
        ReceptorDirectorio receptor = new ReceptorDirectorio(manejador);

        // (3) red del equipo de red (no inicia el servidor)
        ComponentesEnsamblados<String> red = EnsambladorGlobal.ensamblar(
                config.getDireccionLocal().getPuerto(), String.class, receptor::recibir);

        // (4) cierra la dependencia circular receptor -> manejador -> notificador -> red -> receptor
        notificador.conectarRed(red.serializador(),
                new DispatcherConTimeout(red.dispatcher(), config.getTimeoutEnvioMs()));

        // (5) monitor y (6) fachada
        MonitorAlive monitor = new MonitorAlive(registro, notificador,
                config.getTimeoutAliveSegundos(), config.getIntervaloRevisionSegundos());
        return new DirectorioCentral(config, receptor, manejador, monitor, red.servidor());
    }
}
