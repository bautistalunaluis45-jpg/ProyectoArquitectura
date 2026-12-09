/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package ModeloJuego;

import eventos.Event;

/**
 * Lo implementa quien quiere enterarse de los eventos de la Partida (los Modelos de Presentación).
 * Vive en ModeloJuego para que el dominio no dependa de la presentación.
 *
 * @author luisb
 */
public interface ObserverJuego {
    
    public void actualizar(Event evento);
        
}
