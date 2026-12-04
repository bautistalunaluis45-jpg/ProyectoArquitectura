package com.mycompany.timbiriche_arquisofts;

import ensamblador.ConfiguracionRed;
import ensamblador.EnsambladorPartida;

/**
 * Arranca el NODO PARTIDA. Antes deben estar corriendo el Directorio Central
 * (directorio.DirectorioCentralMain) y el NodoBroker (broker.MainBroker).
 *
 * Uso: MainServidor [archivo.config]
 * Por omisión: config/partida.config (IP y puerto propios + IP y puerto del Directorio).
 *
 * @author luisb
 */
public class MainServidor {

    public static void main(String[] args) throws InterruptedException {
        ConfiguracionRed red = ConfiguracionRed.leer(args.length > 0 ? args[0] : "config/partida.config");

        new EnsambladorPartida(red).ensamblar();
        System.out.println("Partida '" + EnsambladorPartida.BUZON_PARTIDA + "' escuchando en "
                + red.ipLocal() + ":" + red.puertoLocal() + " (Ctrl+C para detener)");
        Thread.currentThread().join();
    }
}
