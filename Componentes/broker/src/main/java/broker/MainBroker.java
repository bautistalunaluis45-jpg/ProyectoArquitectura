package broker;

/**
 * Inicia el nodo del Broker. Antes hay que iniciar el Directorio Central.
 *
 * Uso: MainBroker [archivo.config]
 * Si no se indica, se usa config/broker.config.
 */
public class MainBroker {

    public static void main(String[] args) throws InterruptedException {
        ConfiguracionBroker configuracion = ConfiguracionBroker.leer(args.length > 0 ? args[0] : "config/broker.config");
        new EnsambladorBroker(configuracion).ensamblar();
        System.out.println("Broker '" + EnsambladorBroker.BUZON_BROKER + "' escuchando en "
                + configuracion.ipLocal() + ":" + configuracion.puertoLocal() + " (Ctrl+C para detener)");
        Thread.currentThread().join();
    }
}
