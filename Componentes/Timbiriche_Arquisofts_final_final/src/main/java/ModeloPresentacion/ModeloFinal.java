package ModeloPresentacion;

import ModeloJuego.IFinalConsulta;
import ModeloPresentacion.dto.JugadorFinalDTO;
import ModeloPresentacion.dto.EventoDTO;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.swing.SwingUtilities;

/**
 * Modelo de la pantalla de resultados de un jugador.
 *
 * No escucha a la Partida sino a ModeloPresentacionJuego, que sabe si el jugador sigue en la
 * partida y cuándo le toca ver los resultados (RESULTADOS_SOLICITADOS). En ese momento arma
 * los DTOs y avisa a su Vista.
 *
 * @author luisb
 */
public class ModeloFinal implements IConsultaFinal, ObserverModelo {

    private final IFinalConsulta consulta;
    private final SessionConsulta session;
    private final List<ObserverModelo> observadores;

    // Datos visuales
    private List<JugadorFinalDTO> resultados = List.of();

    public ModeloFinal(IFinalConsulta consulta, SessionConsulta session) {
        this.consulta = consulta;
        this.session = session;
        this.observadores = new CopyOnWriteArrayList<>();
    }

    public void suscribir(ObserverModelo observer) {
        if (observer != null && !observadores.contains(observer)) {
            observadores.add(observer);
        }
    }

    public void salir() {
        // Salir lo maneja la Vista cerrando su ventana; aquí no hay nada que guardar.
    }

    @Override
    public List<JugadorFinalDTO> getResultados() {
        return resultados;
    }

    // Eventos que manda ModeloPresentacionJuego

    @Override
    public void actualizar(EventoDTO evento) {
        if (evento != EventoDTO.RESULTADOS_SOLICITADOS) {
            return;
        }
        try {
            resultados = DTOMapper.toJugadoresFinalDTO(consulta.getClasificacion(), consulta.getGanadores(),
                    session.getJugadorLocal(), session.getColores());
        } catch (Exception e) {
            e.printStackTrace();
            return;
        }
        notificarVistas(evento);
    }

    /** Las Vistas se pintan en el hilo de Swing. */
    private void notificarVistas(EventoDTO evento) {
        SwingUtilities.invokeLater(() -> {
            for (ObserverModelo obs : observadores) {
                obs.actualizar(evento);
            }
        });
    }
}
