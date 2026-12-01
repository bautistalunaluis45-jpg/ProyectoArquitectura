package org.codedesc;

import org.codedesc.contratos.IDeserializador;
import org.codedesc.contratos.ISerializador;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pruebas unitarias del componente Code_Desc.
 *
 * Comprobamos que el componente pueda convertir
 * objetos serializables a bytes y reconstruirlos.
 *
 * Tambien verificamos que maneje correctamente
 * algunas entradas invalidas.
 */
class CodeDescTest {

    /**
     * Prueba 1:
     * Verificamos que un objeto pueda convertirse
     * en un arreglo de bytes no vacio.
     */
    @Test
    void serializarObjetoCorrectamente() {

        // Solicitamos un serializador a nuestra fabrica.
        ISerializador<String> serializador =
                CodeDescFactory.crearSerializador();

        String mensaje = "Saludos desde Code_Desc";

        // Convertimos nuestro objeto en bytes.
        byte[] datos = serializador.objetoABytes(mensaje);

        // Comprobamos que se generaron bytes.
        assertNotNull(datos);
        assertTrue(datos.length > 0);

        System.out.println("Prueba 1: Serializacion correcta");
    }

    /**
     * Prueba 2:
     * Serializamos un objeto, lo reconstruimos
     * y comprobamos que conserve su contenido.
     */
    @Test
    void serializarYDeserializarCorrectamente() {

        ISerializador<String> serializador =
                CodeDescFactory.crearSerializador();

        IDeserializador<String> deserializador =
                CodeDescFactory.crearDeserializador(
                        String.class
                );

        String original = "Mensaje de prueba";

        // Primera conversion: objeto a bytes.
        byte[] datos = serializador.objetoABytes(original);

        // Segunda conversion: bytes a objeto.
        String recuperado = deserializador.bytesAObjeto(datos);

        // Ambos objetos deben contener el mismo texto.
        assertEquals(original, recuperado);

        System.out.println("Prueba 2: Objeto recuperado = "
                + recuperado);
    }

    /**
     * Prueba 3:
     * No debemos permitir serializar un objeto null.
     */
    @Test
    void rechazarObjetoNulo() {

        ISerializador<String> serializador =
                CodeDescFactory.crearSerializador();

        // Esperamos una excepcion al enviar null.
        assertThrows(
                IllegalArgumentException.class,
                () -> serializador.objetoABytes(null)
        );

        System.out.println("Prueba 3: Objeto null rechazado");
    }

    /**
     * Prueba 4:
     * No debemos permitir deserializar bytes
     * nulos o un arreglo vacio.
     */
    @Test
    void rechazarBytesInvalidos() {

        IDeserializador<String> deserializador =
                CodeDescFactory.crearDeserializador(
                        String.class
                );

        // Verificamos que se rechace null.
        assertThrows(
                IllegalArgumentException.class,
                () -> deserializador.bytesAObjeto(null)
        );

        // Verificamos que se rechace un arreglo vacio.
        assertThrows(
                IllegalArgumentException.class,
                () -> deserializador.bytesAObjeto(new byte[0])
        );

        System.out.println("Prueba 4: Bytes invalidos rechazados");
    }

    /**
     * Prueba 5:
     * Verificamos que el deserializador detecte
     * cuando el objeto recibido es de otro tipo.
     */
    @Test
    void rechazarTipoInesperado() {

        // Creamos un serializador para Integer.
        ISerializador<Integer> serializador =
                CodeDescFactory.crearSerializador();

        // Pero esperamos reconstruir un String.
        IDeserializador<String> deserializador =
                CodeDescFactory.crearDeserializador(
                        String.class
                );

        // Serializamos un Integer.
        byte[] datos = serializador.objetoABytes(123);

        // El deserializador debe rechazarlo
        // porque el objeto no es un String.
        assertThrows(
                IllegalArgumentException.class,
                () -> deserializador.bytesAObjeto(datos)
        );

        System.out.println("Prueba 5: Tipo inesperado rechazado");
    }
}
