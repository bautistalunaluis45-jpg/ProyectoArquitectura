/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package ModeloPresentacion;

import ModeloPresentacion.dto.JugadorFinalDTO;
import java.util.List;

/**
 *
 * @author luisb
 */
public interface IConsultaFinal {
    
    public List<JugadorFinalDTO> getResultados() throws Exception;
    
}
