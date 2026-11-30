
package org.codedesc;

import org.codedesc.contratos.ISerializador;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.io.UncheckedIOException;

/**
 * Esta clase se encarga de convertir un objeto serializable
 * en un arreglo de bytes.
 *
 * La idea es que otros componentes, como el de Conexion TCP,
 * puedan utilizar esos bytes sin necesidad de conocer la
 * estructura interna del objeto original.
 *
 * @param <T> Tipo de objeto que implementa Serializable.
 */
class Serializador<T extends Serializable>
        implements ISerializador<T> {

    /**
     * Convierte un objeto de tipo T en un arreglo de bytes.
     *
     * @param objeto Objeto que deseamos serializar.
     * @return Arreglo de bytes que representa al objeto.
     */
    @Override
    public byte[] objetoABytes(T objeto) {

        // Antes de intentar serializar, verificamos que
        // realmente hayamos recibido un objeto.
        if (objeto == null) {
            throw new IllegalArgumentException(
                    "El objeto a serializar no puede ser null"
            );
        }

        /*
         * ByteArrayOutputStream nos permite almacenar los
         * bytes generados directamente en memoria.
         *
         * ObjectOutputStream se encarga de convertir el
         * objeto a su representacion serializada y escribirla
         * en el flujo anterior.
         *
         * Utilizamos try-with-resources para que Java cierre
         * automaticamente ambos flujos al terminar.
         */
        try (ByteArrayOutputStream bos =
                     new ByteArrayOutputStream();

             ObjectOutputStream oos =
                     new ObjectOutputStream(bos)) {

            // Escribimos el objeto en el flujo de salida.
            // ObjectOutputStream realiza la serializacion.
            oos.writeObject(objeto);

            // Nos aseguramos de enviar al flujo de memoria
            // cualquier dato que pudiera quedar pendiente.
            oos.flush();

            // Recuperamos los bytes almacenados en memoria
            // y los devolvemos al componente que nos llamo.
            return bos.toByteArray();

        } catch (IOException e) {

            /*
             * Si ocurre un error durante la serializacion,
             * propagamos una excepcion en lugar de devolver
             * null y ocultar la causa del problema.
             *
             * Conservamos la excepcion original para
             * facilitar el diagnostico del error.
             */
            throw new UncheckedIOException(
                    "No fue posible serializar el objeto", e
            );
        }
    }
}
