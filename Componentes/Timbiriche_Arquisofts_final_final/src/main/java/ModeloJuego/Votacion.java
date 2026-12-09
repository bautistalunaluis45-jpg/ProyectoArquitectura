/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ModeloJuego;

import java.util.HashMap;
import java.util.Map;

/**
 * @author luisb
 */
public class Votacion {
    
    private Map<Jugador, Voto> votos;

    public Votacion() {
        this.votos = new HashMap<>();
    }
    
    public void Votar(Jugador jugador, Voto voto) {
        votos.put(jugador, voto);
    }
    
    public Voto obtenerVoto(Jugador jugador) {
        return votos.get(jugador);
    }
    
    /** En el lobby la partida empieza cuando todos votaron a favor. */
    public ResultadoVotacion analizarVotosAFavor(int cantidadJugadores) {
        if (contarVotos(Voto.FAVOR) >= cantidadJugadores) {
            return ResultadoVotacion.GANO_A_FAVOR;
        }
        return ResultadoVotacion.EN_PROCESO;
    }

    /**
     * Cuenta cuántos jugadores han emitido el voto indicado.
     */
    public int contarVotos(Voto voto) {
        int total = 0;

        for (Voto v : votos.values()) {
            if (v == voto) {
                total++;
            }
        }

        return total;
    }

    /**
     * Votación para terminar la partida: se necesita la unanimidad.
     * Un solo voto en contra la desestima sin esperar a que voten todos.
     */
    public ResultadoVotacion analizarVotosParaTerminar(int cantidadJugadores) {

        if (contarVotos(Voto.EN_CONTRA) > 0) {
            return ResultadoVotacion.GANO_EN_CONTRA;
        }

        if (contarVotos(Voto.FAVOR) >= cantidadJugadores) {
            return ResultadoVotacion.GANO_A_FAVOR;
        }

        return ResultadoVotacion.EN_PROCESO;
    }
    
    public void limpiar() {
        votos.clear();
    }
    
    public void quitarVoto(Jugador jugador) {
        votos.remove(jugador);
    }

    
    
    
    
}
