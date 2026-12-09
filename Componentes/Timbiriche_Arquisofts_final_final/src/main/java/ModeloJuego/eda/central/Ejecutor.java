package ModeloJuego.eda.central;

import ModeloJuego.Avatar;
import ModeloJuego.Partida;
import ModeloJuego.Voto;
import ModeloJuego.eda.Campos;
import ModeloJuego.eda.IConsumer;
import ModeloJuego.eda.IPublisher;
import ModeloJuego.eda.Json;
import ModeloJuego.eda.TipoEvento;
import ModeloJuego.eda.Topicos;
import ModeloJuego.Event;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Consumidor de COMANDOS del nodo central. Es el que decide qué pasa en el juego. Ejecuta un
 * comando a la vez sobre la Partida real:
 * - Si se acepta, crea el evento con la siguiente secuencia, lo guarda en el historial y lo
 *   publica en EVENTOS.
 * - Si la Partida lo rechaza, publica el rechazo en ERRORES solo para quien lo mandó.
 *
 * El jugador de cada comando se saca del buzón que lo mandó (el Broker pone el "remitente"),
 * no del JSON. Así nadie puede jugar por otro.
 *
 * El evento 1 es PARTIDA_CREADA y trae la semilla para sortear los turnos. Cualquier buzón puede
 * pedir el historial; desde ese momento recibe los eventos nuevos aunque no se haya registrado,
 * para que su pantalla de registro vea qué avatares están ocupados. Si un jugador entra tarde,
 * reconstruye la partida con el historial.
 *
 * Se publica un evento por cada comando aceptado y no por cada aviso de la Partida, porque las
 * réplicas generan los demás eventos solas al repetir el comando.
 *
 * @author luisb
 */
public class Ejecutor implements IConsumer {

    private static final Logger LOG = Logger.getLogger(Ejecutor.class.getName());

    private final Partida partida;
    private final IPublisher publisher;

    /** Eventos aceptados, en orden. El índice i guarda la secuencia i + 1. */
    private final List<String> historial = new ArrayList<>();
    /** Buzones que reciben los EVENTOS (registrados o solo observando). */
    private final Set<String> conectados = new LinkedHashSet<>();
    /** Nombre del jugador registrado en cada buzón. */
    private final Map<String, String> jugadorPorBuzon = new LinkedHashMap<>();

    /** Rechazo que avisó la Partida durante el comando en curso (null si se aceptó). */
    private Event rechazo;

    public Ejecutor(Partida partida, IPublisher publisher) {
        this.partida = Objects.requireNonNull(partida);
        this.publisher = Objects.requireNonNull(publisher);
        partida.suscribir(evento -> {
            if (evento.esRechazo()) {
                rechazo = evento;
            }
        });
        String creada = Json.agregar(Json.vacio(), Campos.SEMILLA, partida.getSemilla());
        registrarEnHistorial(Json.agregar(creada, Campos.TIPO_EVENTO, TipoEvento.PARTIDA_CREADA.name()));
    }


    @Override
    public synchronized void recibir(Topicos topico, String comando) {
        if (topico != Topicos.COMANDOS) {
            return;
        }
        String remitente = Json.extraer(comando, Campos.REMITENTE);
        TipoEvento tipo;
        try {
            tipo = TipoEvento.valueOf(Json.extraer(comando, Campos.TIPO_EVENTO));
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "Comando ilegible de " + remitente + ": " + comando, e);
            return;
        }
        if (remitente == null) {
            LOG.warning("Comando sin remitente (no pasó por el Broker): " + comando);
            return;
        }
        try {
            switch (tipo) {
                case SOLICITAR_HISTORIAL -> enviarHistorial(remitente, Json.extraerNumero(comando, Campos.DESDE));
                case REGISTRAR_JUGADOR -> registrar(remitente, comando);
                case VOTAR, QUITAR_VOTO, ABANDONAR, PROPONER_FIN, SELECCIONAR_PUNTO -> jugar(remitente, tipo, comando);
                default -> LOG.warning("Tipo no válido como comando: " + comando);
            }
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "No se pudo procesar el comando de " + remitente + ": " + comando, e);
        }
    }

    /**
     * Un buzón dejó de responder. Si era de un jugador, la Partida lo saca como si hubiera
     * abandonado. (Lo va a avisar Mensajería cuando exista IObservadorBuzones.)
     */
    public synchronized void jugadorDesconectado(String buzon) {
        conectados.remove(buzon);
        if (jugadorPorBuzon.containsKey(buzon)) {
            jugar(buzon, TipoEvento.ABANDONAR, Json.vacio());
        }
    }

    // Consultas para monitoreo y pruebas

    /** Secuencia del último evento aceptado. */
    public synchronized long getUltimaSecuencia() {
        return historial.size();
    }

    public synchronized boolean estaConectado(String buzon) {
        return conectados.contains(buzon);
    }

    public synchronized Map<String, String> getJugadoresPorBuzon() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(jugadorPorBuzon));
    }

    // Comandos

    private void registrar(String remitente, String comando) {
        if (jugadorPorBuzon.containsKey(remitente)) {
            LOG.warning("El buzón " + remitente + " ya tiene un jugador registrado; se ignora: " + comando);
            return;
        }
        String nombre = Json.extraer(comando, Campos.JUGADOR);
        String avatar = Json.extraer(comando, Campos.AVATAR);
        rechazo = null;
        ejecutar(() -> partida.registrarJugador(nombre, Avatar.valueOf(avatar)));
        if (rechazo != null) {
            enviarRechazo(remitente);
            return;
        }
        jugadorPorBuzon.put(remitente, nombre);
        String evento = registrarEnHistorial(Json.agregar(base(TipoEvento.REGISTRAR_JUGADOR, nombre), Campos.AVATAR, avatar));
        if (conectados.contains(remitente)) {
            difundir(evento);                            // ya tenía el historial: solo el nuevo
        } else {
            difundir(evento);
            conectados.add(remitente);
            enviarHistorial(remitente, 1);               // entró tarde: se le manda todo el historial
        }
    }

    private void jugar(String remitente, TipoEvento tipo, String comando) {
        String jugador = jugadorPorBuzon.get(remitente);
        if (jugador == null) {
            rechazo = Event.JUGADOR_NO_EXISTE;           // no está registrado con ese buzón
            enviarRechazo(remitente);
            return;
        }
        String evento = base(tipo, jugador);
        rechazo = null;
        switch (tipo) {
            case VOTAR -> {
                String voto = Json.extraer(comando, Campos.VOTO);
                ejecutar(() -> partida.votar(Voto.valueOf(voto), jugador));
                evento = Json.agregar(evento, Campos.VOTO, voto);
            }
            case QUITAR_VOTO -> ejecutar(() -> partida.quitarVoto(jugador));
            case ABANDONAR -> ejecutar(() -> partida.abandonar(jugador));
            case PROPONER_FIN -> ejecutar(() -> partida.proponerFin(jugador));
            case SELECCIONAR_PUNTO -> {
                long x = Json.extraerNumero(comando, Campos.X);
                long y = Json.extraerNumero(comando, Campos.Y);
                ejecutar(() -> partida.seleccionarPunto((int) x, (int) y, jugador));
                evento = Json.agregar(Json.agregar(evento, Campos.Y, y), Campos.X, x);
            }
            default -> throw new IllegalArgumentException("No es una jugada: " + tipo);
        }
        if (rechazo != null) {
            enviarRechazo(remitente);
            return;
        }
        difundir(registrarEnHistorial(evento));
        if (tipo == TipoEvento.ABANDONAR) {
            jugadorPorBuzon.remove(remitente);           // sigue conectado: puede volver a registrarse
        }
    }


    @FunctionalInterface
    private interface Accion {
        void ejecutar() throws Exception;
    }

    /**
     * Ejecuta el comando en la Partida. Los rechazos llegan por el observer; una excepción es un error.
     */
    private void ejecutar(Accion accion) {
        try {
            accion.ejecutar();
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("La Partida lanzó una excepción inesperada", e);
        }
    }

    private static String base(TipoEvento tipo, String jugador) {
        return Json.agregar(Json.agregar(Json.vacio(), Campos.JUGADOR, jugador), Campos.TIPO_EVENTO, tipo.name());
    }

    private String registrarEnHistorial(String evento) {
        String numerado = Json.agregar(evento, Campos.SECUENCIA, historial.size() + 1);
        historial.add(numerado);
        return numerado;
    }

    /** Publica sin destinatario y el Broker lo reenvía a todos los suscritos de EVENTOS. */
    private void difundir(String evento) {
        publisher.publicar(Topicos.EVENTOS, evento);
    }

    /** Manda al buzón los eventos desde 'desde' y lo deja conectado. */
    private void enviarHistorial(String buzon, long desde) {
        conectados.add(buzon);
        for (int i = (int) Math.max(1, desde) - 1; i < historial.size(); i++) {
            enviar(Topicos.EVENTOS, historial.get(i), buzon);
        }
    }

    private void enviarRechazo(String buzon) {
        String error = Json.agregar(Json.vacio(), Campos.RECHAZO, rechazo.name());
        enviar(Topicos.ERRORES, Json.agregar(error, Campos.TIPO_EVENTO, TipoEvento.RECHAZO.name()), buzon);
    }

    private void enviar(Topicos topico, String mensaje, String buzon) {
        publisher.publicar(topico, Json.agregar(mensaje, Campos.DESTINATARIO, buzon));
    }
}
