package mensajeria.salida;

import mensajeria.comunes.ColaMensajes;
import mensajeria.interno.IConsultaDirectorio;
import mensajeria.interno.IMensajeriaInterna;
import mensajeria.modelo.DireccionFisica;
import mensajeria.modelo.Mensaje;

/** Valida destinatario, asigna direcciones físicas y coloca el mensaje en la cola de salida. */
public class Dispatcher {
    private final IConsultaDirectorio directorio;
    private final ColaMensajes colaSalida;
    private final IMensajeriaInterna mensajeria;

    public Dispatcher(IConsultaDirectorio directorio, ColaMensajes colaSalida, IMensajeriaInterna mensajeria) {
        this.directorio = directorio;
        this.colaSalida = colaSalida;
        this.mensajeria = mensajeria;
    }

    /** @throws IllegalArgumentException si el destinatario no existe en el directorio. */
    public void despachar(Mensaje mensaje) {
        validarDestinatario(mensaje.getDestinatario());
        asignarDirecciones(mensaje);
        colaSalida.encolar(mensaje);
    }

    private void validarDestinatario(String nombreJugador) {
        if (nombreJugador == null || !directorio.existe(nombreJugador))
            throw new IllegalArgumentException("Destinatario desconocido: " + nombreJugador);
    }

    private void asignarDirecciones(Mensaje mensaje) {
        DireccionFisica destino = directorio.obtenerDireccionFisica(mensaje.getDestinatario());
        if (destino == null) throw new IllegalArgumentException("Destinatario desconocido: " + mensaje.getDestinatario());
        mensaje.setRemitente(mensajeria.getNombreLocal());
        mensaje.setDireccionOrigen(mensajeria.getDireccionLocal());
        mensaje.setDireccionDestino(destino);
    }
}
