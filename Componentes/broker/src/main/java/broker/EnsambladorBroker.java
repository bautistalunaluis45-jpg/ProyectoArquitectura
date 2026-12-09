package broker;

import broker.ruteo.Broker;
import broker.ruteo.TablaSuscripciones;
import mensajeria.contratos.IMensajeria;
import mensajeria.servicio.MensajeriaFactory;

/**
 * Arma el nodo del Broker.
 */
public class EnsambladorBroker {

    /** Nombre del buzón del Broker. Los demás nodos lo conocen por este nombre (no por su IP). */
    public static final String BUZON_BROKER = "BROKER";
    /** Tópicos que existen. Deben coincidir con los que conocen los nodos del juego (enum Topicos). */
    public static final String[] TOPICOS = {"COMANDOS", "EVENTOS", "ERRORES"};

    private final ConfiguracionBroker configuracion;
    private IMensajeria mensajeria;

    public EnsambladorBroker(ConfiguracionBroker configuracion) {
        this.configuracion = configuracion;
    }

    public Broker ensamblar() {
        mensajeria = MensajeriaFactory.crearMensajeria(configuracion.paraMensajeria(BUZON_BROKER));
        Broker broker = new Broker(mensajeria, new TablaSuscripciones());
        for (String topico : TOPICOS) {
            broker.crearTopico(topico);
        }
        mensajeria.agregarReceptor(broker);
        mensajeria.agregarObservadorBuzones(broker);

        mensajeria.iniciar();
        mensajeria.activarBuzon();
        Runtime.getRuntime().addShutdownHook(new Thread(this::detener, "detener-broker"));
        return broker;
    }

    /** Da de baja el buzón en el Directorio y apaga Mensajería. */
    public void detener() {
        if (mensajeria != null) {
            mensajeria.detener();
            mensajeria = null;
        }
    }
}
