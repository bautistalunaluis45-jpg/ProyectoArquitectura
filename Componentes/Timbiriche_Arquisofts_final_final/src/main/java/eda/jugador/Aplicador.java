package eda.jugador;

import Dominio.Avatar;
import Dominio.Partida;
import Dominio.Voto;
import eda.Campos;
import eda.IConsumer;
import eda.IPublisher;
import eda.Json;
import eda.TipoEvento;
import eda.Topicos;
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
 * Consumidor del nodo jugador. Es el ÚNICO que cambia la réplica: repite en ella, en orden, cada
 * evento que el servidor ya aceptó. La réplica avisa a los Modelos con su observer de siempre.
 *
 * Consume EVENTOS y los aplica estrictamente por "secuencia" (1, 2, 3...):
 *  - repetidos (secuencia menor a la esperada): se ignoran;
 *  - adelantados (hay un hueco): se guardan y se pide el historial desde el que falta.
 * Los rechazos (ERRORES) NO pasan por aquí: los entrega ReceptorRechazos.
 *
 * Además, cada cierto tiempo pide el historial desde la secuencia esperada. Así se recupera
 * también el ÚLTIMO evento si se pierde (no llega otro después que delate el hueco).
 *
 * Hilos: recibir() llega en el hilo de Mensajería y el reloj en el suyo; el estado de la
 * secuencia se protege con 'synchronized'. La réplica, los Modelos y las Vistas solo se tocan
 * desde 'hiloUI' (en Swing: SwingUtilities::invokeLater), en el mismo orden en que se encolan.
 *
 * @author luisb
 */
public class Aplicador implements IConsumer {

    private static final Logger LOG = Logger.getLogger(Aplicador.class.getName());
    /** Tiempo mínimo entre dos pedidos de historial por hueco, para no saturar al servidor. */
    private static final long ESPERA_ENTRE_PEDIDOS_MS = 250;

    private final Partida replica;
    private final IPublisher publisher;
    private final String servidor;
    private final Executor hiloUI;
    private final long intervaloSincronizacionMs;

    // Estado de la secuencia (protegido por 'this')
    private long esperado = 1;
    private final SortedMap<Long, String> adelantados = new TreeMap<>();
    private long ultimoPedido;

    /** true mientras se aplica un evento en la réplica (solo se usa en hiloUI). */
    private boolean aplicando;
    private ScheduledExecutorService reloj;

    public Aplicador(Partida replica, IPublisher publisher, String servidor, Executor hiloUI,
                     long intervaloSincronizacionMs) {
        this.replica = Objects.requireNonNull(replica);
        this.publisher = Objects.requireNonNull(publisher);
        this.servidor = Objects.requireNonNull(servidor);
        this.hiloUI = Objects.requireNonNull(hiloUI);
        this.intervaloSincronizacionMs = intervaloSincronizacionMs;
        // Diagnóstico: si la réplica rechaza algo que el servidor aceptó, se desincronizó.
        replica.suscribir(evento -> {
            if (aplicando && evento.esRechazo()) {
                LOG.severe("Réplica desincronizada: rechazó un evento aceptado por el servidor (" + evento + ")");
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

    // ------------------------------------------------------------------ IConsumer

    @Override
    public void recibir(Topicos topico, String mensaje) {
        if (topico == Topicos.EVENTOS) {
            ordenar(mensaje);
        }
    }

    // ------------------------------------------------------------------ EVENTOS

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
        json = Json.agregar(json, Campos.DESTINATARIO, servidor);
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
