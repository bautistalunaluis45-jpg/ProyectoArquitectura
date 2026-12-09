package ModeloPresentacion;

/**
 * Datos del jugador local que la Partida no conoce: su nombre, el esquema de colores que eligió
 * y si ya se confirmó su registro. Solo ModeloRegistro la modifica; los demás modelos solo la leen.
 *
 * @author luisb
 */
public class Session implements SessionConsulta {

    private String jugadorLocal;
    private EsquemaColores colores;
    /** false mientras se espera la respuesta del registro; true cuando se aceptó. */
    private boolean confirmed;

    public Session(String jugadorLocal, EsquemaColores colores) {
        this.jugadorLocal = jugadorLocal;
        this.colores = colores;
    }

    public void setJugadorLocal(String jugadorLocal) {
        this.jugadorLocal = jugadorLocal;
    }

    public void setColores(EsquemaColores colores) {
        this.colores = colores;
    }

    public boolean isConfirmed() {
        return confirmed;
    }

    public void setConfirmed(boolean confirmed) {
        this.confirmed = confirmed;
    }

    /** Hay un registro enviado que todavía no tiene respuesta. */
    public boolean registroPendiente() {
        return jugadorLocal != null && !confirmed;
    }

    /** Borra los datos de la sesión. */
    public void limpiar() {
        jugadorLocal = null;
        colores = null;
        confirmed = false;
    }

    @Override
    public String getJugadorLocal() {
        return jugadorLocal;
    }

    @Override
    public EsquemaColores getColores() {
        return colores;
    }
}
