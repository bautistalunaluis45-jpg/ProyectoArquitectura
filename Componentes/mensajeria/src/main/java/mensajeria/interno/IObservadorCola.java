package mensajeria.interno;

/** Observer de ColaMensajes. Sólo despierta a su consumidor; no procesa en la notificación. */
public interface IObservadorCola {
    void alEncolarMensaje();
}
