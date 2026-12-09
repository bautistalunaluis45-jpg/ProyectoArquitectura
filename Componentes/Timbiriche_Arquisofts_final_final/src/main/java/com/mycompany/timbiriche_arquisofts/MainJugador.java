package com.mycompany.timbiriche_arquisofts;

import ensamblador.ConfiguracionRed;
import ensamblador.EnsambladorJugador;
import javax.swing.SwingUtilities;

/**
 * Inicia un jugador con su propia ventana. Se pueden abrir varios en la misma computadora.
 *
 * @author luisb
 */
public class MainJugador {

    public static void main(String[] args) {
        ConfiguracionRed red = ConfiguracionRed.leer(args.length > 0 ? args[0] : "config/jugador.config");

        SwingUtilities.invokeLater(() -> new EnsambladorJugador(red).ensamblar());
    }
}
