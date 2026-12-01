package mensajeria.modelo;

import mensajeria.contratos.IMensajeCliente;

/**
 * Mensaje completo (sobre). Viaja como String JSON (ver {@link MensajeJson}).
 * El cliente lo ve como {@link IMensajeCliente}. Si tipo = NORMAL, accion es null.
 * contenido es el TEXTO de un JSON válido que mensajería no interpreta.
 */
public class Mensaje implements IMensajeCliente {
    public static final int VERSION_ACTUAL = 1;

    private final int version;
    private final TipoMensaje tipo;
    private final AccionAdministrativa accion;
    private String remitente;
    private String destinatario;
    private String contenido;
    private DireccionFisica direccionOrigen;
    private DireccionFisica direccionDestino;
    private final long timestamp;

    /** Constructor completo (lo usa MensajeJson al leer). */
    public Mensaje(int version, TipoMensaje tipo, AccionAdministrativa accion, String remitente,
                   String destinatario, String contenido, DireccionFisica direccionOrigen,
                   DireccionFisica direccionDestino, long timestamp) {
        if (tipo == null) throw new IllegalArgumentException("tipo nulo");
        this.version = version;
        this.tipo = tipo;
        this.accion = tipo == TipoMensaje.NORMAL ? null : accion;
        this.remitente = remitente;
        this.destinatario = destinatario;
        this.contenido = contenido;
        this.direccionOrigen = direccionOrigen;
        this.direccionDestino = direccionDestino;
        this.timestamp = timestamp;
    }

    /** Mensaje nuevo con versión actual y timestamp = ahora. */
    public Mensaje(TipoMensaje tipo, AccionAdministrativa accion, String remitente,
                   String destinatario, String contenido) {
        this(VERSION_ACTUAL, tipo, accion, remitente, destinatario, contenido, null, null,
                System.currentTimeMillis());
    }

    public int getVersion() { return version; }
    public TipoMensaje getTipo() { return tipo; }
    public AccionAdministrativa getAccion() { return accion; }
    public long getTimestamp() { return timestamp; }

    public void setRemitente(String remitente) { this.remitente = remitente; }
    public DireccionFisica getDireccionOrigen() { return direccionOrigen; }
    public void setDireccionOrigen(DireccionFisica d) { this.direccionOrigen = d; }
    public DireccionFisica getDireccionDestino() { return direccionDestino; }
    public void setDireccionDestino(DireccionFisica d) { this.direccionDestino = d; }

    @Override public String getRemitente() { return remitente; }
    @Override public String getDestinatario() { return destinatario; }
    @Override public void setDestinatario(String destinatario) { this.destinatario = destinatario; }
    @Override public String getContenido() { return contenido; }
    @Override public void setContenido(String contenido) { this.contenido = contenido; }

    @Override public String toString() {
        return "Mensaje[" + tipo + (accion != null ? "/" + accion : "") + " " + remitente + "->" + destinatario + "]";
    }
}
