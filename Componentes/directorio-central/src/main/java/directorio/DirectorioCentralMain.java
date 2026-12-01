package directorio;

import directorio.contratos.IDirectorioCentral;
import directorio.modelo.DireccionFisica;
import directorio.servicio.ConfiguracionDirectorioCentral;
import directorio.servicio.DirectorioCentralFactory;

/**
 * Lanza el Directorio Central. Uso:
 *   java -cp target/classes directorio.DirectorioCentralMain [ip] [puerto] [nombre] [timeoutAlive] [intervaloRevision]
 * Por omisión: 127.0.0.1 5000 DirectorioCentral 15 5
 */
public class DirectorioCentralMain {
    public static void main(String[] a) throws Exception {
        String ip = a.length > 0 ? a[0] : "127.0.0.1";
        int puerto = a.length > 1 ? Integer.parseInt(a[1]) : 5000;
        String nombre = a.length > 2 ? a[2] : "DirectorioCentral";
        int timeout = a.length > 3 ? Integer.parseInt(a[3]) : 15;
        int revision = a.length > 4 ? Integer.parseInt(a[4]) : 5;

        IDirectorioCentral dir = DirectorioCentralFactory.crearDirectorioCentral(
                new ConfiguracionDirectorioCentral(nombre, new DireccionFisica(ip, puerto), timeout, revision));
        Runtime.getRuntime().addShutdownHook(new Thread(dir::detener));
        dir.iniciar();
        System.out.println("Directorio Central escuchando en " + ip + ":" + puerto + " (Ctrl+C para detener)");
        Thread.currentThread().join();
    }
}
