package ensamblador;

import Control.ControlEjercerTurno;
import Control.ControlFinal;
import Control.ControlLobby;
import Control.ControlRegistro;
import Dominio.FachadaPartida;
import Dominio.Partida;
import Model.ModeloFinal;
import Model.ModeloJuego;
import Model.ModeloLobby;
import Model.ModeloRegistro;
import Model.ObserverDominio;
import Model.Session;
import View.VistaFinal;
import View.VistaJuego;
import View.VistaLobby;
import View.VistaRegistro;
import eda.Broker;
import eda.PuenteMensajeria;
import eda.Topicos;
import eda.jugador.Aplicador;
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
 *   Vista ─▶ Control ─▶ Modelo ─(acciones)─▶ Emisor ─COMANDOS─▶ Puente ─▶ red
 *                         ▲  └─(consultas)─▶ Fachada ─▶ réplica
 *                         │                               ▲
 *                         ├──(observer)───────────────────┤
 *                         │                   Aplicador ◀─EVENTOS─ Puente ◀─ red
 *                         └──(rechazos)── ReceptorRechazos ◀─ERRORES─┘
 *
 * Los Modelos consultan la réplica (a través de la fachada) y mandan sus acciones al Emisor. La
 * réplica solo cambia por el Aplicador, con los eventos que el servidor ya aceptó.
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

        // Dominio: la RÉPLICA. Su semilla se reemplaza por la del servidor (evento 1, PARTIDA_CREADA).
        Partida replica = new Partida();
        FachadaPartida dominio = new FachadaPartida(replica);

        // EDA
        Broker broker = new Broker();
        Emisor emisor = new Emisor(broker, EnsambladorServidor.BUZON_SERVIDOR);
        aplicador = new Aplicador(replica, broker, EnsambladorServidor.BUZON_SERVIDOR,
                SwingUtilities::invokeLater, SINCRONIZACION_MS);
        ReceptorRechazos rechazos = new ReceptorRechazos(SwingUtilities::invokeLater);   // MISMO hiloUI

        // Mensajería y Puente
        mensajeria = MensajeriaFactory.crearMensajeria(red.paraMensajeria(buzon));
        PuenteMensajeria puente = new PuenteMensajeria(mensajeria, broker);

        // Modelos: consultan la réplica (fachada) y actúan a través del Emisor
        Session session = new Session(null, null);
        ModeloRegistro modeloRegistro = new ModeloRegistro(dominio, emisor, session);
        ModeloLobby modeloLobby = new ModeloLobby(dominio, emisor, session);
        ModeloJuego modeloJuego = new ModeloJuego(dominio, emisor, session);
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

        // Modelos -> Vistas (y ModeloJuego -> ModeloFinal)
        modeloRegistro.suscribir(vistaRegistro);
        modeloLobby.suscribir(vistaLobby);
        modeloJuego.suscribir(vistaJuego);
        modeloJuego.suscribir(modeloFinal);
        modeloFinal.suscribir(vistaFinal);

        // EDA <-> red
        broker.suscribir(Topicos.COMANDOS, puente);     // salen hacia el servidor
        broker.suscribir(Topicos.EVENTOS, aplicador);   // entran del servidor
        broker.suscribir(Topicos.ERRORES, rechazos);
        mensajeria.agregarReceptor(puente);

        // Arranque: se conecta, pide el historial (y lo vuelve a pedir cada SINCRONIZACION_MS)
        mensajeria.iniciar();
        mensajeria.activarBuzon();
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
