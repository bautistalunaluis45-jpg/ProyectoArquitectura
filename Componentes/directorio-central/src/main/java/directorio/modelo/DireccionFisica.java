package directorio.modelo;

import java.util.Objects;

/** Dirección física de un jugador: ip y puerto TCP. Inmutable. */
public final class DireccionFisica {
    private final String ip;
    private final int puerto;

    public DireccionFisica(String ip, int puerto) {
        if (ip == null || ip.isBlank()) throw new IllegalArgumentException("ip vacía");
        if (puerto < 1 || puerto > 65535) throw new IllegalArgumentException("puerto inválido: " + puerto);
        this.ip = ip;
        this.puerto = puerto;
    }

    public String getIp() { return ip; }
    public int getPuerto() { return puerto; }

    @Override public boolean equals(Object o) {
        return o instanceof DireccionFisica d && d.puerto == puerto && d.ip.equals(ip);
    }
    @Override public int hashCode() { return Objects.hash(ip, puerto); }
    @Override public String toString() { return ip + ":" + puerto; }
}
