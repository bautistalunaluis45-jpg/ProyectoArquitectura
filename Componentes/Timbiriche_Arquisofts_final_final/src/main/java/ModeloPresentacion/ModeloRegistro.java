package ModeloPresentacion;

import ModeloJuego.ObserverJuego;
import ModeloJuego.Avatar;
import ModeloPresentacion.dto.AvatarDTO;
import ModeloJuego.IRegistroAcciones;
import ModeloJuego.IRegistroConsulta;
import ModeloJuego.Jugador;
import eventos.Event;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.swing.SwingUtilities;

/**
 * Modelo de la pantalla de registro de UN jugador.
 *
 * Guarda la lista de avatares libres y es el único que da de alta y de baja al jugador en la
 * Session. Eventos que le interesan: JUGADOR_REGISTRADO y JUGADOR_ABANDONO (cambian los avatares
 * libres y confirman mi alta o mi baja) y los errores de registro (rechazan mi solicitud).
 * La Vista decide si se muestra según estoyRegistrado().
 *
 * IMPORTANTE: debe suscribirse a la Partida ANTES que ModeloLobby y ModeloPresentacionJuego, para que la
 * Session ya esté confirmada (o limpiada) cuando ellos procesen el mismo evento.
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
     * Solicitud de registro: guarda en la Session lo pedido SIN confirmar (confirmed = false).
     * La respuesta llega después como evento del dominio:
     *  - JUGADOR_REGISTRADO con MI nombre y MI avatar en la lista -> confirmed = true.
     *  - Un error de registro mientras tengo la solicitud pendiente -> se limpia la Session.
     * No depende de que el evento llegue durante esta llamada, así que sirve igual con red.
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

    /** ¿Está en la partida un jugador con MI nombre y MI avatar? */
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

    // ------------------------------------------------------------------
    // Dominio -> Modelo
    // ------------------------------------------------------------------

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
                obs.actualizar(evento);
            }
        });
    }
}
