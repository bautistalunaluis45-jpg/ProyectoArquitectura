package directorio.registro;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import directorio.contratos.IRegistroBuzones;
import directorio.modelo.EntradaDirectorio;

/** Registro global de buzones activos (thread-safe). Fuente de verdad de las réplicas de Mensajería. */
public class RegistroBuzones implements IRegistroBuzones {
    private final Map<String, RegistroBuzon> entradas = new ConcurrentHashMap<>();

    @Override public void registrar(EntradaDirectorio entrada) {
        entradas.put(entrada.getNombreJugador(), new RegistroBuzon(entrada, System.currentTimeMillis()));
    }

    @Override public EntradaDirectorio desactivar(String nombreJugador) {
        RegistroBuzon r = nombreJugador == null ? null : entradas.remove(nombreJugador);
        return r == null ? null : r.getEntrada();
    }

    @Override public void registrarAlive(String nombreJugador) {
        if (nombreJugador == null) return;
        long ahora = System.currentTimeMillis();
        entradas.computeIfPresent(nombreJugador, (k, r) -> r.conAlive(ahora));
    }

    @Override public boolean existe(String nombreJugador) {
        return nombreJugador != null && entradas.containsKey(nombreJugador);
    }

    @Override public List<EntradaDirectorio> obtenerEntradas() {
        List<EntradaDirectorio> lista = new ArrayList<>();
        for (RegistroBuzon r : entradas.values()) lista.add(r.getEntrada());
        return lista;
    }

    @Override public List<EntradaDirectorio> removerExpirados(int timeoutSegundos) {
        long limite = System.currentTimeMillis() - timeoutSegundos * 1000L;
        List<EntradaDirectorio> expirados = new ArrayList<>();
        for (Map.Entry<String, RegistroBuzon> e : entradas.entrySet()) {
            RegistroBuzon r = e.getValue();
            // remove(k, v): si un ALIVE reemplazó el valor entre medias, no se elimina
            if (r.getUltimoAlive() < limite && entradas.remove(e.getKey(), r)) expirados.add(r.getEntrada());
        }
        return expirados;
    }
}
