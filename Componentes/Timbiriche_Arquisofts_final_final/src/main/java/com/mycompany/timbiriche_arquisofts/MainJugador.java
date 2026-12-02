package com.mycompany.timbiriche_arquisofts;

import ensamblador.ConfiguracionRed;
import ensamblador.EnsambladorJugador;
import javax.swing.SwingUtilities;

/**
 * Arranca UN jugador (una ventana). Se pueden abrir varios en la misma máquina.
 * Antes deben estar corriendo el Directorio Central y MainServidor.
 *
 * Uso: MainJugador [ipLocal] [puerto] [ipDirectorio] [puertoDirectorio]
 * Por omisión: 127.0.0.1, un puerto libre, 127.0.0.1, 5000
 *
 * @author luisb
 */
public class MainJugador {

    public static void main(String[] args) {
        ConfiguracionRed red = new ConfiguracionRed(
                MainServidor.arg(args, 0, "127.0.0.1"),
                args.length > 1 ? Integer.parseInt(args[1]) : ConfiguracionRed.puertoLibre(),
                MainServidor.arg(args, 2, "127.0.0.1"),
                Integer.parseInt(MainServidor.arg(args, 3, "5000")));

        SwingUtilities.invokeLater(() -> new EnsambladorJugador(red).ensamblar());
    }
    
    
}
