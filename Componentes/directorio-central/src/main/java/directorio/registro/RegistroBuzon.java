package directorio.registro;

import java.util.Objects;
import directorio.modelo.EntradaDirectorio;

/** Buzón activo: su EntradaDirectorio y la hora (ms) de recepción del último ALIVE. Inmutable. */
public final class RegistroBuzon {
    private final EntradaDirectorio entrada;
    private final long ultimoAlive;

    public RegistroBuzon(EntradaDirectorio entrada, long ultimoAlive) {
        this.entrada = Objects.requireNonNull(entrada);
        this.ultimoAlive = ultimoAlive;
    }

    public EntradaDirectorio getEntrada() { return entrada; }
    public long getUltimoAlive() { return ultimoAlive; }
    public RegistroBuzon conAlive(long ahora) { return new RegistroBuzon(entrada, ahora); }
}
