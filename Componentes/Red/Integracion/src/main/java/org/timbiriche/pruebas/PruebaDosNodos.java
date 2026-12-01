
package org.timbiriche.pruebas;

import org.timbiriche.ensamblador.ComponentesEnsamblados;
import org.timbiriche.ensamblador.EnsambladorGlobal;

import java.util.Scanner;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Demostración de comunicación TCP entre dos nodos.
 *
 * Captura datos básicos, genera un texto JSON
 * y lo transmite utilizando los componentes existentes.
 *
 * No implementa eventos ni mensajería del juego.
 */
public final class PruebaDosNodos {

    private static final String HOST_DESTINO = "127.0.0.1";
    private static final int PUERTO_A = 5000;
    private static final int PUERTO_B = 5001;

    private static final Object BLOQUEO_CONSOLA = new Object();

    private PruebaDosNodos() {
    }

    public static void main(String[] args)
            throws InterruptedException {

        if (args.length != 1) {
            mostrarUso();
            return;
        }

        String nodo = args[0].trim().toUpperCase();

        int puertoLocal;
        int puertoDestino;

        switch (nodo) {
            case "A" -> {
                puertoLocal = PUERTO_A;
                puertoDestino = PUERTO_B;
            }
            case "B" -> {
                puertoLocal = PUERTO_B;
                puertoDestino = PUERTO_A;
            }
            default -> {
                mostrarUso();
                return;
            }
        }

        /*
         * Conserva el texto del campo que el usuario
         * debe capturar en cada momento.
         */
        AtomicReference<String> indicadorActual =
                new AtomicReference<>("");

        // Ensamblar los componentes existentes.
        ComponentesEnsamblados<String> componentes =
                EnsambladorGlobal.ensamblar(
                        puertoLocal,
                        String.class,
                        mensaje -> {
                            synchronized (BLOQUEO_CONSOLA) {
                                System.out.println();
                                System.out.println();
                                System.out.println(
                                        "========== JSON RECIBIDO ==========");
                                System.out.println(mensaje);
                                System.out.println(
                                        "===================================");

                                // Volver a mostrar el campo pendiente.
                                String indicador = indicadorActual.get();

                                if (!indicador.isEmpty()) {
                                    System.out.print(indicador);
                                    System.out.flush();
                                }
                            }
                        }
                );

        componentes.servidor().iniciar();

        if (!componentes.servidor()
                .esperarInicio(5, TimeUnit.SECONDS)) {

            System.err.println(
                    "No se pudo confirmar el inicio del servidor.");
            componentes.servidor().detener();
            return;
        }

        System.out.println();
        System.out.println("====================================");
        System.out.println(" DEMOSTRACIÓN DEL COMPONENTE TCP");
        System.out.println(" Nodo " + nodo);
        System.out.println("====================================");
        System.out.println("Servidor preparado.");
        System.out.println("Capture los datos solicitados.");
        System.out.println("Escriba 'salir' en Nombre para terminar.");

        try (Scanner scanner = new Scanner(System.in)) {

            while (true) {

                System.out.println();
                System.out.println("-------- NUEVO MENSAJE --------");

                String nombre = leerCampo(
                        scanner,
                        indicadorActual,
                        "Nombre del jugador (o 'salir'): "
                );

                if (nombre.equalsIgnoreCase("salir")) {
                    break;
                }

                String asignatura = leerCampo(
                        scanner,
                        indicadorActual,
                        "Asignatura: "
                );

                String mensaje = leerCampo(
                        scanner,
                        indicadorActual,
                        "Mensaje: "
                );

                // Evitar mensajes con campos vacíos.
                if (nombre.isBlank()
                        || asignatura.isBlank()
                        || mensaje.isBlank()) {

                    System.out.println();
                    System.out.println(
                            "[AVISO] Todos los campos son obligatorios.");
                    System.out.println(
                            "Capture nuevamente los datos.");
                    continue;
                }

                // Construir JSON de prueba.
                String json = construirJson(
                        nombre,
                        asignatura,
                        mensaje
                );

                System.out.println();
                System.out.println("JSON generado:");
                System.out.println(json);

                // Serialización mediante Code_Desc.
                byte[] bytes = componentes.serializador()
                        .objetoABytes(json);

                // Envío mediante ComponenteConexion.
                componentes.dispatcher().dispatch(
                        HOST_DESTINO,
                        puertoDestino,
                        bytes
                );

                System.out.println(
                        "[INFO] Solicitud de envío procesada.");
            }

        } finally {
            indicadorActual.set("");
            componentes.servidor().detener();
            System.out.println("Nodo finalizado.");
        }
    }

    /**
     * Captura un campo y registra su indicador
     * para poder mostrarlo nuevamente si llega
     * un mensaje de otro nodo.
     */
    private static String leerCampo(
            Scanner scanner,
            AtomicReference<String> indicadorActual,
            String indicador) {

        synchronized (BLOQUEO_CONSOLA) {
            indicadorActual.set(indicador);
            System.out.print(indicador);
            System.out.flush();
        }

        String valor = scanner.nextLine();

        synchronized (BLOQUEO_CONSOLA) {
            indicadorActual.set("");
        }

        return valor;
    }

    /**
     * Construye un JSON básico usando los datos
     * capturados.
     */
    private static String construirJson(
            String nombre,
            String asignatura,
            String mensaje) {

        return "{\n"
                + "  \"nombre\": \"" + escaparJson(nombre) + "\",\n"
                + "  \"asignatura\": \""
                + escaparJson(asignatura) + "\",\n"
                + "  \"mensaje\": \"" + escaparJson(mensaje) + "\"\n"
                + "}";
    }

    /**
     * Escapa caracteres especiales de una cadena JSON.
     */
    private static String escaparJson(String texto) {

        StringBuilder resultado = new StringBuilder();

        for (char caracter : texto.toCharArray()) {
            switch (caracter) {
                case '"' -> resultado.append("\\\"");
                case '\\' -> resultado.append("\\\\");
                case '\n' -> resultado.append("\\n");
                case '\r' -> resultado.append("\\r");
                case '\t' -> resultado.append("\\t");
                case '\b' -> resultado.append("\\b");
                case '\f' -> resultado.append("\\f");
                default -> {
                    if (caracter < 0x20) {
                        resultado.append(
                                String.format(
                                        "\\u%04x",
                                        (int) caracter
                                )
                        );
                    } else {
                        resultado.append(caracter);
                    }
                }
            }
        }

        return resultado.toString();
    }

    /**
     * Muestra los argumentos válidos.
     */
    private static void mostrarUso() {
        System.out.println(
                "Uso: PruebaDosNodos A | B");
        System.out.println(
                "A = Nodo A, puerto local 5000");
        System.out.println(
                "B = Nodo B, puerto local 5001");
    }
}