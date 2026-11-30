
package org.timbiriche.ensamblador;

import contratos.IDispatcher;
import contratos.IReceptorExterno;
import entrada.Receptor;
import entrada.ServidorTCP;
import salida.DispatcherFactory;

import org.codedesc.CodeDescFactory;
import org.codedesc.contratos.IDeserializador;
import org.codedesc.contratos.ISerializador;

import java.io.Serializable;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Ensamblador Global del proyecto Timbiriche.
 *
 * Su única responsabilidad es crear y conectar los
 * componentes ComponenteConexion y Code_Desc.
 *
 * No inicia servidores, no envía mensajes y no
 * implementa reglas de negocio del juego.
 */
public final class EnsambladorGlobal {

    /**
     * Constructor privado para evitar crear instancias
     * de esta clase, ya que actúa como una fábrica.
     */
    private EnsambladorGlobal() {
    }

    /**
     * Ensambla los componentes de comunicación y
     * serialización para un tipo de mensaje.
     *
     * @param puertoLocal puerto del servidor TCP.
     * @param tipoMensaje clase del objeto serializable.
     * @param consumidorMensajes función que recibirá
     *                           los objetos reconstruidos.
     * @param <T> tipo de mensaje serializable.
     * @return componentes configurados y conectados.
     */
    public static <T extends Serializable>
    ComponentesEnsamblados<T> ensamblar(
            int puertoLocal,
            Class<T> tipoMensaje,
            Consumer<T> consumidorMensajes) {

        Objects.requireNonNull(tipoMensaje);
        Objects.requireNonNull(consumidorMensajes);

        // 1. Obtener los servicios de Code_Desc.
        ISerializador<T> serializador =
                CodeDescFactory.crearSerializador();

        IDeserializador<T> deserializador =
                CodeDescFactory.crearDeserializador(tipoMensaje);

        // 2. Obtener el mecanismo de salida TCP.
        IDispatcher dispatcher =
                DispatcherFactory.crearDispatcher();

        // 3. Crear el mecanismo de entrada TCP.
        ServidorTCP servidor =
                new ServidorTCP(puertoLocal);

        // 4. Conectar recepción con deserialización.
        IReceptorExterno consumidorBytes = bytes -> {
            T mensaje = deserializador.bytesAObjeto(bytes);
            consumidorMensajes.accept(mensaje);
        };

        // 5. Registrar el receptor como observador.
        Receptor receptor = new Receptor(consumidorBytes);
        servidor.addObserver(receptor);

        // 6. Devolver los componentes ensamblados.
        return new ComponentesEnsamblados<>(
                servidor,
                dispatcher,
                serializador,
                deserializador
        );
    }
}
