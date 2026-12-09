package ModeloJuego.eda.jugador;

import ModeloJuego.Avatar;
import ModeloJuego.IJuegoAcciones;
import ModeloJuego.ILobbyAcciones;
import ModeloJuego.IRegistroAcciones;
import ModeloJuego.Voto;
import ModeloJuego.eda.Campos;
import ModeloJuego.eda.IPublisher;
import ModeloJuego.eda.Json;
import ModeloJuego.eda.TipoEvento;
import ModeloJuego.eda.Topicos;

/**
 * Productor del nodo jugador.
 *
 * @author luisb
 */
public class Emisor implements IRegistroAcciones, ILobbyAcciones, IJuegoAcciones {

    private final IPublisher publisher;

    public Emisor(IPublisher publisher) {
        this.publisher = publisher;
    }

    // Registro

    @Override
    public void registrarJugador(String nombre, Avatar avatar) {
        enviar(Json.agregar(comando(TipoEvento.REGISTRAR_JUGADOR, nombre), Campos.AVATAR, avatar.name()));
    }

    // Lobby y juego

    @Override
    public void votar(Voto voto, String nombre) {
        enviar(Json.agregar(comando(TipoEvento.VOTAR, nombre), Campos.VOTO, voto.name()));
    }

    @Override
    public void quitarVoto(String nombre) {
        enviar(comando(TipoEvento.QUITAR_VOTO, nombre));
    }

    @Override
    public void abandonar(String nombre) {
        enviar(comando(TipoEvento.ABANDONAR, nombre));
    }

    @Override
    public void proponerFin(String nombre) {
        enviar(comando(TipoEvento.PROPONER_FIN, nombre));
    }

    @Override
    public void seleccionarPunto(int x, int y, String nombre) {
        String json = comando(TipoEvento.SELECCIONAR_PUNTO, nombre);
        json = Json.agregar(json, Campos.Y, y);
        json = Json.agregar(json, Campos.X, x);
        enviar(json);
    }


    private String comando(TipoEvento tipo, String nombre) {
        String json = Json.agregar(Json.vacio(), Campos.JUGADOR, nombre);
        return Json.agregar(json, Campos.TIPO_EVENTO, tipo.name());
    }

    private void enviar(String comando) {
        publisher.publicar(Topicos.COMANDOS, comando);
    }
}
