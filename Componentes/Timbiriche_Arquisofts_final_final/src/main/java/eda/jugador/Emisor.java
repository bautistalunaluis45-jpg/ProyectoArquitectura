package eda.jugador;

import Dominio.Avatar;
import Dominio.IJuegoAcciones;
import Dominio.ILobbyAcciones;
import Dominio.IRegistroAcciones;
import Dominio.Voto;
import eda.Campos;
import eda.IPublisher;
import eda.Json;
import eda.TipoEvento;
import eda.Topicos;
import java.util.Objects;

/**
 * Productor del nodo jugador. Para los Modelos ocupa el lugar de la Partida: implementa las mismas
 * interfaces de acciones, pero en lugar de ejecutar, publica un COMANDO para el servidor.
 *
 * No espera respuesta: regresa de inmediato. El resultado llega después como evento del dominio:
 *  - aceptado: el evento numerado entra por el Aplicador y se repite en la réplica;
 *  - rechazado: el Aplicador entrega el Event de rechazo a los Modelos.
 * Los Modelos ya saben reconocer las dos cosas (Solicitud pendiente + estado del dominio).
 *
 * @author luisb
 */
public class Emisor implements IRegistroAcciones, ILobbyAcciones, IJuegoAcciones {

    private final IPublisher publisher;
    /** Nombre del buzón del servidor en Mensajería. Lo da el Ensamblador. */
    private final String servidor;

    public Emisor(IPublisher publisher, String servidor) {
        this.publisher = Objects.requireNonNull(publisher);
        this.servidor = Objects.requireNonNull(servidor);
    }

    // ------------------------------------------------------------------ registro

    @Override
    public void registrarJugador(String nombre, Avatar avatar) {
        Objects.requireNonNull(avatar, "El avatar es obligatorio");
        enviar(Json.agregar(comando(TipoEvento.REGISTRAR_JUGADOR, nombre), Campos.AVATAR, avatar.name()));
    }

    // ------------------------------------------------------------------ lobby y juego

    @Override
    public void votar(Voto voto, String nombre) {
        Objects.requireNonNull(voto, "El voto es obligatorio");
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

    // ------------------------------------------------------------------ internos

    private String comando(TipoEvento tipo, String nombre) {
        Objects.requireNonNull(nombre, "El nombre es obligatorio");
        String json = Json.agregar(Json.vacio(), Campos.JUGADOR, nombre);
        return Json.agregar(json, Campos.TIPO_EVENTO, tipo.name());
    }

    private void enviar(String comando) {
        publisher.publicar(Topicos.COMANDOS, Json.agregar(comando, Campos.DESTINATARIO, servidor));
    }
}
