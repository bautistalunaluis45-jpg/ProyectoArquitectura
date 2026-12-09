package ModeloPresentacion;

import ModeloPresentacion.dto.EventoDTO;

/**
 * Lo implementan las vistas (y ModeloFinal) para enterarse de lo que pasa en un modelo.
 * El evento solo dice qué pasó; los datos se piden con los get del modelo.
 */
public interface ObserverModelo {

    void actualizar(EventoDTO evento);
}
