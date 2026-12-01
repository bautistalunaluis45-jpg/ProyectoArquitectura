/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package eda;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 *
 * @author luisb
 */
public class Broker implements IPublisher {
    
    
    private Map<Topicos, List<IConsumer>> suscripciones = new HashMap<>();

    public Broker() {
    }
    
    
    
    
    public void suscribir(Topicos topico, IConsumer consumidor) {

        suscripciones
            .computeIfAbsent(topico, k -> new ArrayList<>())
            .add(consumidor);
    }
    
    @Override
    public void publicar(Topicos topico, String evento) {
        List<IConsumer> consumidores = suscripciones.get(topico);

        if (consumidores != null) {
            for (IConsumer consumidor : consumidores) {
                consumidor.recibir(evento);
            }
        }

    }
    
    
    
    
    
}
