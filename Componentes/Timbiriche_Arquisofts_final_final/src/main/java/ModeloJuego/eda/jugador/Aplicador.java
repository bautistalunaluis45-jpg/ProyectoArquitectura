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
import java.util.Objects;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Consumidor de EVENTOS del nodo jugador. Es la única clase que modifica la réplica: aplica en
 * orden cada evento que la Partida central ya aceptó, y la réplica avisa a los modelos como siempre.
 *
 * Los eventos se aplican según su "secuencia" (1, 2, 3...). Si llega uno repetido se ignora; si
 * llega uno adelantado se guarda y se pide el historial desde el que falta. Los rechazos no pasan
 * por aquí, los maneja ReceptorRechazos.
 *
 * También pide el historial cada cierto tiempo, para recuperar el último evento si se pierde.
 *
 * recibir() corre en el hilo de Mensajería y el temporizador en el suyo, por eso la secuencia se
 * protege con synchronized. La réplica, los modelos y las vistas solo se tocan desde hiloUI
 * (en Swing, SwingUtilities::invokeLater).
 *
 * @author luisb
 */
public class Aplicador implements IConsumer {

    private static final Logger LOG = Logger.getLogger(Aplicador.class.getName());
    /** Tiempo mínimo entre dos pedidos de historial, para no saturar a la Partida central. */
    private static final long ESPERA_ENTRE_PEDIDOS_MS = 250;

    private final Partida replica;
    private final IPublisher publisher;
    private final Executor hiloUI;
    private final long intervaloSincronizacionMs;

    // Estado de la secuencia (protegido con this)
    private long esperado = 1;
    private final SortedMap<Long, String> adelantados = new TreeMap<>();
    private long ultimoPedido;

    /** true mientras se aplica un evento en la réplica (solo se usa en hiloUI). */
    private boolean aplicando;
    private ScheduledExecutorService reloj;

    public Aplicador(Partida replica, IPublisher publisher, Executor hiloUI,
                     long intervaloSincronizacionMs) {
        this.replica = Objects.requireNonNull(replica);
        this.publisher = Objects.requireNonNull(publisher);
        this.hiloUI = Objects.requireNonNull(hiloUI);
        this.intervaloSincronizacionMs = intervaloSincronizacionMs;
        // Si la réplica rechaza algo que el servidor aceptó, quedó desincronizada.
        replica.suscribir(evento -> {
            if (aplicando && evento.esRechazo()) {
                LOG.severe("Réplica desincronizada: rechazó un evento aceptado por el NodoPartida (" + evento + ")");
            }
        });
    }

    /** Pide el historial de inmediato y luego cada 'intervaloSincronizacionMs'. */
    public synchronized void iniciar() {
        if (reloj != null) {
            return;
        }
        reloj = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "Aplicador-sincronizacion");
            t.setDaemon(true);
            return t;
        });
        reloj.scheduleWithFixedDelay(this::pedirHistorial, 0, intervaloSincronizacionMs, TimeUnit.MILLISECONDS);
    }

    public synchronized void detener() {
        if (reloj != null) {
            reloj.shutdownNow();
            reloj = null;
        }
    }

    /** Secuencia del siguiente evento que se espera (para pruebas y diagnóstico). */
    public synchronized long getEsperado() {
        return esperado;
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
            return;                                          // repetido: ya se aplicó
        }
        adelantados.putIfAbsent(secuencia, evento);
        while (adelantados.containsKey(esperado)) {
            String siguiente = adelantados.remove(esperado);
            esperado++;
            hiloUI.execute(() -> aplicar(siguiente));        // el orden de la cola se respeta
        }
        if (!adelantados.isEmpty() && System.currentTimeMillis() - ultimoPedido >= ESPERA_ENTRE_PEDIDOS_MS) {
            pedirHistorial();                                // hay un hueco: falta 'esperado'
        }
    }

    private synchronized void pedirHistorial() {
        ultimoPedido = System.currentTimeMillis();
        String json = Json.agregar(Json.vacio(), Campos.DESDE, esperado);
        json = Json.agregar(json, Campos.TIPO_EVENTO, TipoEvento.SOLICITAR_HISTORIAL.name());
        try {
            publisher.publicar(Topicos.COMANDOS, json);
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "No se pudo pedir el historial", e);
        }
    }

    /** Repite el evento en la réplica. Corre en hiloUI. */
    private void aplicar(String evento) {
        aplicando = true;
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
                default -> LOG.warning("Evento que no cambia la réplica: " + evento);
            }
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "La réplica no pudo aplicar el evento " + evento, e);
        } finally {
            aplicando = false;
        }
    }
}
