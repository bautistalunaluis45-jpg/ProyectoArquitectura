package com.mycompany.timbiriche_arquisofts;

import ensamblador.ConfiguracionRed;
import ensamblador.EnsambladorJugador;
import javax.swing.SwingUtilities;

/**
 * Inicia un jugador con su propia ventana. Se pueden abrir varios en la misma computadora.
 * Antes hay que iniciar el Directorio Central y MainServidor.
 *
 * Uso: MainJugador [archivo.config]
 * Si no se indica, se usa config/jugador.config. Con nodo.puerto = 0 cada jugador toma un puerto libre.
 *
 * @author luisb
 */
public class MainJugador {

    public static void main(String[] args) {
        ConfiguracionRed red = ConfiguracionRed.leer(args.length > 0 ? args[0] : "config/jugador.config");

        SwingUtilities.invokeLater(() -> new EnsambladorJugador(red).ensamblar());
    }
}
