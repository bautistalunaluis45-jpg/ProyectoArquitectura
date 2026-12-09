package broker;

/**
 * Inicia el nodo del Broker. Antes hay que iniciar el Directorio Central.
 */
public class MainBroker {

    public static void main(String[] args) throws Exception {
        ConfiguracionBroker configuracion = new ConfiguracionBroker(args.length > 0 ? args[0] : "config/broker.config");
        new EnsambladorBroker(configuracion).ensamblar();
        System.out.println("Broker '" + EnsambladorBroker.BUZON_BROKER + "' escuchando en "
                + configuracion.getIpLocal() + ":" + configuracion.getPuertoLocal() + " (Ctrl+C para detener)");
        Thread.currentThread().join();
    }
}
