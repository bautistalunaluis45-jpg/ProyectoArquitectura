
package org.codedesc;

import org.codedesc.contratos.IDeserializador;
import org.codedesc.contratos.ISerializador;

import java.io.Serializable;

/**
 * Fabrica encargada de crear los objetos que realizan
 * las operaciones de serializacion y deserializacion.
 *
 * La idea es que otros componentes utilicen nuestras
 * interfaces sin necesidad de conocer directamente
 * las clases que las implementan.
 */
public class CodeDescFactory {

    /**
     * Crea un serializador para objetos de tipo T.
     *
     * @param <T> Tipo de objeto serializable.
     * @return Implementacion de ISerializador.
     */
    public static <T extends Serializable>
    ISerializador<T> crearSerializador() {

        // Creamos el serializador y lo devolvemos
        // mediante su interfaz publica.
        return new Serializador<>();
    }

    /**
     * Crea un deserializador para un tipo de objeto
     * previamente definido por el componente consumidor.
     *
     * @param <T> Tipo de objeto serializable.
     * @param tipoEsperado Clase del objeto que esperamos recibir.
     * @return Implementacion de IDeserializador.
     */
    public static <T extends Serializable>
    IDeserializador<T> crearDeserializador(
            Class<T> tipoEsperado) {

        /*
         * Proporcionamos el tipo esperado al deserializador
         * para que pueda verificar el objeto reconstruido.
         *
         * Devolvemos la interfaz y no la clase concreta,
         * reduciendo el acoplamiento con otros componentes.
         */
        return new Deserializador<>(tipoEsperado);
    }
}
