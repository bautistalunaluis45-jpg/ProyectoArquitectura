/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package Control;

import ModeloPresentacion.dto.AvatarDTO;
import ModeloPresentacion.EsquemaColores;
import ModeloPresentacion.ModeloRegistro;

/**
 *
 * @author luisb
 */
public class ControlRegistro {
    
    private ModeloRegistro modelo;

    public ControlRegistro(ModeloRegistro modelo) {
        this.modelo = modelo;
    }
    
    
    
    
    public void manejarRegistro(String nombre, AvatarDTO avatar, EsquemaColores colores) throws Exception{
        
        modelo.registrarJugador(nombre, avatar, colores);
    
    }  
}
