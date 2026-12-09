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
import ModeloPresentacion.ObserverDominio;
import ModeloPresentacion.Session;
import View.VistaFinal;
import View.VistaJuego;
import View.VistaLobby;
import View.VistaRegistro;
import eda.jugador.Aplicador;
import eda.jugador.ConectorJugador;
import eda.jugador.Emisor;
import eda.jugador.ReceptorRechazos;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import javax.swing.SwingUtilities;
import mensajeria.contratos.IMensajeria;
import mensajeria.servicio.MensajeriaFactory;

/**
 * Raíz de composición del NODO JUGADOR: un MVC completo sobre una réplica de la Partida.
 *
 *   Vista ─▶ Control ─▶ Modelo ─(acciones)─▶ Emisor ─COMANDOS─▶ ConectorJugador ─▶ NodoBroker
 *                         ▲  └─(consultas)─▶ Fachada ─▶ réplica
 *                         │                               ▲
 *                         ├──(observer)───────────────────┤
 *                         │                   Aplicador ◀─EVENTOS─ ConectorJugador ◀─ NodoBroker
 *                         └──(rechazos)── ReceptorRechazos ◀─ERRORES─┘
 *
 * Los Modelos consultan la réplica (a través de la fachada) y mandan sus acciones al Emisor. La
 * réplica solo cambia por el Aplicador, con los eventos que el NodoPartida ya aceptó.
 *
 * @author luisb
 */
public class EnsambladorJugador {

    /** Cada cuánto el Aplicador pide el historial pendiente (recupera eventos perdidos). */
    public static final long SINCRONIZACION_MS = 1000;

    private final ConfiguracionRed red;
    private IMensajeria mensajeria;
    private Aplicador aplicador;

    public EnsambladorJugador(ConfiguracionRed red) {
        this.red = Objects.requireNonNull(red);
    }

    /** Arma el nodo, lo conecta a la red y muestra la pantalla de registro. Llamar en el hilo de Swing. */
    public VistaRegistro ensamblar() {
        String buzon = "jugador-" + UUID.randomUUID();

        // Dominio: la RÉPLICA. Su semilla se reemplaza por la del NodoPartida (evento 1, PARTIDA_CREADA).
        Partida replica = new Partida();
        FachadaPartida dominio = new FachadaPartida(replica);

        // Mensajería y conexión fija con el NodoBroker (publica COMANDOS; recibe EVENTOS y ERRORES)
        mensajeria = MensajeriaFactory.crearMensajeria(red.paraMensajeria(buzon));
        ConectorJugador conector = new ConectorJugador(mensajeria, ConfiguracionRed.BUZON_BROKER);

        // EDA
        Emisor emisor = new Emisor(conector);
        aplicador = new Aplicador(replica, conector, SwingUtilities::invokeLater, SINCRONIZACION_MS);
        ReceptorRechazos rechazos = new ReceptorRechazos(SwingUtilities::invokeLater);   // MISMO hiloUI
        conector.conectar(aplicador, rechazos);

        // Modelos: consultan la réplica (fachada) y actúan a través del Emisor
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

        // Dominio -> Modelos. El ORDEN importa: ModeloRegistro primero (confirma o limpia la
        // Session con el mismo evento que después procesan el lobby y el juego). Los rechazos
        // llegan a los mismos Modelos, en el mismo orden.
        for (ObserverDominio modelo : List.<ObserverDominio>of(modeloRegistro, modeloLobby, modeloJuego)) {
            replica.suscribir(modelo);
            rechazos.suscribir(modelo);
        }

        // Modelos -> Vistas (y ModeloPresentacionJuego -> ModeloFinal)
        modeloRegistro.suscribir(vistaRegistro);
        modeloLobby.suscribir(vistaLobby);
        modeloJuego.suscribir(vistaJuego);
        modeloJuego.suscribir(modeloFinal);
        modeloFinal.suscribir(vistaFinal);

        // Red -> Conector (mensajes del Broker y altas/bajas de buzones del Directorio)
        mensajeria.agregarReceptor(conector);
        mensajeria.agregarObservadorBuzones(conector);

        // Arranque: se registra en el Directorio, se suscribe en el Broker (y otra vez cuando el
        // Directorio anuncie al BROKER) y pide el historial (lo repite cada SINCRONIZACION_MS)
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
