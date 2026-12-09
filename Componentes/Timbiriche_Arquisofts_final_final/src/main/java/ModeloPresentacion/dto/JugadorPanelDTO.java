/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ModeloPresentacion.dto;

import java.awt.Color;

/**
 *
 * @author luisb
 */
public class JugadorPanelDTO {
    
    private String nombre;
    private int puntaje;
    private boolean esTu;
    private boolean enTurno;
    private Color color;
    private AvatarDTO avatar;

    public JugadorPanelDTO(String nombre, int puntaje, boolean esTu, boolean enTurno, Color color, AvatarDTO avatar) {
        this.nombre = nombre;
        this.puntaje = puntaje;
        this.esTu = esTu;
        this.enTurno = enTurno;
        this.color = color;
        this.avatar = avatar;
    }

    public String getNombre() {
        return nombre;
    }

    public int getPuntaje() {
        return puntaje;
    }

    public boolean isEsTu() {
        return esTu;
    }

    public boolean isEnTurno() {
        return enTurno;
    }
    
    public Color getColor() {
        return color;
    }

    public AvatarDTO getAvatar() {
        return avatar;
    }
    
}
