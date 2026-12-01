
package org.timbiriche.integracion;

import org.junit.jupiter.api.Test;
import org.timbiriche.ensamblador.ComponentesEnsamblados;
import org.timbiriche.ensamblador.EnsambladorGlobal;

import java.net.ServerSocket;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class ComunicacionBroadcastCuatroJugadoresTest {

    private static final int TOTAL_JUGADORES = 4;
    private static final int TOTAL_ENTREGAS =
            TOTAL_JUGADORES * TOTAL_JUGADORES;

    private int obtenerPuertoDisponible() throws Exception {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }

    /*
     * Simula la distribución de un mensaje a todos
     * los participantes, incluido el originador.
     *
     * Se serializa el mensaje una vez y se envía
     * una copia de sus bytes a cada servidor TCP.
     */
    private void distribuirMensaje(
            ComponentesEnsamblados<MensajePrueba> origen,
            List<Integer> puertos,
            MensajePrueba mensaje,
            char nombreEmisor) {

        byte[] bytes = origen.serializador()
                .objetoABytes(mensaje);

        System.out.printf(
                "[SERIALIZAR] Jugador %c: mensaje %d -> %d bytes%n",
                nombreEmisor,
                mensaje.getId(),
                bytes.length
        );

        for (int destino = 0;
             destino < TOTAL_JUGADORES;
             destino++) {

            origen.dispatcher().dispatch(
                    "127.0.0.1",
                    puertos.get(destino),
                    bytes
            );

            System.out.printf(
                    "[BROADCAST TCP] %c -> %c | ID=%d%n",
                    nombreEmisor,
                    (char) ('A' + destino),
                    mensaje.getId()
            );
        }
    }

    @Test
    void cuatroJugadoresRecibenBroadcastIncluyendoOriginador()
            throws Exception {

        /*
         * 1. OBTENER CUATRO PUERTOS DIFERENTES
         */
        List<Integer> puertos = new ArrayList<>();
        Set<Integer> puertosUtilizados = new HashSet<>();

        while (puertos.size() < TOTAL_JUGADORES) {
            int puerto = obtenerPuertoDisponible();

            if (puertosUtilizados.add(puerto)) {
                puertos.add(puerto);
            }
        }

        /*
         * 2. PREPARAR LOS BUZONES DE RECEPCIÓN
         */
        List<List<MensajePrueba>> recibidos =
                new ArrayList<>();

        for (int i = 0; i < TOTAL_JUGADORES; i++) {
            recibidos.add(new CopyOnWriteArrayList<>());
        }

        CountDownLatch recepciones =
                new CountDownLatch(TOTAL_ENTREGAS);

        /*
         * 3. ENSAMBLAR LOS CUATRO PARTICIPANTES
         */
        List<ComponentesEnsamblados<MensajePrueba>> jugadores =
                new ArrayList<>();

        for (int i = 0; i < TOTAL_JUGADORES; i++) {

            final int indiceJugador = i;

            ComponentesEnsamblados<MensajePrueba> jugador =
                    EnsambladorGlobal.ensamblar(
                            puertos.get(i),
                            MensajePrueba.class,
                            mensaje -> {

                                recibidos.get(indiceJugador)
                                        .add(mensaje);

                                System.out.printf(
                                        "[RECIBIR/DESERIALIZAR] " +
                                                "Jugador %c recibió " +
                                                "ID=%d | %s | secuencia=%d%n",
                                        (char) ('A' + indiceJugador),
                                        mensaje.getId(),
                                        mensaje.getContenido(),
                                        mensaje.getNumeroSecuencia()
                                );

                                recepciones.countDown();
                            }
                    );

            jugadores.add(jugador);
        }

        ExecutorService ejecutor =
                Executors.newFixedThreadPool(TOTAL_JUGADORES);

        CountDownLatch inicioSimultaneo =
                new CountDownLatch(1);

        try {

            /*
             * 4. INICIAR LOS SERVIDORES TCP
             */
            for (int i = 0; i < TOTAL_JUGADORES; i++) {

                jugadores.get(i).servidor().iniciar();

                assertTrue(
                        jugadores.get(i).servidor()
                                .esperarInicio(
                                        5, TimeUnit.SECONDS
                                ),
                        "No inició el servidor del jugador "
                                + (char) ('A' + i)
                );
            }

            /*
             * 5. PREPARAR CUATRO EMISORES
             *
             * Cada jugador originará un mensaje.
             * Los cuatro iniciarán concurrentemente.
             */
            List<Future<?>> tareas = new ArrayList<>();

            for (int i = 0; i < TOTAL_JUGADORES; i++) {

                final int emisor = i;

                Future<?> tarea = ejecutor.submit(() -> {

                    inicioSimultaneo.await();

                    MensajePrueba mensaje =
                            new MensajePrueba(
                                    1001 + emisor,
                                    "Accion de prueba del jugador "
                                            + (char) ('A' + emisor),
                                    1
                            );

                    distribuirMensaje(
                            jugadores.get(emisor),
                            puertos,
                            mensaje,
                            (char) ('A' + emisor)
                    );

                    return null;
                });

                tareas.add(tarea);
            }

            /*
             * 6. COMENZAR LOS BROADCASTS
             */
            System.out.println(
                    "[TEST] Iniciando broadcast concurrente..."
            );

            inicioSimultaneo.countDown();

            /*
             * 7. ESPERAR QUE TERMINEN LOS ENVÍOS
             */
            for (Future<?> tarea : tareas) {
                tarea.get(10, TimeUnit.SECONDS);
            }

            /*
             * 8. ESPERAR LAS 16 RECEPCIONES
             */
            assertTrue(
                    recepciones.await(
                            10, TimeUnit.SECONDS
                    ),
                    "No llegaron todos los mensajes. " +
                            "Pendientes: " + recepciones.getCount()
            );

            /*
             * 9. VALIDAR CADA PARTICIPANTE
             *
             * Cada jugador debe recibir exactamente
             * los cuatro mensajes: A, B, C y D.
             */
            for (int i = 0; i < TOTAL_JUGADORES; i++) {

                List<MensajePrueba> mensajes =
                        recibidos.get(i);

                assertEquals(
                        TOTAL_JUGADORES,
                        mensajes.size(),
                        "Cantidad incorrecta de mensajes " +
                                "para el jugador "
                                + (char) ('A' + i)
                );

                Set<Integer> ids = new HashSet<>();

                for (MensajePrueba mensaje : mensajes) {

                    assertTrue(
                            ids.add(mensaje.getId()),
                            "Mensaje duplicado en jugador "
                                    + (char) ('A' + i)
                    );

                    int emisorEsperado =
                            mensaje.getId() - 1001;

                    assertTrue(
                            emisorEsperado >= 0
                                    && emisorEsperado < TOTAL_JUGADORES,
                            "ID de mensaje desconocido"
                    );

                    assertEquals(
                            "Accion de prueba del jugador "
                                    + (char) ('A' + emisorEsperado),
                            mensaje.getContenido()
                    );

                    assertEquals(
                            1,
                            mensaje.getNumeroSecuencia()
                    );
                }

                for (int id = 1001;
                     id < 1001 + TOTAL_JUGADORES;
                     id++) {

                    assertTrue(
                            ids.contains(id),
                            "El jugador "
                                    + (char) ('A' + i)
                                    + " no recibió el mensaje " + id
                    );
                }

                /*
                 * Verificar explícitamente que el
                 * originador recibió su propio mensaje.
                 */
                assertTrue(
                        ids.contains(1001 + i),
                        "El jugador no recibió su propio broadcast"
                );

                System.out.printf(
                        "[TEST] Jugador %c: 4 mensajes correctos, " +
                                "incluido el propio%n",
                        (char) ('A' + i)
                );
            }

            System.out.println(
                    "[TEST] BROADCAST CUATRO JUGADORES: CORRECTO"
            );

            System.out.println(
                    "[TEST] 16 entregas recibidas e íntegras."
            );

        } finally {

            /*
             * 10. LIBERAR RECURSOS
             */
            inicioSimultaneo.countDown();

            for (ComponentesEnsamblados<MensajePrueba> jugador
                    : jugadores) {

                jugador.servidor().detener();
            }

            ejecutor.shutdownNow();
        }
    }
}
