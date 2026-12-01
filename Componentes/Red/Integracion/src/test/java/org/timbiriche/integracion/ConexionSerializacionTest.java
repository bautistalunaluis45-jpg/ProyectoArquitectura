
package org.timbiriche.integracion;

import contratos.IDispatcher;
import contratos.IReceptorExterno;
import entrada.Receptor;
import entrada.ServidorTCP;
import salida.DispatcherFactory;

import org.codedesc.CodeDescFactory;
import org.codedesc.contratos.IDeserializador;
import org.codedesc.contratos.ISerializador;

import org.junit.jupiter.api.Test;

import java.net.ServerSocket;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class ConexionSerializacionTest {

    @Test
    void enviarObjetoSerializadoPorTCP() throws Exception {

        // 1. Preparar el objeto que queremos transmitir.
        String mensajeOriginal =
                "Saludos desde ProyectoTimbiriche_ArquiSoft";

        // 2. Obtener los contratos de Code_Desc.
        ISerializador<String> serializador =
                CodeDescFactory.crearSerializador();

        IDeserializador<String> deserializador =
                CodeDescFactory.crearDeserializador(String.class);

        // 3. Preparar la sincronización de la prueba.
        CountDownLatch recepcion = new CountDownLatch(1);

        AtomicReference<String> mensajeRecibido =
                new AtomicReference<>();

        AtomicReference<Throwable> errorRecepcion =
                new AtomicReference<>();

        // 4. Implementar el consumidor externo de bytes.
        IReceptorExterno consumidor = bytes -> {
            try {
                String mensaje =
                        deserializador.bytesAObjeto(bytes);

                mensajeRecibido.set(mensaje);

            } catch (Throwable e) {
                errorRecepcion.set(e);

            } finally {
                recepcion.countDown();
            }
        };

        // 5. Obtener un puerto disponible para la prueba.
        int puerto;

        try (ServerSocket temporal = new ServerSocket(0)) {
            puerto = temporal.getLocalPort();
        }

        // 6. Crear y configurar el mecanismo de entrada.
        ServidorTCP servidor = new ServidorTCP(puerto);

        Receptor receptor = new Receptor(consumidor);

        servidor.addObserver(receptor);

        try {
            // 7. Iniciar el servidor TCP.
            servidor.iniciar();

            assertTrue(
                    servidor.esperarInicio(5, TimeUnit.SECONDS),
                    "El servidor TCP no inició dentro del tiempo esperado."
            );

            // 8. Obtener el mecanismo de salida.
            IDispatcher dispatcher =
                    DispatcherFactory.crearDispatcher();

            // 9. Serializar el objeto original.
            byte[] datos =
                    serializador.objetoABytes(mensajeOriginal);

            // 10. Enviar los bytes al servidor.
            dispatcher.dispatch("127.0.0.1", puerto, datos);

            // 11. Esperar la recepción (máximo 5 segundos).
            boolean recibido =
                    recepcion.await(5, TimeUnit.SECONDS);

            assertTrue(recibido,
                    "El receptor no recibió los datos a tiempo.");

            // 12. Verificar que no hubo errores al deserializar.
            assertNull(errorRecepcion.get(),
                    "Ocurrió un error durante la deserialización.");

            // 13. Comprobar que el objeto se recuperó correctamente.
            assertEquals(mensajeOriginal, mensajeRecibido.get(),
                    "El mensaje recibido no coincide con el original.");

        } finally {
            // 14. Liberar los recursos del servidor.
            servidor.detener();
        }
    }

    @Test
    void enviarObjetoConMultiplesAtributosPorTCP()
            throws Exception {

        // 1. Crear el objeto original.
        MensajePrueba original = new MensajePrueba(
                101,
                "Saludos desde Timbiriche",
                1
        );

        // 2. Obtener los servicios de serialización.
        ISerializador<MensajePrueba> serializador =
                CodeDescFactory.crearSerializador();

        IDeserializador<MensajePrueba> deserializador =
                CodeDescFactory.crearDeserializador(
                        MensajePrueba.class
                );

        // 3. Preparar la recepción.
        CountDownLatch recepcion = new CountDownLatch(1);

        AtomicReference<MensajePrueba> objetoRecibido =
                new AtomicReference<>();

        AtomicReference<Throwable> errorRecepcion =
                new AtomicReference<>();

        IReceptorExterno consumidor = bytes -> {
            try {
                MensajePrueba objeto =
                        deserializador.bytesAObjeto(bytes);

                objetoRecibido.set(objeto);

            } catch (Throwable e) {
                errorRecepcion.set(e);

            } finally {
                recepcion.countDown();
            }
        };

        // 4. Obtener un puerto disponible.
        int puerto;

        try (ServerSocket temporal = new ServerSocket(0)) {
            puerto = temporal.getLocalPort();
        }

        // 5. Configurar el servidor y su receptor.
        ServidorTCP servidor = new ServidorTCP(puerto);
        servidor.addObserver(new Receptor(consumidor));

        try {
            servidor.iniciar();

            assertTrue(
                    servidor.esperarInicio(5, TimeUnit.SECONDS),
                    "El servidor TCP no inició dentro del tiempo esperado."
            );


            // 6. Preparar y transmitir el objeto.
            IDispatcher dispatcher =
                    DispatcherFactory.crearDispatcher();

            byte[] datos =
                    serializador.objetoABytes(original);

            dispatcher.dispatch("127.0.0.1", puerto, datos);

            // 7. Esperar la recepción.
            boolean recibido =
                    recepcion.await(5, TimeUnit.SECONDS);

            assertTrue(recibido,
                    "No se recibió el objeto a tiempo.");

            assertNull(errorRecepcion.get(),
                    "Ocurrió un error al deserializar.");

            // 8. Comprobar los atributos recuperados.
            MensajePrueba recuperado = objetoRecibido.get();

            assertNotNull(recuperado,
                    "El objeto recuperado es nulo.");

            assertEquals(original.getId(),
                    recuperado.getId());

            assertEquals(original.getContenido(),
                    recuperado.getContenido());

            assertEquals(original.getNumeroSecuencia(),
                    recuperado.getNumeroSecuencia());

        } finally {
            servidor.detener();
        }
    }

    @Test
    void recibirTresObjetosConsecutivosPorTCP()
            throws Exception {

        // 1. Preparar los tres mensajes.
        MensajePrueba[] originales = {
                new MensajePrueba(101, "Primer mensaje", 1),
                new MensajePrueba(102, "Segundo mensaje", 2),
                new MensajePrueba(103, "Tercer mensaje", 3)
        };

        // 2. Obtener los servicios de Code_Desc.
        ISerializador<MensajePrueba> serializador =
                CodeDescFactory.crearSerializador();

        IDeserializador<MensajePrueba> deserializador =
                CodeDescFactory.crearDeserializador(
                        MensajePrueba.class
                );

        // 3. Preparar la recepción de tres objetos.
        CountDownLatch recepciones = new CountDownLatch(3);

        java.util.List<MensajePrueba> recibidos =
                new java.util.concurrent.CopyOnWriteArrayList<>();

        AtomicReference<Throwable> errorRecepcion =
                new AtomicReference<>();

        // 4. Consumidor externo de bytes.
        IReceptorExterno consumidor = bytes -> {
            try {
                MensajePrueba mensaje =
                        deserializador.bytesAObjeto(bytes);

                recibidos.add(mensaje);

            } catch (Throwable e) {
                errorRecepcion.compareAndSet(null, e);

            } finally {
                recepciones.countDown();
            }
        };

        // 5. Seleccionar un puerto disponible.
        int puerto;

        try (ServerSocket temporal = new ServerSocket(0)) {
            puerto = temporal.getLocalPort();
        }

        // 6. Configurar un único servidor.
        ServidorTCP servidor = new ServidorTCP(puerto);
        servidor.addObserver(new Receptor(consumidor));

        try {
            servidor.iniciar();

            assertTrue(
                    servidor.esperarInicio(5, TimeUnit.SECONDS),
                    "El servidor TCP no inició a tiempo."
            );

            // 7. Crear un único Dispatcher.
            IDispatcher dispatcher =
                    DispatcherFactory.crearDispatcher();

            // 8. Transmitir los tres mensajes.
            for (MensajePrueba mensaje : originales) {

                byte[] datos =
                        serializador.objetoABytes(mensaje);

                dispatcher.dispatch(
                        "127.0.0.1",
                        puerto,
                        datos
                );
            }

            // 9. Esperar las tres recepciones.
            boolean completadas =
                    recepciones.await(5, TimeUnit.SECONDS);

            assertTrue(completadas,
                    "No se recibieron los tres mensajes.");

            assertNull(errorRecepcion.get(),
                    "Ocurrió un error durante la recepción.");

            assertEquals(3, recibidos.size(),
                    "La cantidad de mensajes recibidos es incorrecta.");

            // 10. Comprobar datos y orden.
            for (int i = 0; i < originales.length; i++) {

                MensajePrueba original = originales[i];
                MensajePrueba recuperado = recibidos.get(i);

                assertEquals(original.getId(),
                        recuperado.getId());

                assertEquals(original.getContenido(),
                        recuperado.getContenido());

                assertEquals(original.getNumeroSecuencia(),
                        recuperado.getNumeroSecuencia());
            }

        } finally {
            servidor.detener();
        }
    }

}
