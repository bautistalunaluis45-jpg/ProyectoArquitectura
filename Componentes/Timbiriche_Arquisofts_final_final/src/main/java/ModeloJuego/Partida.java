/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ModeloJuego;

import ModeloPresentacion.ObserverDominio;
import eventos.Event;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.ListIterator;
import java.util.Objects;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 *
 * @author luisb
 */
public class Partida implements IRegistroConsulta, IRegistroAcciones,
        ILobbyConsulta, ILobbyAcciones, IJuegoConsulta, IJuegoAcciones, IFinalConsulta {
    
    //sout
    
    private List<ObserverDominio> observadores;
    private Tablero tablero;
    private List<Jugador> jugadores;
    private Jugador turnoActual;
    private Votacion votacion;
    private EstadoPartida estado;
    private PuntoSeleccionado onSelect;
    private List<Jugada> jugadas;
    private ResultadoVotacion resultadoFin;
    /**
     * Semilla del sorteo del orden de turnos. Dos Partidas con la misma semilla y los mismos
     * comandos, en el mismo orden, quedan idénticas (la del servidor y cada réplica).
     */
    private long semilla;
    
    
    /** Partida con una semilla al azar (uso local, sin réplicas). */
    public Partida(){
        this(new Random().nextLong());
    }

    /** Partida con una semilla dada: el servidor la elige y las réplicas usan la misma. */
    public Partida(long semilla){
        this.semilla = semilla;
        this.observadores = new CopyOnWriteArrayList<>();
        this.jugadores = new ArrayList<>();
        this.jugadas = new ArrayList<>();
        this.votacion = new Votacion();
        this.estado = EstadoPartida.PREPARANDO;
        this.resultadoFin = ResultadoVotacion.SIN_VOTACION;
    }
    
    private Jugador buscarJugador(String nombre) {
        
        for(Jugador jugador: jugadores) {
            if(jugador.getNombre().equalsIgnoreCase(nombre.trim())) {
                return jugador;
            }
        }
        return null;
    }
    
    public long getSemilla() {
        return semilla;
    }

    /**
     * Cambia la semilla ANTES de que empiece la partida. Lo usa la réplica de cada jugador para
     * adoptar la semilla que eligió el servidor (llega en el primer evento del historial).
     */
    public void fijarSemilla(long semilla) {
        if (estado != EstadoPartida.PREPARANDO) {
            throw new IllegalStateException("La semilla solo se puede fijar antes de empezar la partida");
        }
        this.semilla = semilla;
    }

    /**
     * Revuelve los bits de la semilla (finalizador de SplitMix64). java.util.Random sortea mal con
     * semillas parecidas entre sí (0, 1, 2... o la hora): con esto el sorteo es parejo con
     * cualquier semilla y sigue siendo determinista.
     */
    private static long mezclar(long semilla) {
        long z = semilla + 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    public int getDimension(){
        return tablero.getDimension();
    }
    
    
    private boolean avatarDisponible(Avatar avatar) {
        for (Jugador jugador : jugadores) {
            if (jugador.getAvatar() == avatar) {
                return false;
            }
        }
        return true;
    }
    
    private ColorJugador buscarColorDisponible() {
        for (ColorJugador color : ColorJugador.values()) {
            boolean disponible = true;

            for (Jugador jugador : jugadores) {
                if (jugador.getColor() == color) {
                    disponible = false;
                    break;
                }
            }

            if (disponible) {
                return color;
            }
        }
        return null;
    }
    
    private boolean estaEnTurno(Jugador jugador){
        if(jugador == turnoActual) {
            return true;
        }
        return false;
    }
    
    
    
    private boolean verificarComienzo() {
        
        if (estado != EstadoPartida.PREPARANDO) {
            return false;
        }
        
        int cantJugadores = jugadores.size();
        
        
        if(cantJugadores == 4) {
           return true;
        } 
    
        if(cantJugadores >= 2 && votacion.analizarVotosAFavor(cantJugadores) == ResultadoVotacion.GANO_A_FAVOR) {
            return true;
        }
        return false;
    }
   
    

    /** Avisa a cada observador suscrito del hecho ocurrido; ellos consultan el detalle. */
    private void notificar(Event evento) {
        for (ObserverDominio obs : observadores) {
            obs.actualizar(evento);
        }
    }


    /**
     * Resuelve la votación para terminar la partida con los votos actuales.
     * Si todos están de acuerdo la partida termina; si alguien se opone se desestima.
     */
    private void evaluarVotacionFin() {
        resultadoFin = votacion.analizarVotosParaTerminar(jugadores.size());

        if (resultadoFin == ResultadoVotacion.GANO_A_FAVOR) {
            estado = EstadoPartida.TERMINADA;
        }

        notificar(Event.VOTO_REGISTRADO);

        if (estado == EstadoPartida.TERMINADA) {
            notificar(Event.JUEGO_TERMINADO);
        }
    }

    public void suscribir(ObserverDominio observador) {
        observadores.add(observador);
    }
    
    
    public void desuscribir(ObserverDominio observador) {
            observadores.remove(observador);
        }    
    
    
    /**
     * Arranca la partida. El orden de turnos se sortea con la semilla, así que el mismo sorteo
     * se repite en cualquier Partida con la misma semilla y los mismos jugadores.
     */
    public void empezarJuego(long semilla) {
        
        if (estado != EstadoPartida.PREPARANDO) {
            throw new IllegalStateException("La partida ya comenzó");
        }

        if (jugadores.size() < 2 || jugadores.size() > 4) {
            throw new IllegalStateException(
                "Se necesitan entre 2 y 4 jugadores"
            );
        }
        
        votacion.limpiar();
        
        tablero = new Tablero(calcularDimension());
        estado = EstadoPartida.EN_CURSO;
        Collections.shuffle(jugadores, new Random(mezclar(semilla)));
        turnoActual = jugadores.get(0);
        
        notificar(Event.JUEGO_INICIADO);
        
    
    }
    
    public boolean estaDeseleccionado(int x, int y) {
        if (onSelect == null) return false;

        Punto punto = this.onSelect.getPutnoJugado();
                
        if(punto.getFila() == x && punto.getColumna() == y) {
            return true;
        }
        return false;
    }
    
    private boolean estaIntentandoJugada(int x, int y) {
        if (onSelect == null) return false;
        for(Punto puntoDispo: onSelect.getJugadasDsiponibles()) {
            if(puntoDispo.getFila() == x && puntoDispo.getColumna() == y) {
                return true;
            }
        }
        return false;
    }
    
    public EstadoPartida getEstado() {
        return estado;
    }
    
    public int calcularDimension() {
        return ((jugadores.size() - 1)*10);
    }
    
    private void cambiarTurno() {
        int indiceActual = jugadores.indexOf(turnoActual);

        if (indiceActual == -1) {
            throw new IllegalStateException(
                "El jugador actual no está registrado en la partida"
            );
        }

        int siguienteIndice = (indiceActual + 1) % jugadores.size();
        turnoActual = jugadores.get(siguienteIndice);
    }
    
    private void deshacerJugadas(Jugador jugador) {
        ListIterator<Jugada> iterador =
                jugadas.listIterator(jugadas.size());

        while (iterador.hasPrevious()) {
            Jugada jugada = iterador.previous();

            if (jugada.getJugador() == jugador) {
                Linea linea = jugada.getLinea();

                linea.quitarJugador();

                iterador.remove();
            }
        }
    }
     
    
    @Override
    public void registrarJugador(String nombre, Avatar avatar) throws Exception{
        
        Objects.requireNonNull(nombre, "El nombre es obligatorio");
        Objects.requireNonNull(avatar, "El avatar es obligatorio");

        
        if(estado != EstadoPartida.PREPARANDO) {
            notificar(Event.PARTIDA_EN_CURSO);
            return;
        }
        
        if(jugadores.size() >= 4) {
            notificar(Event.PARTIDA_COMPLETA);
            return;
        }
        
        if(nombre.isBlank()) {
            notificar(Event.NOMBRE_VACIO);
            return;
        }
        
        if (nombre.length() > 15) {
            notificar(Event.NOMBRE_MUY_LARGO);
            return;
        }
        
        if(buscarJugador(nombre) != null) {
            notificar(Event.NOMBRE_REPETIDO);
            return;
        }
        
        if(!avatarDisponible(avatar)) {
            notificar(Event.AVATAR_OCUPADO);
            return;
        }
        
        nombre = nombre.trim();

        nombre = nombre.substring(0, 1).toUpperCase()
                + nombre.substring(1);
        
        
        ColorJugador colorJugador = buscarColorDisponible();
        
        Jugador jugadorNuevo = new Jugador(nombre, colorJugador, avatar);
        
        jugadores.add(jugadorNuevo);
        
        notificar(Event.JUGADOR_REGISTRADO);
        
        if(verificarComienzo()){
            empezarJuego(semilla);
        }
        
        
    }
    
    
    @Override
    public void abandonar(String nombre) throws Exception {
        Objects.requireNonNull(nombre, "El nombre es obligatorio");

        if(nombre.isBlank()) {
            notificar(Event.NOMBRE_VACIO);
            return;
        }
        if(estado == EstadoPartida.TERMINADA) {
            notificar(Event.PARTIDA_TERMINADA);
            return;
        }

        Jugador jugador = buscarJugador(nombre.trim());
        if(jugador == null) {
            notificar(Event.JUGADOR_NO_EXISTE);
            return;
        }

        // Sala de espera: solo se le quita de la lista
        if(estado == EstadoPartida.PREPARANDO) {
            votacion.quitarVoto(jugador);
            jugadores.remove(jugador);
            notificar(Event.JUGADOR_ABANDONO);
            if (verificarComienzo()) {
                empezarJuego(semilla);
            }
            return;
        }

        boolean teniaElTurno = (jugador == turnoActual);
        boolean teniaSeleccion = teniaElTurno && onSelect != null;
        Jugador siguiente = jugadores.get((jugadores.indexOf(jugador) + 1) % jugadores.size());

        deshacerJugadas(jugador);
        votacion.quitarVoto(jugador);
        jugadores.remove(jugador);

        if(teniaElTurno) {
            turnoActual = siguiente;
            onSelect = null;
        } else if(onSelect != null) {
            // Al liberarse sus líneas pueden aparecer destinos nuevos: se refresca la selección
            Punto sel = onSelect.getPutnoJugado();
            onSelect = tablero.seleccionarPunto(sel.getFila(), sel.getColumna());
        }

        notificar(Event.JUGADOR_ABANDONO);
        if(teniaSeleccion) {
            notificar(Event.PUNTO_DESELECCIONADO);
        }

        if(jugadores.size() == 1) {
            estado = EstadoPartida.TERMINADA;
            notificar(Event.JUEGO_TERMINADO);
        } else {
            if(teniaElTurno) {
                notificar(Event.CAMBIO_TURNO);
            }
            // Si había una votación abierta, el voto del que se fue deja de contar
            if(resultadoFin == ResultadoVotacion.EN_PROCESO) {
                evaluarVotacionFin();
            }
        }
    }
        
        
    @Override
    public void votar(Voto voto, String nombre) throws Exception {
        Objects.requireNonNull(voto, "El voto es obligatorio");
        Objects.requireNonNull(nombre, "El nombre es obligatorio");
        
        if (estado == EstadoPartida.TERMINADA) {
            notificar(Event.PARTIDA_TERMINADA);
            return;
        }
        
        nombre = nombre.trim();
        
        if(nombre.isBlank()) {
            notificar(Event.NOMBRE_VACIO);
            return;
        }
        
        Jugador jugador = buscarJugador(nombre);
        
        if(jugador == null) {
            notificar(Event.JUGADOR_NO_EXISTE);
            return;
        }
        
        if(estado == EstadoPartida.EN_CURSO && resultadoFin != ResultadoVotacion.EN_PROCESO) {
            notificar(Event.SIN_VOTACION);
            return;
        }
        
        if(votacion.obtenerVoto(jugador) != null) {
            notificar(Event.YA_VOTASTE);
            return;
        } 
        
        if(estado == EstadoPartida.PREPARANDO && voto == Voto.EN_CONTRA) {
                notificar(Event.VOTO_EN_CONTRA_EN_LOBBY);
                return;       
        } 
        
        votacion.Votar(jugador, voto);
        
        if(estado == EstadoPartida.EN_CURSO) {
            evaluarVotacionFin();
        } else {
            notificar(Event.VOTO_REGISTRADO);
        }
        
        if (estado == EstadoPartida.PREPARANDO && verificarComienzo()) {
            empezarJuego(semilla);
        }

    }
    
    
    /**
     * Abre una votación para terminar la partida antes de tiempo.
     * Quien la propone vota a favor automáticamente.
     */
    @Override
    public void proponerFin(String nombre) throws Exception {
        Objects.requireNonNull(nombre, "El nombre es obligatorio");

        if(estado == EstadoPartida.PREPARANDO) {
            notificar(Event.PARTIDA_NO_INICIADA);
            return;
        }
        if(estado == EstadoPartida.TERMINADA) {
            notificar(Event.PARTIDA_TERMINADA);
            return;
        }

        Jugador jugador = buscarJugador(nombre);

        if(jugador == null) {
            notificar(Event.JUGADOR_NO_EXISTE);
            return;
        }

        if(resultadoFin == ResultadoVotacion.EN_PROCESO) {
            notificar(Event.VOTACION_EN_CURSO);
            return;
        }

        votacion.limpiar();
        resultadoFin = ResultadoVotacion.EN_PROCESO;
        votacion.Votar(jugador, Voto.FAVOR);

        evaluarVotacionFin();
    }
  
    
    
    
    
    @Override
    public void seleccionarPunto(int x, int y, String nombre) throws Exception{
        Objects.requireNonNull(nombre, "El nombre es obligatorio");

        if(estado == EstadoPartida.PREPARANDO) {
            notificar(Event.PARTIDA_NO_INICIADA);
            return;
        }
        if(estado == EstadoPartida.TERMINADA) {
            notificar(Event.PARTIDA_TERMINADA);
            return;
        }
        
        Jugador jugador = buscarJugador(nombre);
        
        if(jugador == null) {
            notificar(Event.JUGADOR_NO_EXISTE);
            return;
        }
        
        if(!estaEnTurno(jugador)) {
            notificar(Event.NO_ES_TU_TURNO);
            return;
        }
        
        if(estaDeseleccionado(x, y)) {
            
            onSelect = null;
            
            notificar(Event.PUNTO_DESELECCIONADO);
        } else if(estaIntentandoJugada(x, y)) {
            
            Punto punto = onSelect.getPutnoJugado();
            Jugada jugada;
            try {
                jugada = tablero.jugarLinea(x, y, punto.getFila(), punto.getColumna(), jugador);
            } catch (Exception e) {
                notificar(Event.JUGADA_INVALIDA);   // el Tablero rechazó la línea
                return;
            }
            jugadas.add(jugada);
            onSelect = null;
            
            notificar(Event.LINEA_TRAZADA);
            
            if(tablero.estaCompleto()) {
                estado = EstadoPartida.TERMINADA;
                notificar(Event.JUEGO_TERMINADO);
            }
            
            if(jugada.getRecuadrosCompletados().isEmpty()) {
                cambiarTurno();
                notificar(Event.CAMBIO_TURNO);
                
            }
            
            
        } else if(onSelect == null) {
            
            try {
                onSelect = tablero.seleccionarPunto(x, y);
            } catch (Exception e) {
                notificar(Event.JUGADA_INVALIDA);   // el Tablero rechazó el punto
                return;
            }
            
            notificar(Event.PUNTO_SELECCIONADO);
            
        } else {
            notificar(Event.VISTA_DESACTUALIZADA);
            return;
        }
        
        
        
    }
    
    @Override
    public Jugador getJugadorEnTurno() {
        return turnoActual;
    }
    
    @Override
    public void quitarVoto(String nombre) throws Exception {
        Objects.requireNonNull(nombre, "El nombre es obligatorio");

        if (estado != EstadoPartida.PREPARANDO) {
            notificar(Event.SOLO_EN_SALA_DE_ESPERA);
            return;
        }

        Jugador jugador = buscarJugador(nombre);
        if (jugador == null) {
            notificar(Event.JUGADOR_NO_EXISTE);
            return;
        }
        if (votacion.obtenerVoto(jugador) == null) {
            notificar(Event.NO_HAS_VOTADO);
            return;
        }

        votacion.quitarVoto(jugador);

        notificar(Event.VOTO_REGISTRADO);
    }


    @Override
    public List<Avatar> getAvataresDisponibles() {
        List<Avatar> avataresDisponibles = new ArrayList<>();

        for (Avatar avatar : Avatar.values()) {
            if (avatarDisponible(avatar)) {
                avataresDisponibles.add(avatar);
            }
        }

        return avataresDisponibles;
    }


    @Override
    public PuntoSeleccionado getPuntoSeleccionado() {
        return onSelect;     
    }

    @Override
    public Jugada getUltimaJugada() {
        return jugadas.isEmpty() ? null : jugadas.get(jugadas.size() - 1);
    }

    @Override
    public List<Jugador> getJugadores() {
        return List.copyOf(jugadores);
    }

    @Override
    public List<Jugada> getJugadas() {
        return List.copyOf(jugadas);
    }

    @Override
    public Votacion getVotacion() {
        return votacion;
    }

    @Override
    public ResultadoVotacion getResultadoVotacion() {
        return resultadoFin;
    }

    /**
     * Jugadores ordenados de mayor a menor puntaje. En caso de empate conservan su orden.
     */
    @Override
    public List<Jugador> getClasificacion() throws Exception {
        if(estado != EstadoPartida.TERMINADA) {
            throw new Exception("La partida aún no ha terminado");
        }

        List<Jugador> clasificacion = new ArrayList<>(jugadores);
        clasificacion.sort((a, b) -> Integer.compare(b.getPuntaje(), a.getPuntaje()));

        return clasificacion;
    }

    /**
     * Jugadores con el puntaje más alto; hay más de uno cuando empatan.
     */
    @Override
    public List<Jugador> getGanadores() throws Exception {
        List<Jugador> clasificacion = getClasificacion();
        List<Jugador> ganadores = new ArrayList<>();

        int puntajeMaximo = clasificacion.get(0).getPuntaje();

        for(Jugador jugador: clasificacion) {
            if(jugador.getPuntaje() == puntajeMaximo) {
                ganadores.add(jugador);
            }
        }

        return ganadores;
    }

    

}