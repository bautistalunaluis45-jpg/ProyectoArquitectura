package ModeloPresentacion;

import ModeloJuego.ObserverJuego;
import ModeloJuego.Avatar;
import ModeloPresentacion.dto.AvatarDTO;
import ModeloJuego.IRegistroAcciones;
import ModeloJuego.IRegistroConsulta;
import ModeloJuego.Jugador;
import ModeloJuego.Event;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.swing.SwingUtilities;

/**
 * Modelo de la pantalla de registro de un jugador.
 *
 * Guarda los avatares libres y es el único que escribe en la Session cuando el jugador entra o
 * sale. Le interesan JUGADOR_REGISTRADO, JUGADOR_ABANDONO y los errores de registro. La Vista se
 * muestra o no según estoyRegistrado().
 *
 * Ojo: tiene que suscribirse a la Partida antes que ModeloLobby y ModeloPresentacionJuego, para
 * que la Session ya esté actualizada cuando ellos reciban el mismo evento.
 *
 * @author luisb
 */
public class ModeloRegistro implements IConsultaRegistro, ObserverJuego {

    private final IRegistroConsulta consulta;
    private final IRegistroAcciones acciones;
    private final Session session;
    private final List<ObserverModelo> observadores;

    // Datos visuales
    private List<AvatarDTO> avataresDisponibles = List.of();
    private Avatar avatarSolicitado;
    private Event ultimoError;

    public ModeloRegistro(IRegistroConsulta consulta, IRegistroAcciones acciones, Session session) {
        this.consulta = consulta;
        this.acciones = acciones;
        this.session = session;
        this.observadores = new CopyOnWriteArrayList<>();
        refrescarAvatares();
    }

    public void suscribir(ObserverModelo o) {
        if (o != null && !observadores.contains(o)) {
            observadores.add(o);
        }
    }

    public void desuscribir(ObserverModelo o) {
        observadores.remove(o);
    }

    /**
     * Pide registrar al jugador. Guarda los datos en la Session sin confirmar (confirmed = false).
     * La respuesta llega después como evento:
     * - Si llega JUGADOR_REGISTRADO y aparezco con mi nombre y avatar, se confirma.
     * - Si llega un error de registro, se limpia la Session.
     * No importa si el evento llega después de esta llamada, por eso funciona igual por red.
     */
    public void registrarJugador(String nombre, AvatarDTO avatarElegido, EsquemaColores colores) throws Exception {
        if (session.registroPendiente()) {
            return;                                  // ya hay una solicitud en curso
        }
        session.setJugadorLocal(nombre == null ? null : nombre.trim());
        session.setColores(colores);
        session.setConfirmed(false);
        Avatar avatar = DTOMapper.toAvatar(avatarElegido);
        avatarSolicitado = avatar;
        ultimoError = null;
        acciones.registrarJugador(nombre, avatar);
    }

    public Event getUltimoError() {
        return ultimoError;
    }

    /** Revisa si ya estoy en la lista de jugadores con mi nombre y mi avatar. */
    private boolean estoyEnLaLista(boolean compararAvatar) {
        String yo = session.getJugadorLocal();
        if (yo == null) {
            return false;
        }
        for (Jugador j : consulta.getJugadores()) {
            if (j.getNombre().equalsIgnoreCase(yo) && (!compararAvatar || j.getAvatar() == avatarSolicitado)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public List<AvatarDTO> getAvataresDisponibles() {
        return avataresDisponibles;
    }

    @Override
    public boolean estoyRegistrado() {
        return session.getJugadorLocal() != null && session.isConfirmed();
    }

    // Eventos que llegan de la Partida

    @Override
    public void actualizar(Event evento) {
        if (evento.esRechazo()) {
            if (!session.registroPendiente()) {
                return;                          // no es mi rechazo
            }
            session.limpiar();
            ultimoError = evento;
            notificarVistas(evento);
            return;
        }
        switch (evento) {
            case JUGADOR_REGISTRADO -> {
                if (session.registroPendiente() && estoyEnLaLista(true)) {
                    session.setConfirmed(true);      // el registro aceptado es el mío
                }
                refrescarAvatares();
                notificarVistas(evento);
            }
            case JUGADOR_ABANDONO -> {
                if (session.isConfirmed() && !estoyEnLaLista(false)) {
                    session.limpiar();               // el que salió fui yo
                }
                refrescarAvatares();
                notificarVistas(evento);
            }
            default -> { /* no es de esta pantalla */ }
        }
    }

    private void refrescarAvatares() {
        avataresDisponibles = DTOMapper.toAvataresDTO(consulta.getAvataresDisponibles());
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
