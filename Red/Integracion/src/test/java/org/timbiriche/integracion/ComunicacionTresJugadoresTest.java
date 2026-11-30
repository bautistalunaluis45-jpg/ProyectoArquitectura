
package org.timbiriche.integracion;

import org.junit.jupiter.api.Test;

import org.timbiriche.ensamblador.ComponentesEnsamblados;
import org.timbiriche.ensamblador.EnsambladorGlobal;

import java.net.ServerSocket;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Prueba de integración de tres jugadores simulados.
 *
 * Objetivo:
 * Verificar que ComponenteConexion y Code_Desc,
 * conectados mediante EnsambladorGlobal, permitan
 * intercambiar objetos Java de forma concurrente.
 *
 * Cada jugador:
 * - Tiene su propio servidor TCP.
 * - Utiliza su propio ensamblaje.
 * - Envía mensajes a los otros dos jugadores.
 * - Recibe y reconstruye dos mensajes.
 *
 * No se implementan reglas de Timbiriche.
 */
class ComunicacionTresJugadoresTest {

    /**
     * Obtiene un puerto TCP disponible.
     *
     * El sistema operativo asigna un puerto temporal.
     * Al cerrar el socket, el puerto queda disponible
     * para que ServidorTCP intente utilizarlo.
     *
     * Nota: existe una pequeña posibilidad de que otro
     * proceso ocupe el puerto antes de iniciar el servidor.
     */
    private int obtenerPuertoDisponible() throws Exception {

        try (ServerSocket temporal = new ServerSocket(0)) {
            return temporal.getLocalPort();
        }
    }

    /**
     * Serializa y transmite un mensaje utilizando
     * los componentes previamente ensamblados.
     *
     * Este método pertenece únicamente a la prueba.
     * No agrega responsabilidades al EnsambladorGlobal.
     */
    private void enviarMensaje(
            ComponentesEnsamblados<MensajePrueba> origen,
            int puertoDestino,
            MensajePrueba mensaje) {

        byte[] datos =
                origen.serializador().objetoABytes(mensaje);

        origen.dispatcher().dispatch(
                "127.0.0.1",
                puertoDestino,
                datos
        );
    }

    /**
     * Comprueba que tres jugadores puedan intercambiar
     * mensajes mediante tareas concurrentes.
     */
    @Test
    void tresJugadoresIntercambianMensajesSimultaneamente()
            throws Exception {

        /*
         * 1. RESERVAR TRES PUERTOS DIFERENTES
         */

        int puertoA = obtenerPuertoDisponible();

        int puertoB;
        do {
            puertoB = obtenerPuertoDisponible();
        } while (puertoB == puertoA);

        int puertoC;
        do {
            puertoC = obtenerPuertoDisponible();
        } while (puertoC == puertoA || puertoC == puertoB);

        // Referencias finales para utilizar dentro de las lambdas.
        final int puertoJugadorA = puertoA;
        final int puertoJugadorB = puertoB;
        final int puertoJugadorC = puertoC;

        /*
         * 2. PREPARAR LOS RECEPTORES
         *
         * Cada lista almacenará los mensajes recibidos
         * por un jugador.
         *
         * CopyOnWriteArrayList permite agregar mensajes
         * desde los hilos de recepción de forma segura.
         */

        List<MensajePrueba> recibidosA =
                new CopyOnWriteArrayList<>();

        List<MensajePrueba> recibidosB =
                new CopyOnWriteArrayList<>();

        List<MensajePrueba> recibidosC =
                new CopyOnWriteArrayList<>();

        /*
         * Esperamos dos mensajes por jugador.
         */
        CountDownLatch recepciones =
                new CountDownLatch(6);

        /*
         * 3. ENSAMBLAR LOS TRES JUGADORES
         *
         * El ensamblador configura la comunicación
         * y la deserialización de cada participante.
         */

        ComponentesEnsamblados<MensajePrueba> jugadorA =
                EnsambladorGlobal.ensamblar(
                        puertoA,
                        MensajePrueba.class,
                        mensaje -> {
                            recibidosA.add(mensaje);
                            recepciones.countDown();
                        }
                );

        ComponentesEnsamblados<MensajePrueba> jugadorB =
                EnsambladorGlobal.ensamblar(
                        puertoB,
                        MensajePrueba.class,
                        mensaje -> {
                            recibidosB.add(mensaje);
                            recepciones.countDown();
                        }
                );

        ComponentesEnsamblados<MensajePrueba> jugadorC =
                EnsambladorGlobal.ensamblar(
                        puertoC,
                        MensajePrueba.class,
                        mensaje -> {
                            recibidosC.add(mensaje);
                            recepciones.countDown();
                        }
                );

        /*
         * 4. PREPARAR LA EJECUCIÓN CONCURRENTE
         *
         * Tres tareas representarán a los jugadores.
         *
         * inicioSimultaneo permite liberar las tareas
         * después de que todos los servidores estén listos.
         */

        ExecutorService ejecutor =
                Executors.newFixedThreadPool(3);

        CountDownLatch inicioSimultaneo =
                new CountDownLatch(1);

        /*
         * 5. INICIAR LOS SERVIDORES TCP
         *
         * La prueba administra el ciclo de vida.
         * El ensamblador no inicia los servidores.
         */

        try {

            jugadorA.servidor().iniciar();
            jugadorB.servidor().iniciar();
            jugadorC.servidor().iniciar();

            assertTrue(
                    jugadorA.servidor()
                            .esperarInicio(5, TimeUnit.SECONDS),
                    "El servidor A no inició."
            );

            assertTrue(
                    jugadorB.servidor()
                            .esperarInicio(5, TimeUnit.SECONDS),
                    "El servidor B no inició."
            );

            assertTrue(
                    jugadorC.servidor()
                            .esperarInicio(5, TimeUnit.SECONDS),
                    "El servidor C no inició."
            );

            /*
             * 6. DEFINIR LOS MENSAJES
             *
             * Cada mensaje tiene un identificador único.
             * Esto permite comprobar que llegó al
             * destinatario correspondiente.
             */

            MensajePrueba mensajeAB =
                    new MensajePrueba(
                            101, "A envia mensaje a B", 1
                    );

            MensajePrueba mensajeAC =
                    new MensajePrueba(
                            102, "A envia mensaje a C", 2
                    );

            MensajePrueba mensajeBA =
                    new MensajePrueba(
                            201, "B envia mensaje a A", 1
                    );

            MensajePrueba mensajeBC =
                    new MensajePrueba(
                            202, "B envia mensaje a C", 2
                    );

            MensajePrueba mensajeCA =
                    new MensajePrueba(
                            301, "C envia mensaje a A", 1
                    );

            MensajePrueba mensajeCB =
                    new MensajePrueba(
                            302, "C envia mensaje a B", 2
                    );

            /*
             * 7. CREAR LAS TAREAS DE ENVÍO
             *
             * Cada jugador esperará la señal de inicio
             * antes de transmitir sus mensajes.
             */

            Future<?> tareaA = ejecutor.submit(() -> {

                inicioSimultaneo.await();

                enviarMensaje(jugadorA, puertoJugadorB, mensajeAB);
                enviarMensaje(jugadorA, puertoJugadorC, mensajeAC);

                return null;
            });

            // JUGADOR B: envía mensajes a A y C.
            Future<?> tareaB = ejecutor.submit(() -> {

                inicioSimultaneo.await();

                enviarMensaje(jugadorB, puertoJugadorA, mensajeBA);
                enviarMensaje(jugadorB, puertoJugadorC, mensajeBC);

                return null;
            });

            // JUGADOR C: envía mensajes a A y B.
            Future<?> tareaC = ejecutor.submit(() -> {

                inicioSimultaneo.await();

                enviarMensaje(jugadorC, puertoJugadorA, mensajeCA);
                enviarMensaje(jugadorC, puertoJugadorB, mensajeCB);

                return null;
            });

            /*
             * 8. LIBERAR LAS TRES TAREAS
             *
             * Los envíos podrán ejecutarse de manera
             * concurrente.
             */

            inicioSimultaneo.countDown();

            /*
             * 9. ESPERAR LA FINALIZACIÓN DE LOS ENVÍOS
             *
             * Future.get permite detectar excepciones
             * producidas dentro de las tareas.
             */

            tareaA.get(5, TimeUnit.SECONDS);
            tareaB.get(5, TimeUnit.SECONDS);
            tareaC.get(5, TimeUnit.SECONDS);

            /*
             * 10. ESPERAR LAS SEIS RECEPCIONES
             */

            assertTrue(
                    recepciones.await(5, TimeUnit.SECONDS),
                    "No se recibieron los seis mensajes."
            );

            /*
             * 11. VERIFICAR LA CANTIDAD RECIBIDA
             */

            assertEquals(2, recibidosA.size());
            assertEquals(2, recibidosB.size());
            assertEquals(2, recibidosC.size());

            /*
             * 12. VERIFICAR LOS DESTINATARIOS
             *
             * No exigimos un orden de llegada porque
             * las conexiones son concurrentes.
             */

            Set<Integer> idsA = new HashSet<>();
            Set<Integer> idsB = new HashSet<>();
            Set<Integer> idsC = new HashSet<>();

            for (MensajePrueba mensaje : recibidosA) {
                idsA.add(mensaje.getId());
            }

            for (MensajePrueba mensaje : recibidosB) {
                idsB.add(mensaje.getId());
            }

            for (MensajePrueba mensaje : recibidosC) {
                idsC.add(mensaje.getId());
            }

            assertEquals(
                    Set.of(201, 301),
                    idsA,
                    "El jugador A recibió mensajes incorrectos."
            );

            assertEquals(
                    Set.of(101, 302),
                    idsB,
                    "El jugador B recibió mensajes incorrectos."
            );

            assertEquals(
                    Set.of(102, 202),
                    idsC,
                    "El jugador C recibió mensajes incorrectos."
            );

            /*
             * 13. VERIFICAR LA INTEGRIDAD DE LOS OBJETOS
             *
             * Comprobamos los tres atributos de cada
             * mensaje recibido.
             */

            List<MensajePrueba> originales = List.of(
                    mensajeAB, mensajeAC,
                    mensajeBA, mensajeBC,
                    mensajeCA, mensajeCB
            );

            List<MensajePrueba> todosRecibidos =
                    new ArrayList<>();

            todosRecibidos.addAll(recibidosA);
            todosRecibidos.addAll(recibidosB);
            todosRecibidos.addAll(recibidosC);

            for (MensajePrueba recibido : todosRecibidos) {

                MensajePrueba original = originales.stream()
                        .filter(m -> m.getId() == recibido.getId())
                        .findFirst()
                        .orElseThrow();

                assertEquals(
                        original.getContenido(),
                        recibido.getContenido()
                );

                assertEquals(
                        original.getNumeroSecuencia(),
                        recibido.getNumeroSecuencia()
                );
            }

            System.out.println(
                    "[TEST] Tres jugadores: CORRECTO"
            );

            System.out.println(
                    "[TEST] Seis mensajes recibidos correctamente."
            );

        } finally {

            /*
             * 14. LIBERAR LOS RECURSOS
             *
             * Los servidores se detienen incluso
             * cuando alguna aserción falla.
             */

            inicioSimultaneo.countDown();

            jugadorA.servidor().detener();
            jugadorB.servidor().detener();
            jugadorC.servidor().detener();

            ejecutor.shutdownNow();
        }
    }
}
