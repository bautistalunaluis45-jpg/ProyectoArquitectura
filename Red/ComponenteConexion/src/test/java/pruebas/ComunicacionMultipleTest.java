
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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

public class ComunicacionMultipleTest {

    @Test
    void hostAEnviaTresMensajesAHostB() throws Exception {

        final String ip = "127.0.0.1";
        final int puertoB = 5001;

        // Tres mensajes independientes.
        byte[][] mensajesEnviados = {
                "Primer mensaje desde Host A"
                        .getBytes(StandardCharsets.UTF_8),

                "Segundo mensaje desde Host A"
                        .getBytes(StandardCharsets.UTF_8),

                "Tercer mensaje desde Host A"
                        .getBytes(StandardCharsets.UTF_8)
        };

        // Lista que almacenará los bytes recibidos.
        List<byte[]> mensajesRecibidos =
                new ArrayList<>();

        // Esperaremos tres recepciones.
        CountDownLatch recepciones =
                new CountDownLatch(3);

        // Contrato externo del Host B.
        IReceptorExterno receptorExternoB = bytes -> {

            synchronized (mensajesRecibidos) {
                mensajesRecibidos.add(
                        Arrays.copyOf(bytes, bytes.length)
                );
            }

            System.out.println(
                    "[TEST] Host B recibio mensaje "
                            + (3 - recepciones.getCount() + 1)
            );

            recepciones.countDown();
        };

        // Mecanismo de entrada del Host B.
        ServidorTCP servidorB =
                new ServidorTCP(puertoB);

        Receptor receptorB =
                new Receptor(receptorExternoB);

        servidorB.addObserver(receptorB);

        // Mecanismo de salida del Host A.
        IDispatcher dispatcherA =
                DispatcherFactory.crearDispatcher();

        try {
            servidorB.iniciar();

            // Comprobar que el servidor acepta conexiones.
            esperarServidor(ip, puertoB);

            // Enviar los tres mensajes consecutivamente.
            for (int i = 0; i < mensajesEnviados.length; i++) {

                System.out.println(
                        "[TEST] Host A enviando mensaje "
                                + (i + 1)
                );

                dispatcherA.dispatch(
                        ip,
                        puertoB,
                        mensajesEnviados[i]
                );
            }

            // Esperar como máximo 5 segundos.
            boolean recibidos =
                    recepciones.await(5, TimeUnit.SECONDS);

            assertTrue(
                    recibidos,
                    "Host B no recibio los tres mensajes"
            );

            // Obtener una copia estable de la lista.
            List<byte[]> copiaRecibidos;

            synchronized (mensajesRecibidos) {
                copiaRecibidos =
                        new ArrayList<>(mensajesRecibidos);
            }

            assertEquals(
                    3,
                    copiaRecibidos.size(),
                    "Cantidad incorrecta de mensajes recibidos"
            );

            // Verificar cada mensaje, sin asumir orden.
            boolean[] encontrados =
                    new boolean[mensajesEnviados.length];

            for (byte[] recibido : copiaRecibidos) {

                boolean coincide = false;

                for (int i = 0;
                     i < mensajesEnviados.length;
                     i++) {

                    if (!encontrados[i]
                            && Arrays.equals(
                            recibido,
                            mensajesEnviados[i]
                    )) {

                        encontrados[i] = true;
                        coincide = true;
                        break;
                    }
                }

                assertTrue(
                        coincide,
                        "Se recibio un mensaje incorrecto "
                                + "o duplicado"
                );
            }

            // Todos los mensajes deben estar presentes.
            for (int i = 0; i < encontrados.length; i++) {
                assertTrue(
                        encontrados[i],
                        "Falta el mensaje " + (i + 1)
                );
            }

            // Mostrar el orden real de recepción.
            System.out.println(
                    "[TEST] Orden de recepcion observado:"
            );

            for (int i = 0; i < copiaRecibidos.size(); i++) {

                String contenido = new String(
                        copiaRecibidos.get(i),
                        StandardCharsets.UTF_8
                );

                System.out.println(
                        "[TEST] Recepcion "
                                + (i + 1)
                                + ": " + contenido
                );
            }

            System.out.println(
                    "[TEST] Tres mensajes recibidos "
                            + "correctamente"
            );

        } finally {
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

        fail("Servidor TCP no inicio en puerto " + puerto);
    }
}
