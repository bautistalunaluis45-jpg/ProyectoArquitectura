# Decisión: manejo de errores con EDA

> **Estado: DECIDIDO** (2026-12-01)
> **Enfoque elegido: B. Request-Reply con reintentos idempotentes.**
> El análisis completo de todos los enfoques está en [`Enfoques_Errores_EDA.md`](Enfoques_Errores_EDA.md).

---

## 1. Problema
Con EDA, el Modelo del jugador llama al **Emisor** en lugar de a la Partida. La Partida real, en el nodo central, acepta o rechaza el comando. Hay que resolver **cómo le llega el rechazo al jugador que lo pidió**, sin tocar MVC + Dominio, que hoy reportan los errores con excepciones que la Vista atrapa (`try/catch` + `JOptionPane`).

## 2. Decisión
El **Emisor se comporta igual que la Partida** ante el Modelo:
- si el servidor **acepta**, regresa normalmente;
- si **rechaza**, lanza `Exception` **con el mismo mensaje** que lanzó la Partida real;
- mientras espera, la interfaz **sigue funcionando**, gracias a `SecondaryLoop` de AWT.

Además, **si no llega respuesta, reintenta con el mismo `idSolicitud`**, y el Ejecutor **nunca ejecuta dos veces la misma solicitud**.

## 3. Motivos
1. **Respeta la restricción.** Modelo, Control, Vista y Dominio no cambian. Los `JOptionPane` y el "deshacer" de `registrarJugador` y `abandonarJuego` funcionan igual.
2. **Funciona aunque la red pierda mensajes.** Red hace un solo intento y no confirma la entrega. Con los reintentos idempotentes, el Emisor siempre recibe la respuesta real y un comando nunca se aplica dos veces.
3. **El cambio es pequeño.** Solo cambian el **Emisor** y el **Ejecutor**.
4. **Usa patrones reconocidos** de *Enterprise Integration Patterns* (Hohpe y Woolf): *Request-Reply*, *Correlation Identifier* e *Idempotent Receiver*.

## 4. Enfoques descartados
| Enfoque | Por qué no |
|---|---|
| **A.** Asíncrono + `IReceptorErrores` | Rompe la restricción (Modelo, ~8 Vistas, registro y abandono) y no tiene las ventajas de C |
| **C.** Asíncrono + validar primero en la réplica | Es el diseño ideal, pero cambia el Dominio, el Modelo y las Vistas. **Queda como migración futura**, si se permite tocar el MVC. La capa EDA es la misma, así que no habría que rehacerla |
| **D.** Errores en el `Event` del dominio | Incorrecto: un error no es un cambio de estado, y el error pasaría a ser estado del dominio |

---

## 5. Cómo funciona

```
Modelo ─ seleccionarPunto() ─▶ Emisor ══COMANDOS (idSolicitud)══▶ Ejecutor → Partida real
  ▲                              │ espera (SecondaryLoop)            │
  │                              │                                   ├─ acepta → EVENTOS a todos (con idSolicitud)
  │                              │◀══ reintenta si no hay respuesta ═╡
  │                              │                                   └─ rechaza → ERRORES al que lo pidió
  └──── regresa / throw ─────────┘◀══ respuesta con su idSolicitud ══┘
```

1. El Modelo llama a `acciones.seleccionarPunto(...)`, igual que hoy.
2. El Emisor genera un `idSolicitud` (UUID), publica el comando en `COMANDOS` y espera.
3. El Ejecutor responde:
   - **acepta:** ejecuta, asigna `secuencia`, guarda en el historial y publica en `EVENTOS` a todos los jugadores. El evento lleva el `idSolicitud`;
   - **rechaza:** publica en `ERRORES`, solo al remitente, `{idSolicitud, mensaje}`.
4. El Emisor reconoce la respuesta por su `idSolicitud`:
   - si es un evento, deja de esperar y **regresa**. Para entonces el Aplicador ya lo aplicó a la réplica;
   - si es un error, deja de esperar y **lanza `new Exception(mensaje)`**.
5. **Si no hay respuesta en ~2 s**, vuelve a publicar **el mismo comando con el mismo `idSolicitud`**. Después de **3 intentos** lanza `Exception("Sin conexión con el servidor")`.

### Reintentos idempotentes
| Qué pasó | Qué hace el sistema |
|---|---|
| El comando se perdió en el camino | El reintento llega y el Ejecutor lo ejecuta por primera vez |
| El comando se ejecutó, pero se perdió la respuesta | El Ejecutor reconoce el `idSolicitud` y **reenvía la misma respuesta** sin volver a ejecutar |
| El evento llega dos veces | El Aplicador lo descarta por su `secuencia` |
| No hay conexión en 3 intentos | `Exception("Sin conexión con el servidor")`. La partida no puede continuar de todas formas |

---

## 6. Cambios por pieza
| Pieza | Cambio |
|---|---|
| **Emisor** | Implementa `IJuegoAcciones` (y las demás interfaces de acciones) e `IConsumer`. Genera el `idSolicitud`, espera con `SecondaryLoop`, reintenta y lanza la excepción. Se suscribe a `EVENTOS` y `ERRORES` |
| **Ejecutor** | `Map<String, String> respuestaPorSolicitud`: si el `idSolicitud` ya se procesó, reenvía la respuesta guardada sin ejecutar. Copia el `idSolicitud` en el evento y en el error |
| **Aplicador** | Solo `EVENTOS` → réplica, en orden de `secuencia` y sin repetidos |
| **MVC + Dominio** | **Ninguno** |

### Ejecutor: núcleo de la idempotencia
```java
private final Map<String, String> respuestaPorSolicitud = new HashMap<>();

// al inicio de recibir(COMANDOS, comando):
String id = Json.extraer(comando, "idSolicitud");
String previa = respuestaPorSolicitud.get(id);
if (previa != null) {                          // ya se procesó: no se vuelve a ejecutar
    publisher.publicar(topicoDe(previa), Json.agregar(previa, "destinatario", remitente));
    return;
}
// ejecutar normalmente; guardar en respuestaPorSolicitud el evento o el error (sin "destinatario")
```

### Emisor: espera con reintentos
```java
private void solicitar(String tipo, String campos) throws Exception {
    if (idPendiente != null) throw new Exception("Espera la respuesta del servidor");
    idPendiente = UUID.randomUUID().toString();
    respondido = false;
    error = null;
    String json = "{\"tipoEvento\":\"" + tipo + "\",\"idSolicitud\":\"" + idPendiente
            + "\",\"destinatario\":\"" + servidor + "\"," + campos + "}";

    espera = Toolkit.getDefaultToolkit().getSystemEventQueue().createSecondaryLoop();
    int[] intentos = {1};
    Timer reintento = new Timer(intervaloMs, e -> {
        if (intentos[0] < MAX_INTENTOS) {
            intentos[0]++;
            publisher.publicar(Topicos.COMANDOS, json);   // mismo json, mismo idSolicitud
        } else {
            espera.exit();
        }
    });
    try {
        publisher.publicar(Topicos.COMANDOS, json);
        reintento.start();
        espera.enter();                                   // la interfaz sigue funcionando
    } finally {
        reintento.stop();
        idPendiente = null;
    }
    if (!respondido) throw new Exception("Sin conexión con el servidor");
    if (error != null) throw new Exception(error);
}

@Override
public void recibir(Topicos topico, String evento) {      // suscrito a EVENTOS y ERRORES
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
```

---

## 7. Reglas que hay que respetar al implementar
1. **Orden de suscripción en el Ensamblador:** en `EVENTOS`, el **Aplicador se suscribe antes que el Emisor**. Así la réplica ya está actualizada cuando el Emisor deja de esperar. Debe quedar comentado en el código.
2. **El evento se arma desde cero** en el Ejecutor, con los campos del juego, `secuencia` e `idSolicitud`. No se reutiliza el JSON del comando, porque `destinatario`, `topico` y `remitente` quedarían repetidos.
3. **Una solicitud a la vez por jugador:** mientras hay una solicitud pendiente, el Emisor rechaza otra con `"Espera la respuesta del servidor"`.
4. **Los eventos de otros jugadores se aplican mientras se espera.** Es esperado: `abandonarJuego` ya lo contempla con la bandera `abandonando`.

---

## 8. Defensa: "¿no es esconder la asincronía?"
No. En EDA, **los comandos y los eventos se tratan distinto**, y este diseño usa el patrón que corresponde a cada uno:

| | Comandos | Eventos |
|---|---|---|
| Qué expresan | Una intención, que se puede rechazar | Un hecho que ya ocurrió |
| Quién los recibe | **Uno**: el nodo central | **Todos**: cada réplica |
| Patrón | *Request-Reply* + *Correlation Identifier* + *Idempotent Receiver* | *Publish-Subscribe* asíncrono |
| En el proyecto | Emisor → Ejecutor (espera respuesta) | Ejecutor → Aplicadores (sin espera) |

Un comando **necesita** una respuesta, porque el usuario tiene que saber si su jugada se aceptó. La difusión del estado a todas las réplicas sigue siendo completamente asíncrona.

---

## 9. Riesgos aceptados
| Riesgo | Por qué se acepta |
|---|---|
| La interfaz depende de que el servidor responda | Sin servidor no hay partida; el usuario recibe "Sin conexión" en ~6 s |
| `eda.jugador` depende de AWT/Swing (`SecondaryLoop`, `Timer`) | Se puede aislar con una interfaz `IEsperaUI` si hace falta |
| `respuestaPorSolicitud` crece durante la partida | Una partida tiene pocos cientos de comandos; se limpia al terminar |
