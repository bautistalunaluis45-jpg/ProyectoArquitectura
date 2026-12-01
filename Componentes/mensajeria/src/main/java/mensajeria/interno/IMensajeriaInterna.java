package mensajeria.interno;

import mensajeria.contratos.IMensajeria;
import mensajeria.modelo.DireccionFisica;

/** Interfaz privada: IMensajeria + métodos usados sólo por los componentes internos. */
public interface IMensajeriaInterna extends IMensajeria {
    String getNombreLocal();
    DireccionFisica getDireccionLocal();
    DireccionFisica getDireccionDirectorio();
    int getIntervaloAlive();
}
