
package org.timbiriche.integracion;

import java.io.Serializable;

public class MensajePrueba implements Serializable {

    private static final long serialVersionUID = 1L;

    private final int id;
    private final String contenido;
    private final int numeroSecuencia;

    public MensajePrueba(int id, String contenido,
                         int numeroSecuencia) {
        this.id = id;
        this.contenido = contenido;
        this.numeroSecuencia = numeroSecuencia;
    }

    public int getId() {
        return id;
    }

    public String getContenido() {
        return contenido;
    }

    public int getNumeroSecuencia() {
        return numeroSecuencia;
    }
}
