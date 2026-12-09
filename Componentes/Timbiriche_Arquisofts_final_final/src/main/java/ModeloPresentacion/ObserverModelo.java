package ModeloPresentacion;

import ModeloPresentacion.dto.EventoDTO;

/**
 * Lo implementan las vistas (y ModeloFinal) para enterarse de lo que pasa en un modelo.
 */
public interface ObserverModelo {

    void actualizar(EventoDTO evento);
}
