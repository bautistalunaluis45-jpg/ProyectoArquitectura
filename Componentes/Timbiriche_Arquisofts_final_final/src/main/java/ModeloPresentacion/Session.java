package ModeloPresentacion;

/**
 * Contexto de UN jugador que el dominio no conoce: quién es, qué esquema de colores eligió y si
 * el dominio ya confirmó su registro. Lo escribe ModeloRegistro (alta y baja); el resto de los
 * modelos solo lo consulta.
 *
 * @author luisb
 */
public class Session implements SessionConsulta {

    private String jugadorLocal;
    private EsquemaColores colores;
    /** false mientras la solicitud de registro espera respuesta; true cuando el dominio la aceptó. */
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

    /** Hay una solicitud de registro sin respuesta. */
    public boolean registroPendiente() {
        return jugadorLocal != null && !confirmed;
    }

    /** Vacía la sesión: no registrado. */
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
