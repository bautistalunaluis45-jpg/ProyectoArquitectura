
package pruebas;

import contratos.IDispatcher;
import contratos.IReceptorExterno;
import entrada.Receptor;
import entrada.ServidorTCP;
import salida.DispatcherFactory;

import org.junit.jupiter.api.Test;

import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

public class ComunicacionUnidireccionalTest {

    @Test
    void hostAEnviaBytesAHostB() throws Exception {

        // Configuración del Host B (receptor).
        final String ipHostB = "127.0.0.1";
        final int puertoHostB = 5001;

        // Bytes que enviará el Host A.
        byte[] bytesEnviados =
                "Hola Host B, soy Host A"
                        .getBytes(StandardCharsets.UTF_8);

        // Almacena los bytes recibidos por Host B.
        AtomicReference<byte[]> bytesRecibidos =
                new AtomicReference<>();

        // Señal que indica que llegó un mensaje.
        CountDownLatch mensajeRecibido =
                new CountDownLatch(1);

        // Contrato externo del Host B.
        IReceptorExterno receptorExterno = bytes -> {
            bytesRecibidos.set(bytes);
            mensajeRecibido.countDown();
        };

        // Configurar el mecanismo de entrada de Host B.
        ServidorTCP servidorB = new ServidorTCP(puertoHostB);
        Receptor receptorB = new Receptor(receptorExterno);

        servidorB.addObserver(receptorB);

        try {
            servidorB.iniciar();

            // Esperar a que el servidor esté escuchando.
            esperarServidor(ipHostB, puertoHostB);

            // Configurar el mecanismo de salida de Host A.
            IDispatcher dispatcherA =
                    DispatcherFactory.crearDispatcher();

            // Host A envía los bytes a Host B.
            dispatcherA.dispatch(
                    ipHostB,
                    puertoHostB,
                    bytesEnviados
            );

            // Esperar como máximo 3 segundos.
            boolean recibido =
                    mensajeRecibido.await(3, TimeUnit.SECONDS);

            assertTrue(
                    recibido,
                    "Host B no recibió el mensaje a tiempo"
            );

            assertArrayEquals(
                    bytesEnviados,
                    bytesRecibidos.get(),
                    "Los bytes recibidos son diferentes"
            );

            System.out.println(
                    "[TEST] Host A -> Host B: CORRECTO"
            );

        } finally {
            servidorB.detener();
        }
    }

    @Test
    void hostBEnviaBytesAHostA() throws Exception {

        // Configuración del Host A (receptor).
        final String ipHostA = "127.0.0.1";
        final int puertoHostA = 5000;

        // Bytes enviados desde Host B.
        byte[] bytesEnviados =
                "Hola Host A, soy Host B"
                        .getBytes(StandardCharsets.UTF_8);

        // Almacenar los bytes recibidos por Host A.
        AtomicReference<byte[]> bytesRecibidos =
                new AtomicReference<>();

        // Señal de recepción.
        CountDownLatch mensajeRecibido =
                new CountDownLatch(1);

        // Contrato externo del Host A.
        IReceptorExterno receptorExterno = bytes -> {
            bytesRecibidos.set(bytes);
            mensajeRecibido.countDown();
        };

        // Configurar el mecanismo de entrada de Host A.
        ServidorTCP servidorA = new ServidorTCP(puertoHostA);
        Receptor receptorA = new Receptor(receptorExterno);

        servidorA.addObserver(receptorA);

        try {
            // Iniciar el servidor del Host A.
            servidorA.iniciar();

            // Comprobar que está escuchando.
            esperarServidor(ipHostA, puertoHostA);

            // Configurar el mecanismo de salida de Host B.
            IDispatcher dispatcherB =
                    DispatcherFactory.crearDispatcher();

            // Host B envía los bytes al Host A.
            dispatcherB.dispatch(
                    ipHostA,
                    puertoHostA,
                    bytesEnviados
            );

            // Esperar como máximo 3 segundos.
            boolean recibido =
                    mensajeRecibido.await(3, TimeUnit.SECONDS);

            assertTrue(
                    recibido,
                    "Host A no recibió el mensaje a tiempo"
            );

            // Comprobar integridad de los bytes.
            assertArrayEquals(
                    bytesEnviados,
                    bytesRecibidos.get(),
                    "Los bytes recibidos por Host A son diferentes"
            );

            System.out.println(
                    "[TEST] Host B -> Host A: CORRECTO"
            );

        } finally {
            // Liberar el puerto del Host A.
            servidorA.detener();
        }
    }

    // Comprueba que el servidor ya acepta conexiones.
    private void esperarServidor(String ip, int puerto)
            throws Exception {

        for (int intento = 0; intento < 30; intento++) {
            try (Socket socket = new Socket(ip, puerto)) {
                return;
            } catch (java.io.IOException e) {
                Thread.sleep(100);
            }
        }

        fail("El servidor TCP no inició a tiempo");
    }
}
