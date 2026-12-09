package ModeloJuego;

import java.util.List;
import java.util.Objects;

/**
 * Puerta de entrada al componente Dominio: implementa las mismas interfaces de rol que Partida y
 * delega cada llamada en ella, sin agregar lógica.
 *
 * Hoy la usa EnsambladorJugador: los Modelos consultan la réplica a través de ella. El modo local
 * (Ensamblador) y el EDA (Aplicador, Ejecutor) todavía usan Partida directamente.
 * Pendientes (ver Pendientes.md, puntos 6 y 7):
 *  - que nadie fuera del Dominio conozca la clase Partida, solo esta fachada;
 *  - mover aquí la traducción de dominio a DTO.
 *
 * @author luisb
 */
public class FachadaPartida implements IRegistroConsulta, IRegistroAcciones,
        ILobbyConsulta, ILobbyAcciones, IJuegoConsulta, IJuegoAcciones, IFinalConsulta {

    private final Partida partida;

    public FachadaPartida(Partida partida) {
        this.partida = Objects.requireNonNull(partida);
    }

    // ------------------------------------------------------------------ Registro

    @Override
    public void registrarJugador(String nombre, Avatar avatar) throws Exception {
        partida.registrarJugador(nombre, avatar);
    }

    @Override
    public List<Avatar> getAvataresDisponibles() {
        return partida.getAvataresDisponibles();
    }

    /** Lo declaran IRegistroConsulta (sin throws), ILobbyConsulta e IJuegoConsulta. */
    @Override
    public List<Jugador> getJugadores() {
        return partida.getJugadores();
    }

    // ------------------------------------------------------------------ Lobby y Juego (acciones)

    /** Lo declaran ILobbyAcciones e IJuegoAcciones. */
    @Override
    public void votar(Voto voto, String nombre) throws Exception {
        partida.votar(voto, nombre);
    }

    /** Lo declaran ILobbyAcciones e IJuegoAcciones. */
    @Override
    public void abandonar(String nombre) throws Exception {
        partida.abandonar(nombre);
    }

    @Override
    public void quitarVoto(String nombre) throws Exception {
        partida.quitarVoto(nombre);
    }

    @Override
    public void seleccionarPunto(int x, int y, String nombre) throws Exception {
        partida.seleccionarPunto(x, y, nombre);
    }

    @Override
    public void proponerFin(String nombre) throws Exception {
        partida.proponerFin(nombre);
    }

    // ------------------------------------------------------------------ Lobby y Juego (consultas)

    /** La declaran ILobbyConsulta e IJuegoConsulta. */
    @Override
    public Votacion getVotacion() {
        return partida.getVotacion();
    }

    @Override
    public List<Jugada> getJugadas() throws Exception {
        return partida.getJugadas();
    }

    @Override
    public Jugador getJugadorEnTurno() throws Exception {
        return partida.getJugadorEnTurno();
    }

    @Override
    public PuntoSeleccionado getPuntoSeleccionado() throws Exception {
        return partida.getPuntoSeleccionado();
    }

    @Override
    public Jugada getUltimaJugada() throws Exception {
        return partida.getUltimaJugada();
    }

    @Override
    public ResultadoVotacion getResultadoVotacion() {
        return partida.getResultadoVotacion();
    }

    @Override
    public int getDimension() {
        return partida.getDimension();
    }

    // ------------------------------------------------------------------ Final

    @Override
    public List<Jugador> getClasificacion() throws Exception {
        return partida.getClasificacion();
    }

    @Override
    public List<Jugador> getGanadores() throws Exception {
        return partida.getGanadores();
    }
}
