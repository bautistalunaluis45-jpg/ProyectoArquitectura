package ModeloJuego.eda.jugador;

import ModeloJuego.Avatar;
import ModeloJuego.Partida;
import ModeloJuego.Voto;
import ModeloJuego.eda.Campos;
import ModeloJuego.eda.IConsumer;
import ModeloJuego.eda.IPublisher;
import ModeloJuego.eda.Json;
import ModeloJuego.eda.TipoEvento;
import ModeloJuego.eda.Topicos;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.concurrent.Executor;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Recibe los EVENTOS en el nodo jugador y los aplica en la réplica, en orden de secuencia.
 *
 * @author luisb
 */
public class Aplicador implements IConsumer {

    private static final Logger LOG = Logger.getLogger(Aplicador.class.getName());

    private final Partida replica;
    private final IPublisher publisher;
    private final Executor hiloUI;

    private long esperado = 1;
    private final SortedMap<Long, String> adelantados = new TreeMap<>();

    public Aplicador(Partida replica, IPublisher publisher, Executor hiloUI) {
        this.replica = replica;
        this.publisher = publisher;
        this.hiloUI = hiloUI;
    }

    /** Al arrancar pide todo el historial. */
    public synchronized void iniciar() {
        pedirHistorial();
    }

    @Override
    public void recibir(Topicos topico, String mensaje) {
        if (topico == Topicos.EVENTOS) {
            ordenar(mensaje);
        }
    }

    private synchronized void ordenar(String evento) {
        long secuencia = Json.extraerNumero(evento, Campos.SECUENCIA);
        if (secuencia < esperado) {
            return; // repetido
        }
        adelantados.putIfAbsent(secuencia, evento);
        while (adelantados.containsKey(esperado)) {
            String siguiente = adelantados.remove(esperado);
            esperado++;
            hiloUI.execute(() -> aplicar(siguiente));
        }
        if (!adelantados.isEmpty()) {
            pedirHistorial(); // falta un evento
        }
    }

    private void pedirHistorial() {
        String json = Json.agregar(Json.vacio(), Campos.DESDE, esperado);
        json = Json.agregar(json, Campos.TIPO_EVENTO, TipoEvento.SOLICITAR_HISTORIAL.name());
        publisher.publicar(Topicos.COMANDOS, json);
    }

    /** Repite el evento en la réplica. Corre en el hilo de Swing. */
    private void aplicar(String evento) {
        try {
            TipoEvento tipo = TipoEvento.valueOf(Json.extraer(evento, Campos.TIPO_EVENTO));
            String jugador = Json.extraer(evento, Campos.JUGADOR);
            switch (tipo) {
                case PARTIDA_CREADA -> replica.fijarSemilla(Json.extraerNumero(evento, Campos.SEMILLA));
                case REGISTRAR_JUGADOR -> replica.registrarJugador(jugador,
                        Avatar.valueOf(Json.extraer(evento, Campos.AVATAR)));
                case VOTAR -> replica.votar(Voto.valueOf(Json.extraer(evento, Campos.VOTO)), jugador);
                case QUITAR_VOTO -> replica.quitarVoto(jugador);
                case ABANDONAR -> replica.abandonar(jugador);
                case PROPONER_FIN -> replica.proponerFin(jugador);
                case SELECCIONAR_PUNTO -> replica.seleccionarPunto(
                        (int) Json.extraerNumero(evento, Campos.X),
                        (int) Json.extraerNumero(evento, Campos.Y), jugador);
                default -> { }
            }
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "No se pudo aplicar el evento " + evento, e);
        }
    }
}
