package ensamblador;

import Dominio.Partida;
import eda.Broker;
import eda.PuenteMensajeria;
import eda.Topicos;
import eda.central.Ejecutor;
import java.util.Objects;
import mensajeria.contratos.IMensajeria;
import mensajeria.servicio.MensajeriaFactory;

/**
 * Raíz de composición del NODO CENTRAL (servidor). No tiene MVC: solo la Partida real y el EDA.
 *
 *   red ─▶ Puente ─COMANDOS─▶ Ejecutor ─▶ Partida real
 *                                │
 *   red ◀─ Puente ◀─EVENTOS / ERRORES─┘
 *
 * @author luisb
 */
public class EnsambladorServidor {

    /** Nombre del buzón del servidor en Mensajería. Los jugadores le mandan sus comandos aquí. */
    public static final String BUZON_SERVIDOR = "SERVIDOR";

    private final ConfiguracionRed red;
    private IMensajeria mensajeria;
    private Ejecutor ejecutor;

    public EnsambladorServidor(ConfiguracionRed red) {
        this.red = Objects.requireNonNull(red);
    }

    /** Arma el nodo y lo conecta a la red. */
    public Ejecutor ensamblar() {
        // Dominio: la Partida REAL. Su semilla (al azar) viaja a las réplicas en el evento 1.
        Partida partida = new Partida();

        // EDA
        Broker broker = new Broker();
        ejecutor = new Ejecutor(partida, broker);

        // Mensajería y Puente
        mensajeria = MensajeriaFactory.crearMensajeria(red.paraMensajeria(BUZON_SERVIDOR));
        PuenteMensajeria puente = new PuenteMensajeria(mensajeria, broker);

        // Suscripciones: lo que entra va al Ejecutor; lo que él publica sale por el Puente
        broker.suscribir(Topicos.COMANDOS, ejecutor);
        broker.suscribir(Topicos.EVENTOS, puente);
        broker.suscribir(Topicos.ERRORES, puente);
        mensajeria.agregarReceptor(puente);

        // Arranque
        mensajeria.iniciar();
        mensajeria.activarBuzon();
        Runtime.getRuntime().addShutdownHook(new Thread(this::detener, "detener-servidor"));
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
