package juego;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import mensajeria.contratos.IMensajeria;
import mensajeria.modelo.DireccionFisica;
import mensajeria.servicio.ConfiguracionMensajeria;
import mensajeria.servicio.MensajeriaFactory;

/**
 * Nodo de consola para probar. Uso:
 *   java -cp target/classes juego.NodoDemo <nombre> <ipLocal> <puertoLocal> <ipDirectorio> <puertoDirectorio> [intervaloAlive]
 * Comandos: enviar <destinatario> <json> | salir
 */
public class NodoDemo {
    public static void main(String[] a) throws Exception {
        if (a.length < 5) {
            System.err.println("Uso: NodoDemo <nombre> <ipLocal> <puertoLocal> <ipDirectorio> <puertoDirectorio> [intervaloAlive]");
            return;
        }
        int intervalo = a.length > 5 ? Integer.parseInt(a[5]) : 5;
        ConfiguracionMensajeria cfg = new ConfiguracionMensajeria(a[0],
                new DireccionFisica(a[1], Integer.parseInt(a[2])),
                new DireccionFisica(a[3], Integer.parseInt(a[4])), intervalo);
        IMensajeria msj = MensajeriaFactory.crearMensajeria(cfg);
        ClienteMensajeria cliente = new ClienteMensajeria(msj);
        msj.iniciar();
        msj.activarBuzon();
        System.out.println("Nodo '" + a[0] + "' activo. Comandos: enviar <destinatario> <json> | salir");
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
        String linea;
        while ((linea = in.readLine()) != null) {
            linea = linea.trim();
            if (linea.equals("salir")) break;
            if (linea.startsWith("enviar ")) {
                String[] p = linea.split("\\s+", 3);
                if (p.length < 3) { System.out.println("Uso: enviar <destinatario> <json>"); continue; }
                try { cliente.enviar(p[1], p[2]); }
                catch (IllegalArgumentException e) { System.out.println("Error: " + e.getMessage()); }
            }
        }
        msj.detener();
    }
}
