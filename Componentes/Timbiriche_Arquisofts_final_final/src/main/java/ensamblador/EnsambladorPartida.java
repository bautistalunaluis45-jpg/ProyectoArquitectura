package ensamblador;

import ModeloJuego.Partida;
import eda.central.ConectorPartida;
import eda.central.Ejecutor;
import java.util.Objects;
import mensajeria.contratos.IMensajeria;
import mensajeria.servicio.MensajeriaFactory;

/**
 * Raíz de composición del NODO PARTIDA. No tiene MVC: solo la Partida real, el Ejecutor y su
 * conexión fija con el NodoBroker.
 *
 *   NodoBroker ─COMANDOS─▶ ConectorPartida ─▶ Ejecutor ─▶ Partida real
 *                                                │
 *   NodoBroker ◀─EVENTOS / ERRORES─ ConectorPartida ◀┘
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
        // Dominio: la Partida REAL. Su semilla (al azar) viaja a las réplicas en el evento 1.
        Partida partida = new Partida();

        // Mensajería y conexión fija con el NodoBroker (recibe COMANDOS; publica EVENTOS y ERRORES)
        mensajeria = MensajeriaFactory.crearMensajeria(red.paraMensajeria(BUZON_PARTIDA));
        ConectorPartida conector = new ConectorPartida(mensajeria, ConfiguracionRed.BUZON_BROKER);

        // EDA
        Ejecutor ejecutor = new Ejecutor(partida, conector);
        conector.conectar(ejecutor);

        // Red -> Conector (mensajes del Broker y altas/bajas de buzones del Directorio)
        mensajeria.agregarReceptor(conector);
        mensajeria.agregarObservadorBuzones(conector);

        // Arranque: se registra en el Directorio y se suscribe a COMANDOS en el Broker
        // (y otra vez cuando el Directorio anuncie al BROKER)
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
