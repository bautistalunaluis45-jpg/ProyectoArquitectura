
package org.codedesc;

import org.codedesc.contratos.IDeserializador;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InvalidClassException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.Serializable;
import java.io.UncheckedIOException;
import java.util.Objects;

/**
 * Esta clase se encarga de reconstruir un objeto Java
 * a partir de un arreglo de bytes previamente serializado.
 *
 * El tipo esperado se proporciona al crear el deserializador,
 * permitiendo comprobar que el objeto reconstruido corresponde
 * con el tipo que necesita el componente consumidor.
 *
 * @param <T> Tipo de objeto que implementa Serializable.
 */
class Deserializador<T extends Serializable>
        implements IDeserializador<T> {

    // Conservamos el tipo de objeto que esperamos reconstruir.
    private final Class<T> tipoEsperado;

    /**
     * Recibimos el tipo esperado para validar el resultado.
     *
     * @param tipoEsperado Clase del objeto que se desea reconstruir.
     */
    Deserializador(Class<T> tipoEsperado) {
        this.tipoEsperado = Objects.requireNonNull(
                tipoEsperado,
                "El tipo esperado no puede ser null"
        );
    }

    /**
     * Reconstruye un objeto a partir de sus bytes.
     *
     * @param datos Arreglo de bytes previamente serializado.
     * @return Objeto reconstruido del tipo esperado.
     */
    @Override
    public T bytesAObjeto(byte[] datos) {

        // No intentamos reconstruir objetos a partir
        // de referencias nulas o arreglos vacios.
        if (datos == null || datos.length == 0) {
            throw new IllegalArgumentException(
                    "Los datos no pueden ser null ni estar vacios"
            );
        }

        /*
         * ByteArrayInputStream permite leer los bytes
         * almacenados en memoria como un flujo de entrada.
         *
         * ObjectInputStream interpreta esos bytes y
         * reconstruye el objeto serializado.
         *
         * try-with-resources cierra ambos flujos al terminar.
         */
        try (ByteArrayInputStream bis =
                     new ByteArrayInputStream(datos);

             ObjectInputStream ois =
                     new ObjectInputStream(bis)) {

            /*
             * Aplicamos un filtro de deserializacion.
             *
             * Este filtro limita la cantidad de referencias,
             * la profundidad del grafo y el tamano de arreglos.
             *
             * NOTA: estos limites no sustituyen una lista
             * de clases permitidas. Esa politica se definira
             * cuando conozcamos los tipos reales de Mensajeria.
             */
            ObjectInputFilter filtro = info -> {

                if (info.depth() > 20
                        || info.references() > 1000
                        || info.arrayLength() > 100_000) {

                    return ObjectInputFilter.Status.REJECTED;
                }

                return ObjectInputFilter.Status.UNDECIDED;
            };

            ois.setObjectInputFilter(filtro);

            // Reconstruimos el objeto a partir de los bytes.
            Object objeto = ois.readObject();

            // Comprobamos que el objeto reconstruido
            // corresponda con el tipo que esperamos.
            if (!tipoEsperado.isInstance(objeto)) {
                throw new IllegalArgumentException(
                        "El objeto recibido no corresponde al tipo "
                                + tipoEsperado.getName()
                );
            }

            // Realizamos una conversion verificada al tipo T.
            return tipoEsperado.cast(objeto);

        } catch (InvalidClassException e) {

            // Puede ocurrir por incompatibilidad de clases
            // o porque el filtro rechazo la deserializacion.
            throw new UncheckedIOException(
                    "La clase recibida no es valida "
                            + "para deserializar", e
            );

        } catch (IOException e) {

            // Propagamos los errores de lectura sin ocultarlos.
            throw new UncheckedIOException(
                    "No fue posible deserializar los datos", e
            );

        } catch (ClassNotFoundException e) {

            // La clase del objeto serializado no esta
            // disponible en el entorno de ejecucion.
            throw new IllegalStateException(
                    "No se encontro la clase del objeto recibido",
                    e
            );
        }
    }
}
