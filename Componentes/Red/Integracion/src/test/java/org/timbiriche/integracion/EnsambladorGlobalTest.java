
package org.timbiriche.integracion;

import org.timbiriche.ensamblador.EnsambladorGlobal;
import org.timbiriche.ensamblador.ComponentesEnsamblados;

import org.junit.jupiter.api.Test;

import java.net.ServerSocket;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pruebas de integración del Ensamblador Global.
 *
 * Verifica que el ensamblador construya correctamente
 * los componentes Code_Desc y ComponenteConexion,
 * y que sus conexiones permitan transmitir y
 * reconstruir un objeto Java.
 *
 * El ensamblador solamente configura las dependencias.
 * La prueba se encarga de iniciar, utilizar y detener
 * los componentes resultantes.
 */
class EnsambladorGlobalTest {

    /**
     * Comprueba que los componentes ensamblados puedan
     * colaborar para transmitir un objeto por TCP.
     *
     * @throws Exception si ocurre un error durante la prueba.
     */
    @Test
    void ensamblarYTransmitirObjetoPorTCP() throws Exception {

        // 1. Preparar el mensaje original.
        MensajePrueba original = new MensajePrueba(
                201,
                "Prueba del Ensamblador Global",
                1
        );

        /*
         * 2. Preparar el consumidor externo.
         *
         * Este consumidor recibirá el objeto una vez
         * que Code_Desc lo haya reconstruido.
         */
        CountDownLatch recepcion = new CountDownLatch(1);

        AtomicReference<MensajePrueba> recibido =
                new AtomicReference<>();

        // 3. Obtener un puerto TCP disponible.
        int puerto;

        try (ServerSocket temporal = new ServerSocket(0)) {
            puerto = temporal.getLocalPort();
        }

        /*
         * 4. Solicitar el ensamblaje.
         *
         * Aquí se crean y conectan los dos componentes.
         * No iniciamos el servidor ni enviamos mensajes
         * mediante el ensamblador.
         */
        ComponentesEnsamblados<MensajePrueba> componentes =
                EnsambladorGlobal.ensamblar(
                        puerto,
                        MensajePrueba.class,
                        mensaje -> {
                            recibido.set(mensaje);
                            recepcion.countDown();
                        }
                );

        /*
         * 5. Comprobar que se obtuvieron los componentes.
         */
        assertNotNull(componentes);
        assertNotNull(componentes.servidor());
        assertNotNull(componentes.dispatcher());
        assertNotNull(componentes.serializador());
        assertNotNull(componentes.deserializador());

        /*
         * 6. Utilizar los componentes ensamblados.
         *
         * La prueba administra su ciclo de vida.
         */
        try {
            componentes.servidor().iniciar();

            assertTrue(
                    componentes.servidor()
                            .esperarInicio(5, TimeUnit.SECONDS),
                    "El servidor TCP no inició a tiempo."
            );

            /*
             * 7. Serializar el mensaje utilizando Code_Desc.
             */
            byte[] datos =
                    componentes.serializador()
                            .objetoABytes(original);

            /*
             * 8. Transmitir los bytes utilizando
             * ComponenteConexion.
             */
            componentes.dispatcher().dispatch(
                    "127.0.0.1",
                    puerto,
                    datos
            );

            /*
             * 9. Esperar la recepción y deserialización.
             *
             * El consumidor configurado durante el
             * ensamblaje recibirá el objeto reconstruido.
             */
            boolean completada =
                    recepcion.await(5, TimeUnit.SECONDS);

            assertTrue(
                    completada,
                    "El mensaje no fue recibido a tiempo."
            );

            /*
             * 10. Comprobar el objeto recuperado.
             */
            MensajePrueba recuperado = recibido.get();

            assertNotNull(
                    recuperado,
                    "El objeto recuperado es nulo."
            );

            assertEquals(
                    original.getId(),
                    recuperado.getId()
            );

            assertEquals(
                    original.getContenido(),
                    recuperado.getContenido()
            );

            assertEquals(
                    original.getNumeroSecuencia(),
                    recuperado.getNumeroSecuencia()
            );

        } finally {

            /*
             * 11. Liberar los recursos de comunicación.
             *
             * Esta responsabilidad permanece fuera
             * del Ensamblador Global.
             */
            componentes.servidor().detener();
        }
    }
}
