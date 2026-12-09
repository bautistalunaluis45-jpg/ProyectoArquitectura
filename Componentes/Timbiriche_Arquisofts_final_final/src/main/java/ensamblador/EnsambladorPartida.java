package ensamblador;

import ModeloJuego.Partida;
import ModeloJuego.eda.central.ConectorPartida;
import ModeloJuego.eda.central.Ejecutor;
import java.util.Objects;
import mensajeria.contratos.IMensajeria;
import mensajeria.servicio.MensajeriaFactory;

/**
 * Arma el nodo de la Partida. No tiene MVC, solo la Partida real, el Ejecutor y la conexión
 * con el Broker. Los comandos llegan por ConectorPartida y se los pasa al Ejecutor; los eventos
 * y errores salen por el mismo conector.
 *
 * @author luisb
 */
public class EnsambladorPartida {

    /** Nombre del buzón de este nodo en Mensajería (solo lo usan el Directorio y el Broker). */
    public static final String BUZON_PARTIDA = "PARTIDA";

    private final ConfiguracionRed red;
    private IMensajeria mensajeria;

    public EnsambladorPartida(ConfiguracionRed red) {
        this.red = Objects.requireNonNull(red);
    }

    /** Arma el nodo y lo conecta a la red. */
    public Ejecutor ensamblar() {
        // La Partida real. Su semilla es al azar y se manda a las réplicas en el primer evento.
        Partida partida = new Partida();

        // Mensajería y conexión con el Broker
        mensajeria = MensajeriaFactory.crearMensajeria(red.paraMensajeria(BUZON_PARTIDA));
        ConectorPartida conector = new ConectorPartida(mensajeria, ConfiguracionRed.BUZON_BROKER);

        // EDA
        Ejecutor ejecutor = new Ejecutor(partida, conector);
        conector.conectar(ejecutor);

        // La red le pasa al conector los mensajes del Broker y los avisos de altas y bajas del Directorio
        mensajeria.agregarReceptor(conector);
        mensajeria.agregarObservadorBuzones(conector);

        // Al arrancar se registra en el Directorio y se suscribe a COMANDOS en el Broker
        // (otra vez si el Broker se reinicia)
        mensajeria.iniciar();
        mensajeria.activarBuzon();
        conector.iniciar();
        Runtime.getRuntime().addShutdownHook(new Thread(this::detener, "detener-partida"));
        return ejecutor;
    }

    /** Da de baja el buzón en el Directorio y apaga Mensajería. */
    public void detener() {
        if (mensajeria != null) {
            mensajeria.detener();
            mensajeria = null;
        }
    }
}
