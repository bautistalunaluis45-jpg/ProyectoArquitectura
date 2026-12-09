package ensamblador;

import Control.ControlEjercerTurno;
import Control.ControlFinal;
import Control.ControlLobby;
import Control.ControlRegistro;
import ModeloJuego.FachadaPartida;
import ModeloJuego.Partida;
import ModeloPresentacion.ModeloFinal;
import ModeloPresentacion.ModeloPresentacionJuego;
import ModeloPresentacion.ModeloLobby;
import ModeloPresentacion.ModeloRegistro;
import ModeloJuego.ObserverJuego;
import ModeloPresentacion.Session;
import View.VistaFinal;
import View.VistaJuego;
import View.VistaLobby;
import View.VistaRegistro;
import ModeloJuego.eda.jugador.Aplicador;
import ModeloJuego.eda.jugador.ConectorJugador;
import ModeloJuego.eda.jugador.Emisor;
import ModeloJuego.eda.jugador.ReceptorRechazos;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import javax.swing.SwingUtilities;
import mensajeria.contratos.IMensajeria;
import mensajeria.servicio.MensajeriaFactory;

/**
 * Arma el nodo de un jugador: un MVC completo que trabaja sobre una réplica de la Partida.
 *
 * Los modelos consultan la réplica a través de FachadaPartida y mandan sus acciones al Emisor,
 * que las publica como comandos en el Broker. La réplica solo cambia cuando el Aplicador recibe
 * un evento que la Partida central ya aceptó. Los rechazos llegan por ReceptorRechazos.
 *
 * @author luisb
 */
public class EnsambladorJugador {

    /** Cada cuánto el Aplicador pide el historial para recuperar eventos perdidos. */
    public static final long SINCRONIZACION_MS = 1000;

    private final ConfiguracionRed red;
    private IMensajeria mensajeria;
    private Aplicador aplicador;

    public EnsambladorJugador(ConfiguracionRed red) {
        this.red = Objects.requireNonNull(red);
    }

    /**
     * Arma el nodo, lo conecta a la red y muestra la pantalla de registro. Se llama desde el hilo de Swing.
     */
    public VistaRegistro ensamblar() {
        String buzon = "jugador-" + UUID.randomUUID();

        // Réplica de la Partida. Su semilla se cambia por la del servidor, que llega en el primer evento.
        Partida replica = new Partida();
        FachadaPartida dominio = new FachadaPartida(replica);

        // Mensajería y conexión con el Broker
        mensajeria = MensajeriaFactory.crearMensajeria(red.paraMensajeria(buzon));
        ConectorJugador conector = new ConectorJugador(mensajeria, ConfiguracionRed.BUZON_BROKER);

        // EDA
        Emisor emisor = new Emisor(conector);
        aplicador = new Aplicador(replica, conector, SwingUtilities::invokeLater, SINCRONIZACION_MS);
        ReceptorRechazos rechazos = new ReceptorRechazos(SwingUtilities::invokeLater);   // el mismo hiloUI que el Aplicador
        conector.conectar(aplicador, rechazos);

        // Los modelos consultan la réplica por la fachada y mandan sus acciones al Emisor
        Session session = new Session(null, null);
        ModeloRegistro modeloRegistro = new ModeloRegistro(dominio, emisor, session);
        ModeloLobby modeloLobby = new ModeloLobby(dominio, emisor, session);
        ModeloPresentacionJuego modeloJuego = new ModeloPresentacionJuego(dominio, emisor, session);
        ModeloFinal modeloFinal = new ModeloFinal(dominio, session);

        // Controles
        ControlRegistro controlRegistro = new ControlRegistro(modeloRegistro);
        ControlLobby controlLobby = new ControlLobby(modeloLobby);
        ControlEjercerTurno controlJuego = new ControlEjercerTurno(modeloJuego);
        ControlFinal controlFinal = new ControlFinal(modeloFinal);

        // Vistas
        VistaRegistro vistaRegistro = new VistaRegistro(controlRegistro, modeloRegistro);
        VistaLobby vistaLobby = new VistaLobby(controlLobby, modeloLobby);
        VistaJuego vistaJuego = new VistaJuego(modeloJuego, controlJuego);
        VistaFinal vistaFinal = new VistaFinal(controlFinal, modeloFinal);

        // Los modelos se suscriben a la réplica. ModeloRegistro va primero porque confirma o limpia
        // la Session antes de que el lobby y el juego procesen el mismo evento. Los rechazos llegan
        // a los mismos modelos y en el mismo orden.
        for (ObserverJuego modelo : List.<ObserverJuego>of(modeloRegistro, modeloLobby, modeloJuego)) {
            replica.suscribir(modelo);
            rechazos.suscribir(modelo);
        }

        // Las vistas se suscriben a sus modelos, y ModeloFinal a ModeloPresentacionJuego
        modeloRegistro.suscribir(vistaRegistro);
        modeloLobby.suscribir(vistaLobby);
        modeloJuego.suscribir(vistaJuego);
        modeloJuego.suscribir(modeloFinal);
        modeloFinal.suscribir(vistaFinal);

        // La red le pasa al conector los mensajes del Broker y los avisos de altas y bajas del Directorio
        mensajeria.agregarReceptor(conector);
        mensajeria.agregarObservadorBuzones(conector);

        // Al arrancar se registra en el Directorio, se suscribe en el Broker y pide el historial.
        // Si el Broker se reinicia se vuelve a suscribir, y el historial se pide cada SINCRONIZACION_MS.
        mensajeria.iniciar();
        mensajeria.activarBuzon();
        conector.iniciar();
        aplicador.iniciar();
        Runtime.getRuntime().addShutdownHook(new Thread(this::detener, "detener-jugador"));

        vistaRegistro.setVisible(true);
        return vistaRegistro;
    }

    /** Deja de sincronizar, da de baja el buzón en el Directorio y apaga Mensajería. */
    public void detener() {
        if (aplicador != null) {
            aplicador.detener();
        }
        if (mensajeria != null) {
            mensajeria.detener();
            mensajeria = null;
        }
    }
}
