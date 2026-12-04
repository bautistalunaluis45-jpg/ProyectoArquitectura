package com.mycompany.timbiriche_arquisofts;

import ensamblador.ConfiguracionRed;
import ensamblador.EnsambladorJugador;
import javax.swing.SwingUtilities;

/**
 * Arranca UN jugador (una ventana). Se pueden abrir varios en la misma máquina.
 * Antes deben estar corriendo el Directorio Central y MainServidor.
 *
 * Uso: MainJugador [archivo.config]
 * Por omisión: config/jugador.config (IP y puerto propios + IP y puerto del Directorio).
 * Con nodo.puerto = 0 cada jugador toma un puerto libre.
 *
 * @author luisb
 */
public class MainJugador {

    public static void main(String[] args) {
        ConfiguracionRed red = ConfiguracionRed.leer(args.length > 0 ? args[0] : "config/jugador.config");

        SwingUtilities.invokeLater(() -> new EnsambladorJugador(red).ensamblar());
    }
}
