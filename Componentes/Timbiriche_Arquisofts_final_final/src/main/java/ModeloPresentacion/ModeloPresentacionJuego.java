package ModeloPresentacion;

import ModeloJuego.ObserverJuego;
import ModeloJuego.IJuegoAcciones;
import ModeloJuego.IJuegoConsulta;
import ModeloJuego.Jugador;
import ModeloJuego.Voto;
import ModeloPresentacion.dto.ResultadoVotacionDTO;
import ModeloPresentacion.dto.VotoDTO;
import ModeloPresentacion.dto.JugadaDTO;
import ModeloPresentacion.dto.JugadorPanelDTO;
import ModeloPresentacion.dto.JugadorTableroDTO;
import ModeloPresentacion.dto.SeleccionDTO;
import ModeloPresentacion.dto.VotacionDTO;
import ModeloJuego.Event;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.swing.SwingUtilities;

/**
 * Modelo de la pantalla de partida de un jugador.
 *
 * Cuando la Partida avisa un evento, este modelo vuelve a leer lo que cambió, actualiza sus DTOs
 * y les avisa a sus vistas. Las vistas luego piden los datos con los get, que solo regresan lo
 * que ya está guardado.
 *
 * @author luisb
 */
public class ModeloPresentacionJuego implements ObserverJuego, IConsultaJuego {

    private final Session session;
    private final IJuegoConsulta consulta;
    private final IJuegoAcciones acciones;
    private final List<ObserverModelo> observadores;

    // Datos para la vista, ya convertidos a DTO
    private List<JugadorPanelDTO> jugadoresPanel = List.of();
    private List<JugadaDTO> jugadas = List.of();
    private SeleccionDTO seleccion;
    private VotacionDTO votacion = new VotacionDTO(ResultadoVotacionDTO.SIN_VOTACION, 0, 0, false);
    private int dimension;

    /** true desde que arranca la partida hasta que este jugador sale de ella o pasa a resultados. */
    private boolean activo;
    /**
     * Solicitud que mandé y que todavía no tiene respuesta (NINGUNA si no hay). Sirve para saber si un rechazo es mío.
     */
    private Solicitud pendiente = Solicitud.NINGUNA;
    private Event ultimoError;
    private boolean finalSolicitado;

    public ModeloPresentacionJuego(IJuegoConsulta consulta, IJuegoAcciones acciones, Session session) {
        this.session = session;
        this.consulta = consulta;
        this.acciones = acciones;
        this.observadores = new CopyOnWriteArrayList<>();
    }

    public void suscribir(ObserverModelo obs) {
        if (obs != null && !observadores.contains(obs)) {
            observadores.add(obs);
        }
    }

    // Comandos que llegan del Control. Cada uno es una solicitud: si se acepta llega el evento
    // normal, y si se rechaza llega un evento de rechazo que se le pasa a la Vista.

    public void seleccionarPunto(int x, int y) throws Exception {
        solicitar(Solicitud.SELECCION);
        acciones.seleccionarPunto(x, y, session.getJugadorLocal());
    }

    /**
     * Pide abandonar. Aquí todavía no cambia nada: si se acepta llega JUGADOR_ABANDONO y el jugador
     * ya no aparece en la lista; si se rechaza, se le avisa a la Vista.
     */
    public void abandonarJuego() throws Exception {
        solicitar(Solicitud.ABANDONO);
        acciones.abandonar(session.getJugadorLocal());
    }

    public Event getUltimoError() {
        return ultimoError;
    }

    public void proponerFin() throws Exception {
        solicitar(Solicitud.PROPUESTA);
        acciones.proponerFin(session.getJugadorLocal());
    }

    public void votarFin(VotoDTO voto) throws Exception {
        solicitar(Solicitud.VOTO);
        acciones.votar(DTOMapper.toVoto(voto), session.getJugadorLocal());
    }

    private void solicitar(Solicitud solicitud) {
        pendiente = solicitud;
        ultimoError = null;
    }

    /**
     * Manda al jugador a la pantalla de resultados. Solo pasa una vez y solo si sigue en la
     * partida. La vista del juego se oculta y ModeloFinal arma los resultados.
     */
    public void verResultados() {
        if (!activo || finalSolicitado) {
            return;
        }
        finalSolicitado = true;
        activo = false;
        notificarVistas(Event.RESULTADOS_SOLICITADOS);
    }

    // Consultas de la Vista: regresan lo que ya está guardado

    @Override
    public boolean isActivo() {
        return activo;
    }

    /** Se deriva de la lista del panel: no se guarda aparte. */
    @Override
    public JugadorPanelDTO getJugadorEnTurno() {
        for (JugadorPanelDTO jugador : jugadoresPanel) {
            if (jugador.isEnTurno()) {
                return jugador;
            }
        }
        return null;
    }

    @Override
    public JugadorTableroDTO getJugadorEnTurnoTablero() {
        JugadorPanelDTO enTurno = getJugadorEnTurno();
        return enTurno == null ? null : new JugadorTableroDTO(enTurno.getColor(), enTurno.isEsTu());
    }

    @Override
    public List<JugadorPanelDTO> getJugadores() {
        return jugadoresPanel;
    }

    @Override
    public List<JugadaDTO> getJugadas() {
        return jugadas;
    }

    /** Se deriva de la lista de jugadas. */
    @Override
    public JugadaDTO getUltimaJugada() {
        return jugadas.isEmpty() ? null : jugadas.get(jugadas.size() - 1);
    }

    @Override
    public SeleccionDTO getOnSelect() {
        return seleccion;
    }

    @Override
    public int getDimension() {
        return dimension;
    }

    @Override
    public VotacionDTO getVotacion() {
        return votacion;
    }

    // Eventos que llegan de la Partida.
    // A esta pantalla le interesan JUEGO_INICIADO, PUNTO_SELECCIONADO, PUNTO_DESELECCIONADO,
    // LINEA_TRAZADA, CAMBIO_TURNO, JUGADOR_ABANDONO, VOTO_REGISTRADO y JUEGO_TERMINADO.
    // JUGADOR_REGISTRADO es del lobby.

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
            case JUEGO_INICIADO -> {
                if (!sigoEnLaPartida()) {
                    return;                      // no entré a esta partida, por ejemplo si abandoné en el lobby
                }
                activo = true;
                finalSolicitado = false;
                dimension = consulta.getDimension();
                refrescarPanel();
                refrescarJugadas();
                refrescarSeleccion();
                refrescarVotacion();
            }
            case PUNTO_SELECCIONADO, PUNTO_DESELECCIONADO -> {
                if (!activo) {
                    return;
                }
                refrescarSeleccion();
            }
            case LINEA_TRAZADA -> {
                if (!activo) {
                    return;
                }
                refrescarJugadas();
                refrescarPanel();                // cambian los puntajes
                refrescarSeleccion();            // el dominio limpia la selección al jugar
            }
            case CAMBIO_TURNO -> {
                if (!activo) {
                    return;
                }
                refrescarPanel();
                refrescarSeleccion();
            }
            case JUGADOR_ABANDONO -> {
                if (activo && !sigoEnLaPartida()) {
                    activo = false;              // el que salió fui yo: aviso y dejo de reaccionar
                    pendiente = Solicitud.NINGUNA;
                } else if (!activo) {
                    return;                      // abandono del lobby: no es de esta pantalla
                } else {
                    refrescarPanel();
                    refrescarJugadas();          // abandonar deshace las líneas de ese jugador
                    refrescarSeleccion();
                    refrescarVotacion();
                }
            }
            case VOTO_REGISTRADO -> {
                if (!activo) {
                    return;                      // voto del lobby: no es de esta pantalla
                }
                refrescarVotacion();
            }
            case JUEGO_TERMINADO -> {
                if (!activo) {
                    return;
                }
                refrescarPanel();
                refrescarVotacion();
                notificarVistas(evento);
                // Si se terminó por votación, primero se muestra el aviso y el jugador pasa a resultados
                // desde la Vista. Si no, pasa de una vez.
                if (votacion.getResultado() != ResultadoVotacionDTO.GANO_A_FAVOR) {
                    verResultados();
                }
                return;
            }
            default -> {
                return;                          // no es de esta pantalla
            }
        }
        notificarVistas(evento);
    }

    // Cada método vuelve a leer el dominio y reemplaza su DTO completo

    private void refrescarPanel() {
        try {
            jugadoresPanel = DTOMapper.toPanelDTO(consulta.getJugadores(), session.getJugadorLocal(),
                    consulta.getJugadorEnTurno(), session.getColores());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void refrescarJugadas() {
        try {
            jugadas = DTOMapper.toJugadasDTO(consulta.getJugadas(), session.getColores());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void refrescarSeleccion() {
        try {
            Jugador turno = consulta.getJugadorEnTurno();
            seleccion = (turno == null) ? null
                    : DTOMapper.toSeleccionDTO(consulta.getPuntoSeleccionado(),
                            session.getColores().resolver(turno.getColor()));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void refrescarVotacion() {
        try {
            votacion = DTOMapper.toVotacionDTO(consulta.getResultadoVotacion(), consulta.getVotacion(), buscarLocal());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Métodos de apoyo

    private Jugador buscarLocal() throws Exception {
        String local = session.getJugadorLocal();
        if (local == null) {
            return null;
        }
        for (Jugador jugador : consulta.getJugadores()) {
            if (jugador.getNombre().equalsIgnoreCase(local)) {
                return jugador;
            }
        }
        return null;
    }

    /**
     * Revisa si el evento significa que mi solicitud se aceptó. Se ve por el estado del dominio y
     * no por el momento en que llega, así funciona igual cuando la respuesta viene por la red.
     * El abandono se revisa aparte, en JUGADOR_ABANDONO.
     */
    private void resolverPendiente(Event evento) {
        boolean aceptada = switch (pendiente) {
            case SELECCION -> (evento == Event.PUNTO_SELECCIONADO || evento == Event.PUNTO_DESELECCIONADO
                    || evento == Event.LINEA_TRAZADA) && estoyEnTurno();
            case VOTO, PROPUESTA -> evento == Event.VOTO_REGISTRADO && miVoto() != null;
            default -> false;
        };
        if (aceptada) {
            pendiente = Solicitud.NINGUNA;
        }
    }

    private boolean estoyEnTurno() {
        try {
            Jugador turno = consulta.getJugadorEnTurno();
            String local = session.getJugadorLocal();
            return turno != null && local != null && turno.getNombre().equalsIgnoreCase(local);
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    private Voto miVoto() {
        try {
            Jugador local = buscarLocal();
            return local == null ? null : consulta.getVotacion().obtenerVoto(local);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private boolean sigoEnLaPartida() {
        try {
            return buscarLocal() != null;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    /** Las Vistas se pintan en el hilo de Swing. */
    private void notificarVistas(Event evento) {
        SwingUtilities.invokeLater(() -> {
            for (ObserverModelo obs : observadores) {
                obs.actualizar(DTOMapper.toEventoDTO(evento));
            }
        });
    }
}
