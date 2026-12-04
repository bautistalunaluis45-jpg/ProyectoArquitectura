package directorio;

import directorio.contratos.IDirectorioCentral;
import directorio.servicio.ConfiguracionDirectorioCentral;
import directorio.servicio.DirectorioCentralFactory;

/**
 * Lanza el Directorio Central. Uso:
 *   java -cp target/classes directorio.DirectorioCentralMain [archivo.config]
 * Por omisión: config/directorio.config (IP y puerto donde escucha; ver ConfiguracionDirectorioCentral.leer).
 */
public class DirectorioCentralMain {
    public static void main(String[] a) throws Exception {
        ConfiguracionDirectorioCentral config =
                ConfiguracionDirectorioCentral.leer(a.length > 0 ? a[0] : "config/directorio.config");

        IDirectorioCentral dir = DirectorioCentralFactory.crearDirectorioCentral(config);
        Runtime.getRuntime().addShutdownHook(new Thread(dir::detener));
        dir.iniciar();
        System.out.println("Directorio Central escuchando en " + config.getDireccionLocal().getIp() + ":"
                + config.getDireccionLocal().getPuerto() + " (Ctrl+C para detener)");
        Thread.currentThread().join();
    }
}
