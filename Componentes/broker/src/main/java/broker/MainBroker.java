package broker;

/**
 * Arranca el NODO BROKER. Antes debe estar corriendo el Directorio Central.
 *
 * Uso: MainBroker [archivo.config]
 * Por omisión: config/broker.config (IP y puerto propios + IP y puerto del Directorio).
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
