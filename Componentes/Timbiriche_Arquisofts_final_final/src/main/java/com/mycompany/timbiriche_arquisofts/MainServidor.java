package com.mycompany.timbiriche_arquisofts;

import ensamblador.ConfiguracionRed;
import ensamblador.EnsambladorPartida;

/**
 * Inicia el nodo de la Partida. Antes hay que iniciar el Directorio Central
 * (directorio.DirectorioCentralMain) y el Broker (broker.MainBroker).
 *
 * Uso: MainServidor [archivo.config]
 * Si no se indica, se usa config/partida.config.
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
