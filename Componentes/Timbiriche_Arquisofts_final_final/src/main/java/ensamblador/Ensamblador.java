package ensamblador;

import Control.ControlFinal;
import Control.ControlRegistro;
import Control.ControlEjercerTurno;
import Control.ControlLobby;
import ModeloJuego.Partida;
import ModeloPresentacion.ModeloFinal;
import ModeloPresentacion.ModeloPresentacionJuego;
import ModeloPresentacion.ModeloLobby;
import ModeloPresentacion.ModeloRegistro;
import ModeloPresentacion.Session;
import View.VistaFinal;
import View.VistaJuego;
import View.VistaLobby;
import View.VistaRegistro;

/**
 * Crea y conecta todo al iniciar: Session, Modelos, Controles y Vistas de cada jugador. Después ya
 * no interviene; cada Vista se muestra u oculta según los eventos que recibe.
 *
 * Cada modelo recibe solo las interfaces que necesita, separadas en consulta y acciones:
 * IRegistro*, ILobby*, IJuego* e IFinalConsulta (la pantalla final no tiene acciones).
 *
 * @author luisb
 */
public class Ensamblador {

    private final Partida partida;

    public Ensamblador(Partida partida) {
        this.partida = partida;
    }

    /** Arma el MVC de un jugador y deja visible solo su pantalla de registro. */
    public VistaRegistro crearJugador() {
        Session session = new Session(null, null);

        // Modelos
        ModeloRegistro modeloRegistro = new ModeloRegistro(partida, partida, session);
        ModeloLobby modeloLobby = new ModeloLobby(partida, partida, session);
        ModeloPresentacionJuego modeloJuego = new ModeloPresentacionJuego(partida, partida, session);
        ModeloFinal modeloFinal = new ModeloFinal(partida, session);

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

        // Los modelos se suscriben a la Partida. ModeloRegistro va primero porque confirma o limpia
        // la Session antes de que el lobby y el juego procesen el mismo evento.
        partida.suscribir(modeloRegistro);
        partida.suscribir(modeloLobby);
        partida.suscribir(modeloJuego);

        // Las vistas se suscriben a sus modelos, y ModeloFinal a ModeloPresentacionJuego
        modeloRegistro.suscribir(vistaRegistro);
        modeloLobby.suscribir(vistaLobby);
        modeloJuego.suscribir(vistaJuego);
        modeloJuego.suscribir(modeloFinal);
        modeloFinal.suscribir(vistaFinal);

        vistaRegistro.setVisible(true);
        return vistaRegistro;
    }
}
