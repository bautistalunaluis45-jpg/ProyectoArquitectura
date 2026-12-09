package com.mycompany.timbiriche_arquisofts;

import ModeloJuego.Partida;
import ensamblador.Ensamblador;
import javax.swing.SwingUtilities;

/**
 * Versión local: una sola Partida compartida y un MVC para cada jugador.
 * Uso: Timbiriche_Arquisofts [numeroDeJugadores] (por defecto 3)
 *
 * @author luisb
 */
public class Timbiriche_Arquisofts {

    public static void main(String[] args) {
        int jugadores = 2;
        if (args.length > 0) {
            try {
                jugadores = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.err.println("Número de jugadores inválido, se usarán 3.");
            }
        }
        final int n = jugadores;
        SwingUtilities.invokeLater(() -> {
            Partida partida = new Partida();
            Ensamblador ensamblador = new Ensamblador(partida);
            for (int i = 0; i < n; i++) {
                ensamblador.crearJugador();
            }
        });
    }
}
