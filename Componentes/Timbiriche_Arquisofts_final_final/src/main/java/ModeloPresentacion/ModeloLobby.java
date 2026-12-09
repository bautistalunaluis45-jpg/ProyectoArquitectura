package ModeloPresentacion;

import ModeloJuego.ObserverJuego;
import ModeloJuego.ILobbyAcciones;
import ModeloJuego.ILobbyConsulta;
import ModeloJuego.Voto;
import ModeloPresentacion.dto.VotoDTO;
import ModeloPresentacion.dto.JugadorLobbyDTO;
import eventos.Event;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.swing.SwingUtilities;

/**
 * Modelo de la sala de espera de UN jugador.
 *
 * Guarda la lista de jugadores del lobby ya convertida a DTO. Eventos que le interesan:
 * JUGADOR_REGISTRADO, JUGADOR_ABANDONO, VOTO_REGISTRADO y JUEGO_INICIADO. Solo reenvía a su
 * Vista los que le tocan a este jugador (los de quien aún no se registra o ya salió se ignoran).
 *
 * @author luisb
 */
public class ModeloLobby implements IConsultaLobby, ObserverJuego {

    private final ILobbyConsulta consulta;
    private final ILobbyAcciones acciones;
    private final Session session;
    private final List<ObserverModelo> observadores;

    // Datos visuales
    private List<JugadorLobbyDTO> jugadores = List.of();

    /** true mientras este jugador está en la sala de espera. */
    private boolean activo;
    /** Mi solicitud sin respuesta (NINGUNA si no hay): decide si un rechazo es mío. */
    private Solicitud pendiente = Solicitud.NINGUNA;
    private Event ultimoError;

    public ModeloLobby(ILobbyConsulta consulta, ILobbyAcciones acciones, Session session) {
        this.consulta = consulta;
        this.acciones = acciones;
        this.session = session;
        this.observadores = new CopyOnWriteArrayList<>();
    }

    public void suscribir(ObserverModelo observer) {
        if (observer != null && !observadores.contains(observer)) {
            observadores.add(observer);
        }
    }

    // ------------------------------------------------------------------
    // Control -> Modelo (comandos). Cada comando es una SOLICITUD: si se acepta llega el evento
    // de siempre; si se rechaza llega un evento de rechazo que se le pasa a la Vista.
    // ------------------------------------------------------------------

    public void votar(VotoDTO voto) throws Exception {
        solicitar(Solicitud.VOTO);
        acciones.votar(DTOMapper.toVoto(voto), session.getJugadorLocal());
    }

    public void quitarVoto() throws Exception {
        solicitar(Solicitud.QUITAR_VOTO);
        acciones.quitarVoto(session.getJugadorLocal());
    }

    private void solicitar(Solicitud solicitud) {
        pendiente = solicitud;
        ultimoError = null;
    }

    /**
     * Solicitud de abandono: no cambia nada todavía. Si el dominio acepta, llega JUGADOR_ABANDONO
     * y yo ya no aparezco en la lista; si lo rechaza, llega el rechazo y se le avisa a la Vista.
     */
    public void abandonar() throws Exception {
        solicitar(Solicitud.ABANDONO);
        acciones.abandonar(session.getJugadorLocal());
    }

    public Event getUltimoError() {
        return ultimoError;
    }

    /**
     * ¿Este evento es la respuesta ACEPTADA a mi solicitud? Se decide por el estado del dominio,
     * no por el momento en que llega. El abandono se resuelve en JUGADOR_ABANDONO.
     */
    private void resolverPendiente(Event evento) {
        boolean aceptada = switch (pendiente) {
            case VOTO -> (evento == Event.VOTO_REGISTRADO && miVoto() != null) || evento == Event.JUEGO_INICIADO;
            case QUITAR_VOTO -> evento == Event.VOTO_REGISTRADO && miVoto() == null;
            default -> false;
        };
        if (aceptada) {
            pendiente = Solicitud.NINGUNA;
        }
    }

    private Voto miVoto() {
        String yo = session.getJugadorLocal();
        if (yo == null) {
            return null;
        }
        try {
            for (ModeloJuego.Jugador j : consulta.getJugadores()) {
                if (j.getNombre().equalsIgnoreCase(yo)) {
                    return consulta.getVotacion().obtenerVoto(j);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    /** Me fui si ya no tengo sesión (ModeloRegistro la limpió) o ya no aparezco en la lista. */
    private boolean meFui() {
        String yo = session.getJugadorLocal();
        if (yo == null) {
            return true;
        }
        try {
            for (ModeloJuego.Jugador j : consulta.getJugadores()) {
                if (j.getNombre().equalsIgnoreCase(yo)) {
                    return false;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return true;
    }

    // ------------------------------------------------------------------
    // Vista -> Modelo (consultas): solo devuelven lo ya guardado
    // ------------------------------------------------------------------

    @Override
    public List<JugadorLobbyDTO> getJugadores() {
        return jugadores;
    }

    @Override
    public boolean isActivo() {
        return activo;
    }

    // ------------------------------------------------------------------
    // Dominio -> Modelo
    // ------------------------------------------------------------------

    @Override
    public void actualizar(Event evento) {
        if (evento.esRechazo()) {
            if (pendiente == Solicitud.NINGUNA) {
                return;                          // no es mi rechazo
            }
            pendiente = Solicitud.NINGUNA;
            ultimoError = evento;
            notificarVistas(evento);
            return;
        }
        resolverPendiente(evento);
        switch (evento) {
            case JUGADOR_REGISTRADO -> {
                if (!session.isConfirmed()) {
                    return;                      // yo aún no me registro (o mi solicitud no es esta)
                }
                activo = true;
                refrescarJugadores();
            }
            case JUGADOR_ABANDONO -> {
                if (!activo) {
                    return;
                } else if (meFui()) {
                    activo = false;              // el que salió fui yo: aviso y dejo de reaccionar
                    pendiente = Solicitud.NINGUNA;
                } else {
                    refrescarJugadores();
                }
            }
            case VOTO_REGISTRADO -> {
                if (!activo) {
                    return;
                }
                refrescarJugadores();
            }
            case JUEGO_INICIADO -> {
                if (!activo) {
                    return;
                }
                activo = false;                  // el lobby termina; sigue la partida
            }
            default -> {
                return;                          // no es de esta pantalla
            }
        }
        notificarVistas(evento);
    }

    private void refrescarJugadores() {
        try {
            jugadores = DTOMapper.toJugadoresLobbyDTO(consulta.getJugadores(), session.getJugadorLocal(),
                    session.getColores(), consulta.getVotacion());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /** Las Vistas se pintan en el hilo de Swing. */
    private void notificarVistas(Event evento) {
        SwingUtilities.invokeLater(() -> {
            for (ObserverModelo obs : observadores) {
                obs.actualizar(evento);
            }
        });
    }
}
