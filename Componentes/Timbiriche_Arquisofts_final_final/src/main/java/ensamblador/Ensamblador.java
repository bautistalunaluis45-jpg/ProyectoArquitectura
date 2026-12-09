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
 * Raíz de composición: crea y conecta todo desde el principio (Session, Modelos, Controles y
 * Vistas de cada jugador). Después no interviene: las Vistas se muestran y se ocultan solas
 * según los eventos que reciben.
 *
 * Cada modelo recibe del dominio SOLO las interfaces de su rol, separadas en Consulta (lectura)
 * y Acciones (escritura): IRegistro*, ILobby*, IJuego* e IFinalConsulta (Final no tiene acciones).
 *
 * @author luisb
 */
public class Ensamblador {

    private final Partida partida;

    public Ensamblador(Partida partida) {
        this.partida = partida;
    }

    /** Arma el conjunto MVC completo de UN jugador y deja visible solo su pantalla de registro. */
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

        // Dominio -> Modelos. El ORDEN importa: ModeloRegistro primero, porque confirma (o limpia)
        // la Session con el mismo evento que después procesan el lobby y el juego.
        partida.suscribir(modeloRegistro);
        partida.suscribir(modeloLobby);
        partida.suscribir(modeloJuego);

        // Modelos -> Vistas (y ModeloPresentacionJuego -> ModeloFinal)
        modeloRegistro.suscribir(vistaRegistro);
        modeloLobby.suscribir(vistaLobby);
        modeloJuego.suscribir(vistaJuego);
        modeloJuego.suscribir(modeloFinal);
        modeloFinal.suscribir(vistaFinal);

        vistaRegistro.setVisible(true);
        return vistaRegistro;
    }
}
