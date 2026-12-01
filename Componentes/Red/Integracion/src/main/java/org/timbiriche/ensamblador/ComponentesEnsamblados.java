
package org.timbiriche.ensamblador;

import contratos.IDispatcher;
import entrada.ServidorTCP;

import org.codedesc.contratos.IDeserializador;
import org.codedesc.contratos.ISerializador;

import java.io.Serializable;

/**
 * Agrupa las referencias a los componentes
 * configurados por el Ensamblador Global.
 *
 * No implementa lógica de comunicación.
 * Únicamente conserva las referencias necesarias
 * para que otros módulos utilicen los componentes.
 *
 * @param servidor servidor TCP configurado.
 * @param dispatcher mecanismo de salida TCP.
 * @param serializador servicio de serialización.
 * @param deserializador servicio de deserialización.
 * @param <T> tipo de mensaje serializable.
 */
public record ComponentesEnsamblados<T extends Serializable>(
        ServidorTCP servidor,
        IDispatcher dispatcher,
        ISerializador<T> serializador,
        IDeserializador<T> deserializador
) {
}
