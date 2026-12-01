package mensajeria.salida;

import mensajeria.comunes.ColaMensajes;
import mensajeria.interno.IMensajeriaInterna;
import mensajeria.modelo.AccionAdministrativa;
import mensajeria.modelo.EntradaDirectorio;
import mensajeria.modelo.Mensaje;
import mensajeria.modelo.MensajeJson;
import mensajeria.modelo.TipoMensaje;

/** Activa/desactiva el buzón: genera REGISTRAR_BUZON / DESACTIVAR_BUZON hacia el Directorio Central. */
public class Buzon {
    private final ColaMensajes colaSalida;
    private final PingAlive pingAlive;
    private final IMensajeriaInterna mensajeria;
    private volatile boolean activo;

    public Buzon(ColaMensajes colaSalida, PingAlive pingAlive, IMensajeriaInterna mensajeria) {
        this.colaSalida = colaSalida;
        this.pingAlive = pingAlive;
        this.mensajeria = mensajeria;
    }

    public void activar() {
        activo = true;
        colaSalida.encolar(crearMensajeAdministracion(AccionAdministrativa.REGISTRAR_BUZON));
    }

    public void desactivar() {
        if (!activo) return;
        activo = false;
        pingAlive.detener();
        colaSalida.encolar(crearMensajeAdministracion(AccionAdministrativa.DESACTIVAR_BUZON));
    }

    public boolean estaActivo() { return activo; }

    private Mensaje crearMensajeAdministracion(AccionAdministrativa accion) {
        EntradaDirectorio local = new EntradaDirectorio(mensajeria.getNombreLocal(), mensajeria.getDireccionLocal());
        Mensaje m = new Mensaje(TipoMensaje.ADMINISTRACION, accion, mensajeria.getNombreLocal(),
                PingAlive.DESTINATARIO_DIRECTORIO, MensajeJson.entradaAJson(local));
        m.setDireccionOrigen(mensajeria.getDireccionLocal());
        m.setDireccionDestino(mensajeria.getDireccionDirectorio());
        return m;
    }
}
