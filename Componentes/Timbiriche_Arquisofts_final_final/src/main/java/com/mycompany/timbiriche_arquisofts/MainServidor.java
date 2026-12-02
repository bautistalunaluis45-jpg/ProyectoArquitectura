package com.mycompany.timbiriche_arquisofts;

import ensamblador.ConfiguracionRed;
import ensamblador.EnsambladorServidor;

/**
 * Arranca el NODO CENTRAL. Antes debe estar corriendo el Directorio Central
 * (proyecto directorio-central, clase directorio.DirectorioCentralMain).
 *
 * Uso: MainServidor [ipLocal] [puerto] [ipDirectorio] [puertoDirectorio]
 * Por omisión: 127.0.0.1 6000 127.0.0.1 5000
 *
 * @author luisb
 */
public class MainServidor {

    public static void main(String[] args) throws InterruptedException {
        ConfiguracionRed red = new ConfiguracionRed(
                arg(args, 0, "127.0.0.1"),
                Integer.parseInt(arg(args, 1, "6000")),
                arg(args, 2, "127.0.0.1"),
                Integer.parseInt(arg(args, 3, "5000")));

        new EnsambladorServidor(red).ensamblar();
        System.out.println("Servidor '" + EnsambladorServidor.BUZON_SERVIDOR + "' escuchando en "
                + red.ipLocal() + ":" + red.puertoLocal() + " (Ctrl+C para detener)");
        Thread.currentThread().join();
    }

    static String arg(String[] args, int i, String porOmision) {
        return args.length > i ? args[i] : porOmision;
    }
}
