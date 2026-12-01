package mensajeria.modelo;

import java.util.Objects;

/** Entrada del directorio: nombre del jugador + su dirección física. Inmutable. */
public final class EntradaDirectorio {
    private final String nombreJugador;
    private final DireccionFisica direccion;

    public EntradaDirectorio(String nombreJugador, DireccionFisica direccion) {
        if (nombreJugador == null || nombreJugador.isBlank()) throw new IllegalArgumentException("nombre vacío");
        this.nombreJugador = nombreJugador;
        this.direccion = Objects.requireNonNull(direccion, "direccion");
    }

    public String getNombreJugador() { return nombreJugador; }
    public DireccionFisica getDireccion() { return direccion; }

    @Override public boolean equals(Object o) {
        return o instanceof EntradaDirectorio e && e.nombreJugador.equals(nombreJugador) && e.direccion.equals(direccion);
    }
    @Override public int hashCode() { return Objects.hash(nombreJugador, direccion); }
    @Override public String toString() { return nombreJugador + "@" + direccion; }
}
