package mensajeria.contratos;

/**
 * Callback que implementa el cliente para enterarse de las altas y bajas de buzones que anuncia el
 * Directorio Central (Observer). Se llama en el hilo de recepción de Mensajería: no debe bloquear.
 */
public interface IObservadorBuzones {
    /** El Directorio anunció este buzón (alta nueva, o el mismo buzón que volvió a registrarse). */
    void buzonRegistrado(String nombreBuzon);

    /** El Directorio dio de baja este buzón (se desconectó o dejó de mandar ALIVE). */
    void buzonDesactivado(String nombreBuzon);
}
