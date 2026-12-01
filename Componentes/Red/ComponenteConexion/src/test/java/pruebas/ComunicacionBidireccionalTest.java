
package pruebas;

import contratos.IDispatcher;
import contratos.IReceptorExterno;
import entrada.Receptor;
import entrada.ServidorTCP;
import salida.DispatcherFactory;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class ComunicacionBidireccionalTest {

    @Test
    void hostAEnviaYHostBResponde() throws Exception {

        final String ip = "127.0.0.1";
        final int puertoA = 5000;
        final int puertoB = 5001;

        // Mensajes de cada host.
        byte[] mensajeA = "Hola Host B, soy Host A"
                .getBytes(StandardCharsets.UTF_8);

        byte[] respuestaB = "Hola Host A, soy Host B"
                .getBytes(StandardCharsets.UTF_8);

        // Almacenar los bytes recibidos.
        AtomicReference<byte[]> recibidoPorA =
                new AtomicReference<>();

        AtomicReference<byte[]> recibidoPorB =
                new AtomicReference<>();

        // Señales de recepción.
        CountDownLatch recepcionA = new CountDownLatch(1);
        CountDownLatch recepcionB = new CountDownLatch(1);

        // Mecanismos de salida de ambos hosts.
        IDispatcher dispatcherA =
                DispatcherFactory.crearDispatcher();

        IDispatcher dispatcherB =
                DispatcherFactory.crearDispatcher();

        // Contrato externo del Host A.
        IReceptorExterno receptorExternoA = bytes -> {
            recibidoPorA.set(bytes);
            recepcionA.countDown();
        };

        // Contrato externo del Host B.
        // Al recibir el mensaje, responde al Host A.
        IReceptorExterno receptorExternoB = bytes -> {
            recibidoPorB.set(bytes);

            // B responde utilizando su propio Dispatcher.
            dispatcherB.dispatch(
                    ip,
                    puertoA,
                    respuestaB
            );

            recepcionB.countDown();
        };

        // Servidores TCP.
        ServidorTCP servidorA = new ServidorTCP(puertoA);
        ServidorTCP servidorB = new ServidorTCP(puertoB);

        // Receptores de ambos hosts.
        Receptor receptorA = new Receptor(receptorExternoA);
        Receptor receptorB = new Receptor(receptorExternoB);

        servidorA.addObserver(receptorA);
        servidorB.addObserver(receptorB);

        try {
            // Iniciar ambos servidores.
            servidorA.iniciar();
            servidorB.iniciar();

            // Comprobar que ambos aceptan conexiones.
            esperarServidor(ip, puertoA);
            esperarServidor(ip, puertoB);

            // Host A inicia la comunicación.
            dispatcherA.dispatch(
                    ip,
                    puertoB,
                    mensajeA
            );

            // Esperar ambas recepciones.
            assertTrue(
                    recepcionB.await(3, TimeUnit.SECONDS),
                    "Host B no recibió el mensaje de A"
            );

            assertTrue(
                    recepcionA.await(3, TimeUnit.SECONDS),
                    "Host A no recibió la respuesta de B"
            );

            // Verificar integridad del mensaje A -> B.
            assertArrayEquals(
                    mensajeA,
                    recibidoPorB.get(),
                    "Los bytes recibidos por B son diferentes"
            );

            // Verificar integridad de la respuesta B -> A.
            assertArrayEquals(
                    respuestaB,
                    recibidoPorA.get(),
                    "Los bytes recibidos por A son diferentes"
            );

            System.out.println(
                    "[TEST] Host A -> Host B: CORRECTO"
            );

            System.out.println(
                    "[TEST] Host B -> Host A: CORRECTO"
            );

            System.out.println(
                    "[TEST] Comunicación bidireccional: CORRECTO"
            );

        } finally {
            // Detener ambos servidores.
            servidorA.detener();
            servidorB.detener();
        }
    }

    private void esperarServidor(String ip, int puerto)
            throws Exception {

        for (int intento = 0; intento < 30; intento++) {

            try (Socket socket = new Socket(ip, puerto)) {
                return;

            } catch (IOException e) {
                Thread.sleep(100);
            }
        }

        fail("El servidor TCP no inició en puerto " + puerto);
    }


    @Test
    void hostsEnvianBytesSimultaneamente() throws Exception {

        final String ip = "127.0.0.1";
        final int puertoA = 5000;
        final int puertoB = 5001;

        // Bytes que enviará cada host.
        byte[] mensajeA = "Mensaje simultaneo desde Host A"
                .getBytes(StandardCharsets.UTF_8);

        byte[] mensajeB = "Mensaje simultaneo desde Host B"
                .getBytes(StandardCharsets.UTF_8);

        // Almacenar los mensajes recibidos.
        AtomicReference<byte[]> recibidoPorA =
                new AtomicReference<>();

        AtomicReference<byte[]> recibidoPorB =
                new AtomicReference<>();

        // Señales de recepción.
        CountDownLatch recepcionA = new CountDownLatch(1);
        CountDownLatch recepcionB = new CountDownLatch(1);

        // Barrera para coordinar los dos envíos.
        CountDownLatch preparados = new CountDownLatch(2);
        CountDownLatch iniciarEnvios = new CountDownLatch(1);

        // Cada host tiene su propio Dispatcher.
        IDispatcher dispatcherA =
                DispatcherFactory.crearDispatcher();

        IDispatcher dispatcherB =
                DispatcherFactory.crearDispatcher();

        // Contrato externo del Host A.
        IReceptorExterno receptorExternoA = bytes -> {
            recibidoPorA.set(bytes);
            recepcionA.countDown();
        };

        // Contrato externo del Host B.
        IReceptorExterno receptorExternoB = bytes -> {
            recibidoPorB.set(bytes);
            recepcionB.countDown();
        };

        // Crear los dos servidores TCP.
        ServidorTCP servidorA = new ServidorTCP(puertoA);
        ServidorTCP servidorB = new ServidorTCP(puertoB);

        // Crear y registrar los receptores.
        Receptor receptorA = new Receptor(receptorExternoA);
        Receptor receptorB = new Receptor(receptorExternoB);

        servidorA.addObserver(receptorA);
        servidorB.addObserver(receptorB);

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        try {
            // Iniciar ambos servidores.
            servidorA.iniciar();
            servidorB.iniciar();

            // Comprobar que ambos aceptan conexiones.
            esperarServidor(ip, puertoA);
            esperarServidor(ip, puertoB);

            // Hilo encargado del envío A -> B.
            Future<?> envioA = executor.submit(() -> {

                preparados.countDown();

                if (!iniciarEnvios.await(3, TimeUnit.SECONDS)) {
                    throw new IllegalStateException(
                            "No se autorizo iniciar el envio A"
                    );
                }

                dispatcherA.dispatch(
                        ip,
                        puertoB,
                        mensajeA
                );

                return null;
            });

            // Hilo encargado del envío B -> A.
            Future<?> envioB = executor.submit(() -> {

                preparados.countDown();

                if (!iniciarEnvios.await(3, TimeUnit.SECONDS)) {
                    throw new IllegalStateException(
                            "No se autorizo iniciar el envio B"
                    );
                }

                dispatcherB.dispatch(
                        ip,
                        puertoA,
                        mensajeB
                );

                return null;
            });

            // Confirmar que ambos hilos están preparados.
            assertTrue(
                    preparados.await(3, TimeUnit.SECONDS),
                    "Los hilos no estuvieron preparados a tiempo"
            );

            System.out.println(
                    "[TEST] Iniciando envios simultaneos..."
            );

            // Liberar ambos hilos.
            iniciarEnvios.countDown();

            // Comprobar que los dos envíos finalizaron.
            // get() también propaga errores de los hilos.
            envioA.get(3, TimeUnit.SECONDS);
            envioB.get(3, TimeUnit.SECONDS);

            // Esperar las dos recepciones.
            assertTrue(
                    recepcionA.await(3, TimeUnit.SECONDS),
                    "Host A no recibio el mensaje de B"
            );

            assertTrue(
                    recepcionB.await(3, TimeUnit.SECONDS),
                    "Host B no recibio el mensaje de A"
            );

            // Comprobar integridad de los mensajes.
            assertArrayEquals(
                    mensajeB,
                    recibidoPorA.get(),
                    "Host A recibio bytes incorrectos"
            );

            assertArrayEquals(
                    mensajeA,
                    recibidoPorB.get(),
                    "Host B recibio bytes incorrectos"
            );

            System.out.println(
                    "[TEST] Host A -> Host B: CORRECTO"
            );

            System.out.println(
                    "[TEST] Host B -> Host A: CORRECTO"
            );

            System.out.println(
                    "[TEST] Comunicacion simultanea: CORRECTO"
            );

        } finally {

            // Liberar los hilos incluso si falla la prueba.
            iniciarEnvios.countDown();
            executor.shutdownNow();

            // Liberar los puertos TCP.
            servidorA.detener();
            servidorB.detener();
        }
    }

}
