# Manejo de errores con EDA: enfoques

> **Estado: decisión pendiente** (2026-11-30)
>
> Este documento reúne los enfoques analizados para que un **rechazo del servidor**
> (un comando que la Partida real no acepta) llegue al jugador que lo pidió,
> una vez que el MVC + Dominio funciona sobre la red con EDA.

---

## 1. Contexto

### Cómo funciona hoy (sin red)
Todas las acciones reportan los errores con **excepciones**: la Partida las lanza y suben
sin cambios hasta la Vista.

```
TableroPanel ── control.seleccionarPunto() ── ModeloJuego ── Partida
     ▲                                                          │
     └────────── catch → JOptionPane ◀──────── throw Exception ─┘
```

| Capa | Qué hace con el error | Ejemplo |
|---|---|---|
| Dominio | **Lanza** `Exception` con el mensaje | `Partida.java:458` → `"No estás en turno actualmente"` |
| Modelo | **La deja pasar** (`throws Exception`) | `ModeloJuego.seleccionarPunto` (línea 64) |
| Control | **La deja pasar** | `ControlEjercerTurno.seleccionarPunto` (línea 22) |
| Vista | **La atrapa** y muestra un `JOptionPane` | `TableroPanel:84`, `VistaJuego:95`, `PanelVotacion:180`, `PanelAbandono:32`, `VistaRegistro:249`, `VistaLobby:138/304/312` |

Dos métodos del Modelo **dependen de que la excepción llegue en la misma llamada**:
- `ModeloRegistro.registrarJugador`: pone la sesión **antes** de llamar y la **regresa a como estaba** en el `catch`.
- `ModeloJuego.abandonarJuego`: usa la bandera `abandonando` mientras dura la llamada y regresa la sesión en el `catch`.

### Qué cambia con EDA
En el nodo del jugador, `IJuegoAcciones` deja de ser la Partida y pasa a ser el **Emisor**,
que publica un comando en `COMANDOS`. La Partida real, en el nodo central, es la que
acepta o rechaza:

- **Aceptado:** el Ejecutor publica el evento en `EVENTOS` → **todos** los jugadores → el Aplicador lo aplica en la réplica.
- **Rechazado:** el Ejecutor publica el mensaje de la excepción en `ERRORES` → **solo al que lo pidió**.

La pregunta es **cómo llega ese rechazo a la Vista**, si la llamada original ya terminó.

### Restricción
> El **MVC + Dominio está cerrado**. Lo ideal es que la red se adapte a él, no al revés.

---

## 2. Enfoque A: Asíncrono con `IReceptorErrores`

El Emisor publica y **regresa de inmediato**. El rechazo llega después y el Aplicador
se lo pasa al Modelo por una interfaz nueva.

```
Modelo ──IJuegoAcciones──▶ Emisor ══COMANDOS══▶ Ejecutor → Partida real
  ▲  ▲                                                 │
  │  └─IReceptorErrores── Aplicador ◀══ERRORES═════════┤ (solo al que lo pidió)
  │                          │      ◀══EVENTOS═════════┘ (a todos)
  └──ObserverDominio── Partida réplica ◀┘
```

### Piezas
```java
// Model/IReceptorErrores.java (nueva)
public interface IReceptorErrores {
    void notificarError(String mensaje);
}
```
```java
// Aplicador.recibir
switch (topico) {
    case EVENTOS -> aplicar(evento);                                      // → réplica
    case ERRORES -> receptorErrores.notificarError(extraer(evento, "mensaje")); // → Modelo
}
```
- `ModeloJuego implements IReceptorErrores`: guarda el mensaje y avisa a la Vista.
- El rechazo **nunca toca la réplica**: no cambió el estado del juego.

### A favor
- Diseño asíncrono "de libro": no hay esperas.
- El Emisor es simple: arma el JSON y publica.

### En contra
- **Rompe la restricción.** Cambia:
  - el **Modelo** (nueva interfaz y estado del error);
  - las **~8 Vistas** que hoy usan `try/catch` + `JOptionPane`, que tendrían que mostrar el error cuando reciben un aviso;
  - **`registrarJugador` y `abandonarJuego`**, porque la excepción ya no llega en la misma llamada y el "deshacer" del `catch` deja de funcionar.
- La Vista ya no puede saber **a qué acción** corresponde el error, salvo que se agregue un identificador.

---

## 3. Enfoque B: Request-Reply (el Emisor espera la respuesta)

El Emisor se comporta **igual que la Partida** ante el Modelo: si el servidor acepta,
regresa normalmente; si rechaza, **lanza `Exception` con el mismo mensaje**. Para lograrlo,
espera la respuesta **sin congelar la ventana**, con `SecondaryLoop` de AWT, que es el mismo
mecanismo que usa `JOptionPane`.

**Patrones:** *Request-Reply* + *Correlation Identifier* (Hohpe & Woolf, *Enterprise Integration Patterns*).

### Flujo
1. El Modelo llama a `acciones.seleccionarPunto(...)`, que es el Emisor, igual que hoy.
2. El Emisor genera un `idSolicitud` (UUID), publica el comando y **espera** (`SecondaryLoop.enter()`).
3. Mientras espera, Swing sigue funcionando: pinta y aplica eventos en la réplica.
4. El Ejecutor responde con el mismo `idSolicitud`:
   - **evento**, si aceptó: el Aplicador lo aplica en la réplica y después el Emisor deja de esperar y **regresa**;
   - **rechazo**, si no: el Emisor deja de esperar y **lanza `new Exception(mensaje)`**.
5. Si no llega nada en N segundos, el Emisor lanza `Exception("El servidor no respondió")`.

### Emisor
```java
public class Emisor implements IJuegoAcciones, IConsumer {

    private final IPublisher publisher;
    private final Executor hiloUI;
    private final long timeoutMs;

    private String idPendiente;      // solo se usa en el hilo de Swing
    private boolean respondido;
    private String error;
    private SecondaryLoop espera;

    @Override
    public void seleccionarPunto(int x, int y, String nombre) throws Exception {
        solicitar("SELECCIONAR_PUNTO",
                "\"jugador\":\"" + escapar(nombre) + "\",\"x\":" + x + ",\"y\":" + y);
    }
    // abandonar, votar, proponerFin: igual

    private void solicitar(String tipo, String campos) throws Exception {
        if (idPendiente != null) {
            throw new Exception("Espera la respuesta del servidor");
        }
        idPendiente = UUID.randomUUID().toString();
        respondido = false;
        error = null;
        String json = "{\"tipoEvento\":\"" + tipo + "\",\"idSolicitud\":\"" + idPendiente + "\"," + campos + "}";

        espera = Toolkit.getDefaultToolkit().getSystemEventQueue().createSecondaryLoop();
        Timer limite = new Timer((int) timeoutMs, e -> espera.exit());
        limite.setRepeats(false);
        try {
            publisher.publicar(Topicos.COMANDOS, json);
            limite.start();
            espera.enter();                       // espera; la interfaz sigue funcionando
        } finally {
            limite.stop();
            idPendiente = null;
        }
        if (!respondido) throw new Exception("El servidor no respondió");
        if (error != null) throw new Exception(error);   // mismo mensaje que lanzó la Partida real
    }

    /** Suscrito a EVENTOS y ERRORES: detecta la respuesta a su propia solicitud. */
    @Override
    public void recibir(Topicos topico, String evento) {
        if (!Json.tiene(evento, "idSolicitud")) return;
        String id = Json.extraer(evento, "idSolicitud");
        String mensaje = (topico == Topicos.ERRORES) ? Json.extraer(evento, "mensaje") : null;

        hiloUI.execute(() -> {
            if (id.equals(idPendiente)) {
                respondido = true;
                error = mensaje;
                espera.exit();
            }
        });
    }
}
```

### Cambios
| Pieza | Cambio |
|---|---|
| Emisor | Espera la respuesta, la relaciona con su solicitud y lanza la excepción. Se suscribe a `EVENTOS` y `ERRORES` |
| Aplicador | **Más simple:** solo `EVENTOS` → réplica |
| Ejecutor | Copia `idSolicitud` en el rechazo. El evento ya lo trae, porque es el mismo JSON del comando |
| `IReceptorErrores` | No existe |
| **MVC + Dominio** | **Ninguno** |

> **Orden de suscripción:** en `EVENTOS`, el **Aplicador** se suscribe **antes** que el Emisor,
> para que la réplica se actualice antes de que el Emisor deje de esperar. Hay que dejarlo comentado en el Ensamblador.

### A favor
- **Cumple la restricción:** el Modelo, el Control, la Vista y el Dominio no cambian.
  - Los `JOptionPane` de las Vistas muestran los rechazos del servidor.
  - `registrarJugador` y `abandonarJuego` funcionan igual: el `catch` regresa la sesión, y el evento llega **durante** la llamada (con `abandonando == true`).
- La complejidad queda en **una sola clase**.
- Es un patrón reconocido, y `SecondaryLoop` es un mecanismo estándar de Swing.

### En contra
- **Cuando se acaba el tiempo, no se sabe qué pasó.** Es la debilidad más seria. El comando pudo no llegar, o pudo ejecutarse y perderse la respuesta. Caso peligroso: `registrarJugador` se queda sin respuesta, el Modelo regresa la sesión, pero el servidor **sí** registró al jugador.
  *Mitigación:* un tiempo límite amplio (5 a 10 s) y la resincronización por `seq`.
- **Se pueden ejecutar otras cosas mientras se espera:** los eventos de otros jugadores entran a la réplica y al Modelo a mitad de la llamada. Los clics del usuario se bloquean con `idPendiente`.
- **Es una llamada síncrona sobre mensajería asíncrona:** esconde la latencia, y la interfaz depende de que el servidor responda.
- **Depende del orden de suscripción** en el Broker.
- `eda.jugador` depende de AWT y Swing (`SecondaryLoop`, `Timer`). Se puede aislar con una interfaz `IEsperaUI`.

---

## 4. Enfoque C: Asíncrono + validar primero en la réplica + estado en el Modelo

Es el enfoque **ideal sin la restricción**. Es como se diseñan normalmente los juegos en red
con un servidor que tiene la versión oficial.

### 4.1 Validar primero en la réplica
El dominio separa **validar** de **ejecutar**:
```java
public void validarSeleccion(int x, int y, String nombre) throws Exception { ... }  // no cambia nada
public void seleccionarPunto(int x, int y, String nombre) throws Exception {
    validarSeleccion(x, y, nombre);
    ... // cambia el estado
}
```
- El Modelo llama primero a `replica.validarSeleccion(...)`. Si falla, el error aparece **al instante**, sin pasar por la red.
- Si pasa, el comando se envía y el servidor **vuelve a validar**, porque él tiene la última palabra.
- Los rechazos del servidor quedan solo para **casos de carrera**, que son raros.

### 4.2 Comandos sin espera, con el estado de la solicitud en el Modelo
```java
private String solicitudPendiente;   // idSolicitud del comando en curso (null = ninguno)
private String mensajeError;         // último rechazo
```
- **Al enviar:** `solicitudPendiente = id` y se avisa a la Vista ("enviando…").
- **Evento con ese id:** la réplica ya cambió; se limpia la solicitud y se avisa a la Vista.
- **Rechazo con ese id:** `mensajeError = mensaje`, se limpia la solicitud y se avisa a la Vista.
- **Se acaba el tiempo:** "Sin respuesta…", **sin deshacer nada**. Si el evento llega tarde, se aplica y el estado se corrige solo.

### 4.3 Registro y abandono sin "deshacer"
La sesión se pone **cuando llega la confirmación** (`JUGADOR_REGISTRADO` con mi `idSolicitud`),
no antes. Como nunca se asume el éxito, no hay nada que deshacer. Desaparecen la bandera
`abandonando` y el riesgo cuando se acaba el tiempo.

### 4.4 La Vista solo muestra lo que le dice el Modelo (MVC clásico)
Sin `try/catch` para comandos: con `actualizar(...)` consulta `getMensajeError()` e `isEnviando()`.

### A favor
- **Los errores comunes aparecen al instante**, sin red.
- **No hay ambigüedad cuando se acaba el tiempo**: nunca se asume el éxito ni se deshace.
- No se ejecutan otras cosas a mitad de una llamada.
- Diseño distribuido correcto: la latencia se ve y se maneja.
- El dominio mejora: la validación queda separada de la ejecución.

### En contra
- **Rompe la restricción:**
  - **Dominio:** extraer métodos `validar…`. Es mecánico, porque las validaciones ya existen.
  - **Modelo:** estado de la solicitud y del error; quitar el "poner y deshacer" de la sesión.
  - **Vistas:** cambiar `catch` + `JOptionPane` por mostrar `mensajeError` al recibir `actualizar`.
- Es más trabajo que A o B.

---

## 5. Enfoque D: Errores en el `Event` del dominio. **Descartado**

Propuesta: agregar un valor como `Event.ERROR` y notificar el error por `ObserverDominio`.

### Por qué se descarta
1. **`Event` describe cambios de estado**, y un error no cambia nada. Un mismo canal tendría dos significados.
2. **El enum no puede llevar el mensaje.** La Partida tendría que guardar `ultimoError` y exponer `getUltimoError()`: el error pasaría a ser **estado del dominio**. Es el mismo problema que tenía el `lastEvent` que se descartó en el Ejecutor.
3. **La notificación va a todos los observadores, y el error es de uno.** Habría que guardar también `ultimoErrorDe`.
4. **Se pierde el "deshacer"** de `registrarJugador` y `abandonarJuego`.

> Que un comando que no se puede ejecutar **lance una excepción** a quien lo pidió es el diseño
> estándar en un dominio. Lo que sí se considera "MVC más puro" es convertir la excepción en
> **estado del Modelo**, que es parte del enfoque C, no del Dominio.

---

## 6. Comparación

| Criterio | A. Asíncrono + `IReceptorErrores` | B. Request-Reply | C. Asíncrono + validar en réplica | D. `Event` del dominio |
|---|---|---|---|---|
| Cambios en MVC + Dominio | Modelo, ~8 Vistas, registrar/abandonar | **Ninguno** | Dominio, Modelo, Vistas | Dominio, Modelo, Vistas |
| Respeta la restricción | No | **Sí** | No | No |
| Respuesta al usuario | Espera la red | Espera la red | **Instantánea** en errores comunes | Espera la red |
| Tiempo límite | Sin ambigüedad | **Ambiguo** (riesgo en el registro) | **Sin ambigüedad** | Sin ambigüedad |
| Ejecución a mitad de una llamada | No | Sí (esperas) | No | No |
| Diseño distribuido | Correcto | Esconde la latencia | **Correcto** | Incorrecto |
| Dónde queda la complejidad | Repartida por el MVC | **En el Emisor** | Repartida, pero ordenada | Ensucia el dominio |
| Veredicto | Válido, pero rompe la regla | **Mejor opción con la restricción** | **Mejor opción sin la restricción** | Descartado |

### Migración
El EDA es el mismo en B y en C: Broker, Puente, Ejecutor, `idSolicitud`, `EVENTOS` y `ERRORES`.
Lo único que cambia es **si el Emisor espera la respuesta (B) o si la recibe el Modelo después (C)**.
Se puede empezar con B y pasar a C más adelante sin rehacer la capa EDA.

---

## 7. Pendientes relacionados (en cualquier enfoque)

| Pendiente | Por qué |
|---|---|
| **Número de secuencia (`seq`)** en cada evento | Red no garantiza la entrega: un intento, sin reintentos, y el error solo se escribe en la consola. El Aplicador debe detectar huecos y pedir resincronización (semilla + historial) |
| **Semilla del `shuffle`** en `Partida.empezarJuego()` | Es lo único no determinista del dominio. Sin ella, la réplica y la Partida real reparten turnos distintos |
| **Atrapar todas las excepciones** en Mensajería (`IReceptorExterno.recibir`) y en `PuenteMensajeria.recibirMensaje` | Si se escapa una `RuntimeException`, el `ServidorTCP` de Red deja de escuchar para siempre |
| **Hilo de Swing** (`Executor hiloUI`) en el Aplicador | Los mensajes llegan en el hilo de Mensajería; la réplica, el Modelo y la Vista solo deben usarse desde el hilo de Swing |
