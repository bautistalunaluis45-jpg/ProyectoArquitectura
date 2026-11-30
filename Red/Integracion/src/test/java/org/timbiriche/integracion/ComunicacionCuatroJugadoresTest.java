
package org.timbiriche.integracion;

import org.junit.jupiter.api.Test;
import org.timbiriche.ensamblador.ComponentesEnsamblados;
import org.timbiriche.ensamblador.EnsambladorGlobal;

import java.net.ServerSocket;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class ComunicacionCuatroJugadoresTest {

    private static final int JUGADORES = 4;
    private static final int RONDAS = 10;
    private static final int MENSAJES_ESPERADOS =
            JUGADORES * (JUGADORES - 1) * RONDAS;

    /*
     * Obtiene un puerto TCP disponible para cada jugador.
     */
    private int obtenerPuertoDisponible() throws Exception {
        try (ServerSocket temporal = new ServerSocket(0)) {
            return temporal.getLocalPort();
        }
    }

    /*
     * Ejecuta el recorrido completo de salida:
     * objeto -> serializador -> bytes -> dispatcher -> TCP.
     */
    private void enviarMensaje(
            ComponentesEnsamblados<MensajePrueba> origen,
            int puertoDestino,
            MensajePrueba mensaje) {

        byte[] bytes = origen.serializador()
                .objetoABytes(mensaje);

        System.out.printf(
                "[SERIALIZAR] Mensaje %d -> %d bytes%n",
                mensaje.getId(), bytes.length
        );

        origen.dispatcher().dispatch(
                "127.0.0.1",
                puertoDestino,
                bytes
        );

        System.out.printf(
                "[ENVIO TCP] Mensaje %d hacia puerto %d%n",
                mensaje.getId(), puertoDestino
        );
    }

    @Test
    void cuatroJugadoresIntercambian120Mensajes()
            throws Exception {

        /*
         * 1. OBTENER CUATRO PUERTOS DISTINTOS
         */
        Set<Integer> puertosReservados = new HashSet<>();
        List<Integer> puertos = new ArrayList<>();

        while (puertos.size() < JUGADORES) {
            int puerto = obtenerPuertoDisponible();

            if (puertosReservados.add(puerto)) {
                puertos.add(puerto);
            }
        }

        /*
         * 2. PREPARAR RECEPCIONES
         *
         * Cada jugador tendrá su propia colección
         * de mensajes recibidos.
         */
        List<List<MensajePrueba>> recibidos = new ArrayList<>();

        for (int i = 0; i < JUGADORES; i++) {
            recibidos.add(new CopyOnWriteArrayList<>());
        }

        CountDownLatch recepciones =
                new CountDownLatch(MENSAJES_ESPERADOS);

        /*
         * 3. ENSAMBLAR LOS CUATRO JUGADORES
         *
         * Cada ensamblaje crea su servidor TCP,
         * dispatcher, serializador y deserializador.
         */
        List<ComponentesEnsamblados<MensajePrueba>> jugadores =
                new ArrayList<>();

        for (int i = 0; i < JUGADORES; i++) {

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
                                                "Jugador %c recibió ID=%d, " +
                                                "contenido=%s, secuencia=%d%n",
                                        'A' + indiceJugador,
                                        mensaje.getId(),
                                        mensaje.getContenido(),
                                        mensaje.getNumeroSecuencia()
                                );

                                recepciones.countDown();
                            }
                    );

            jugadores.add(jugador);
        }

        /*
         * 4. PREPARAR ENVÍOS CONCURRENTES
         */
        ExecutorService ejecutor =
                Executors.newFixedThreadPool(JUGADORES);

        CountDownLatch inicioSimultaneo =
                new CountDownLatch(1);

        /*
         * Guardaremos los mensajes originales
         * para comprobar su integridad.
         */
        Map<Integer, MensajePrueba> originales =
                new ConcurrentHashMap<>();

        try {

            /*
             * 5. INICIAR LOS CUATRO SERVIDORES
             */
            for (int i = 0; i < JUGADORES; i++) {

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
             * 6. CREAR UNA TAREA POR JUGADOR
             *
             * Cada tarea envía 10 mensajes a
             * cada uno de los otros tres jugadores.
             */
            List<Future<?>> tareas = new ArrayList<>();

            for (int i = 0; i < JUGADORES; i++) {

                final int emisor = i;

                Future<?> tarea = ejecutor.submit(() -> {

                    inicioSimultaneo.await();

                    for (int ronda = 1;
                         ronda <= RONDAS;
                         ronda++) {

                        for (int destino = 0;
                             destino < JUGADORES;
                             destino++) {

                            if (destino == emisor) {
                                continue;
                            }

                            /*
                             * ID único para identificar
                             * emisor, destino y ronda.
                             */
                            int id =
                                    (emisor + 1) * 10000
                                            + (destino + 1) * 100
                                            + ronda;

                            String contenido =
                                    "Jugador "
                                            + (char) ('A' + emisor)
                                            + " envia a jugador "
                                            + (char) ('A' + destino)
                                            + " - ronda " + ronda;

                            MensajePrueba mensaje =
                                    new MensajePrueba(
                                            id,
                                            contenido,
                                            ronda
                                    );

                            originales.put(id, mensaje);

                            enviarMensaje(
                                    jugadores.get(emisor),
                                    puertos.get(destino),
                                    mensaje
                            );
                        }
                    }

                    return null;
                });

                tareas.add(tarea);
            }

            /*
             * 7. LIBERAR LOS CUATRO EMISORES
             */
            System.out.println(
                    "[TEST] Iniciando tráfico concurrente..."
            );

            inicioSimultaneo.countDown();

            /*
             * 8. ESPERAR FINALIZACIÓN DE ENVÍOS
             */
            for (Future<?> tarea : tareas) {
                tarea.get(20, TimeUnit.SECONDS);
            }

            /*
             * 9. ESPERAR RECEPCIÓN DE 120 MENSAJES
             */
            assertTrue(
                    recepciones.await(
                            20, TimeUnit.SECONDS
                    ),
                    "No llegaron todos los mensajes. " +
                            "Pendientes: " + recepciones.getCount()
            );

            /*
             * 10. VALIDAR RECEPCIONES E INTEGRIDAD
             */
            Set<Integer> idsRecibidos = new HashSet<>();

            for (int i = 0; i < JUGADORES; i++) {

                List<MensajePrueba> mensajes =
                        recibidos.get(i);

                assertEquals(
                        (JUGADORES - 1) * RONDAS,
                        mensajes.size(),
                        "Cantidad incorrecta para jugador "
                                + (char) ('A' + i)
                );

                for (MensajePrueba recibido : mensajes) {

                    assertTrue(
                            idsRecibidos.add(recibido.getId()),
                            "Mensaje duplicado: "
                                    + recibido.getId()
                    );

                    MensajePrueba original =
                            originales.get(recibido.getId());

                    assertNotNull(
                            original,
                            "Mensaje desconocido: "
                                    + recibido.getId()
                    );

                    assertEquals(
                            original.getContenido(),
                            recibido.getContenido()
                    );

                    assertEquals(
                            original.getNumeroSecuencia(),
                            recibido.getNumeroSecuencia()
                    );

                    /*
                     * Verificar que el mensaje
                     * llegó al destinatario correcto.
                     */
                    int destinoEsperado =
                            (recibido.getId() / 100) % 100;

                    assertEquals(
                            i + 1,
                            destinoEsperado,
                            "Destinatario incorrecto"
                    );
                }

                System.out.printf(
                        "[TEST] Jugador %c recibió %d mensajes%n",
                        'A' + i,
                        mensajes.size()
                );
            }

            assertEquals(
                    MENSAJES_ESPERADOS,
                    idsRecibidos.size()
            );

            System.out.println(
                    "[TEST] Cuatro jugadores: CORRECTO"
            );

            System.out.println(
                    "[TEST] 120 mensajes recibidos e íntegros."
            );

        } finally {

            /*
             * 11. LIBERAR RECURSOS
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
