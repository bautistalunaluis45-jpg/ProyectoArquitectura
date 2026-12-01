# Enfoque B explicado paso a paso

> Este documento explica **cómo funciona** el enfoque elegido en `Decision_Errores_EDA.md`.
> Está escrito para entenderlo desde cero, sin necesidad de leer el código.

---

## 1. La idea en una frase

> **El Modelo del jugador cree que sigue hablando con la Partida, como antes.**
> En realidad habla con el **Emisor**, que manda la petición al servidor por la red,
> **espera la respuesta** y luego hace exactamente lo que habría hecho la Partida:
> **regresar normal** si todo salió bien, o **lanzar la misma excepción** si no.

Por eso **no hay que cambiar nada** del MVC ni del Dominio.

---

## 2. Una analogía: el restaurante

| Restaurante | Nuestro sistema |
|---|---|
| El **cliente** pide un platillo | El **Modelo** llama `seleccionarPunto(2, 3)` |
| El **mesero** anota el pedido con un **número de ticket** y lo lleva a la cocina | El **Emisor** arma un comando con un **`idSolicitud`** y lo manda al servidor |
| El cliente **espera en su mesa**, pero puede seguir platicando | El Modelo **espera**, pero la ventana **sigue funcionando** |
| La **cocina** decide si se puede preparar | El **Ejecutor** le pide a la **Partida real** que lo ejecute |
| Si se puede, se anuncia en una **pantalla que ven todos**: "Pedido 17 listo" | Si se acepta, se manda un **evento a todos los jugadores** |
| Si no se puede, el mesero va **solo a esa mesa**: "Se acabó el ingrediente" | Si se rechaza, se manda un **error solo a ese jugador** |
| Si el mesero tarda, el cliente **vuelve a preguntar por el mismo ticket**; la cocina **no lo cocina dos veces** | Si no llega respuesta, el Emisor **reenvía con el mismo `idSolicitud`**; el Ejecutor **no lo ejecuta dos veces** |

---

## 3. Las piezas

```
            NODO JUGADOR                                   NODO CENTRAL (servidor)
 ┌────────────────────────────────────┐            ┌────────────────────────────────────┐
 │  Vista → Control → Modelo          │            │                                    │
 │                      │             │            │                                    │
 │                      ▼             │            │                                    │
 │                   EMISOR ─────────────COMANDOS──────────▶  EJECUTOR ──▶ Partida REAL │
 │                      ▲             │            │            │                       │
 │                      │ "ya quedó"  │            │            │                       │
 │                  APLICADOR ◀──────────EVENTOS───────────────┤ (a todos)             │
 │                      │             │            │            │                       │
 │                      ▼             │            │            │                       │
 │               Partida RÉPLICA      │            │            │                       │
 │                      │             │            │            │                       │
 │      (Modelo y Vista se actualizan)│            │            │                       │
 │                                    │            │            │                       │
 │                   EMISOR ◀─────────────ERRORES─────────────────┘ (solo al que pidió) │
 └────────────────────────────────────┘            └────────────────────────────────────┘
```

| Pieza | Dónde vive | Qué hace |
|---|---|---|
| **Emisor** | Jugador | Recibe la llamada del Modelo, la manda como comando, **espera** la respuesta y regresa o lanza la excepción |
| **Ejecutor** | Central | El **único que decide**. Ejecuta sobre la Partida real, numera lo aceptado, lo guarda y responde |
| **Aplicador** | Jugador | Aplica a la réplica lo que el servidor aceptó, **en orden** |
| **Partida réplica** | Jugador | Una copia de la Partida. Solo cambia cuando el servidor lo dice. El Modelo **lee** de aquí |
| **Partida real** | Central | La Partida oficial. La única que valida |

> Entre medio están el **Broker** (reparte mensajes dentro de cada nodo) y el
> **Puente + Mensajería** (los llevan de un nodo a otro). Para entender el enfoque B
> no hace falta verlos: solo imagina que los mensajes "viajan".

---

## 4. Vocabulario

| Palabra | Qué significa | Ejemplo |
|---|---|---|
| **Comando** | Una **petición**. Puede aceptarse o rechazarse | "Quiero seleccionar el punto (2,3)" |
| **Evento** | Un **hecho** que ya ocurrió. No se discute | "Luis seleccionó el punto (2,3)" |
| **`idSolicitud`** | El **número de ticket** de una petición. Lo inventa el Emisor | `"a1b2"` |
| **`secuencia`** | El **número de orden** que el servidor le pone a cada evento aceptado: 1, 2, 3… | `17` |
| **Historial** | La **lista de todos los eventos** aceptados, en orden. Vive en el servidor | `[1, 2, …, 17]` |
| **Tópico** | El **"canal"** por donde viaja un mensaje | `COMANDOS`, `EVENTOS`, `ERRORES`, `APLICADOS` |

**Tópicos:**
| Tópico | Qué viaja | De dónde a dónde |
|---|---|---|
| `COMANDOS` | Peticiones | Emisor (jugador) → Ejecutor (central) |
| `EVENTOS` | Hechos aceptados | Ejecutor (central) → Aplicador (**todos** los jugadores) |
| `ERRORES` | Rechazos | Ejecutor (central) → Emisor (**solo** el que pidió) |
| `APLICADOS` | "Este evento ya está en la réplica" | Aplicador → Emisor (**dentro** del jugador, nunca sale a la red) |

---

## 5. Caso 1: una jugada que el servidor acepta

Luis da clic en el punto (2,3).

```
 LUIS                                                    SERVIDOR
 ────                                                    ────────
 Modelo ──seleccionarPunto(2,3)──▶ Emisor
                                    │ ticket "a1b2"
                                    │──── COMANDO ─────────────▶ Ejecutor
                                    │ (esperando...)              │ ¿quién es? → Luis
                                    │                             │ Partida real: OK
                                    │                             │ secuencia = 17
                                    │                             │ lo guarda
                         Aplicador ◀──── EVENTO 17 (a todos) ─────┘
                            │ lo aplica a la réplica
                            │ (Modelo y Vista se actualizan)
                            │── APLICADOS "a1b2" ─▶ Emisor
                                    │ "es mi ticket"
 Modelo ◀──── regresa normal ───────┘
```

**Paso a paso:**
1. El Modelo llama `seleccionarPunto(2, 3, "Luis")`. Cree que llama a la Partida, pero es el **Emisor**.
2. El Emisor inventa el ticket `"a1b2"` y manda el comando:
   ```json
   {"tipoEvento":"SELECCIONAR_PUNTO","idSolicitud":"a1b2","jugador":"Luis","x":2,"y":3}
   ```
3. El Emisor **se queda esperando**. La ventana **no se congela** (ver sección 9).
4. El Ejecutor recibe el comando y:
   - revisa si ya conocía el ticket `"a1b2"`. No, es nuevo;
   - averigua **quién lo mandó** por el buzón de origen, no por lo que diga el JSON. Así nadie puede jugar por otro;
   - le pide a la **Partida real** `seleccionarPunto(2, 3, "Luis")`. No hay excepción: **se acepta**.
5. El Ejecutor arma el evento, le pone la **secuencia 17** y lo guarda en el historial:
   ```json
   {"tipoEvento":"PUNTO_SELECCIONADO","jugador":"Luis","x":2,"y":3,"idSolicitud":"a1b2","secuencia":17}
   ```
6. Lo manda a **todos** los jugadores.
7. En cada jugador, el **Aplicador** lo aplica a la réplica. La réplica avisa al Modelo y la Vista se repinta: **todos ven la línea nueva**.
8. **Solo en la computadora de Luis:** el Aplicador avisa por `APLICADOS` que ya aplicó el evento del ticket `"a1b2"`. El Emisor dice "ese es mi ticket", **deja de esperar** y el método **regresa normal**.
9. El Modelo continúa como siempre.

---

## 6. Caso 2: una jugada que el servidor rechaza

Luis da clic, pero **no es su turno**.

```
 LUIS                                                    SERVIDOR
 ────                                                    ────────
 Modelo ──seleccionarPunto(2,3)──▶ Emisor
                                    │──── COMANDO "a1b2" ──────▶ Ejecutor
                                    │ (esperando...)              │ Partida real:
                                    │                             │ Exception("No estás en turno")
                                    │◀──── ERROR "a1b2" ──────────┘ (solo a Luis)
 Modelo ◀── throw Exception("No estás en turno") ──┘
 Vista: catch → JOptionPane("No estás en turno")
```

1. Igual que antes hasta que el Ejecutor llama a la Partida real.
2. La Partida real lanza `Exception("No estás en turno actualmente")`.
3. El Ejecutor manda el rechazo **solo a Luis**:
   ```json
   {"tipoEvento":"RECHAZO","idSolicitud":"a1b2","mensaje":"No estás en turno actualmente"}
   ```
   No lleva secuencia ni entra al historial, porque **no cambió nada**.
4. El Emisor reconoce su ticket, deja de esperar y hace `throw new Exception("No estás en turno actualmente")`.
5. La excepción sube igual que hoy: Modelo → Control → Vista, y la Vista muestra el **mismo `JOptionPane` de siempre**.

---

## 7. Caso 3: un jugador nuevo se registra

**Problema:** cuando Ana se registra, Luis ya estaba registrado desde antes. Ana **nunca recibió** el evento "Luis se registró", porque en ese momento ella no estaba conectada. Su réplica no sabría que Luis existe.

**Solución:** al aceptar el registro de Ana, el servidor le manda **todo el historial**, desde el evento 1.

```
 ANA                                                     SERVIDOR
 ───                                                     ────────
 Modelo ──registrarJugador("Ana")──▶ Emisor
                                      │── COMANDO "c3d4" ───────▶ Ejecutor
                                      │                            │ Partida real: OK
                                      │                            │ secuencia = 2
                          Aplicador ◀──── evento 1 (Luis se registró) ─┤ a Ana: TODO el historial
                          Aplicador ◀──── evento 2 (Ana se registró) ──┤
                             │ aplica 1, aplica 2                      │ a Luis: solo el 2
                             │── APLICADOS "c3d4" ─▶ Emisor
 Modelo ◀──── regresa normal ─────────┘
```

- Ana aplica el 1 y luego el 2. Su réplica queda **igual** que la Partida real.
- Luis solo recibe el 2, porque el 1 ya lo tenía.
- **Si el nombre ya existe:** llega un `RECHAZO`, el Emisor lanza la excepción y el `catch` de `ModeloRegistro` deshace la sesión, **igual que hoy**.

---

## 8. Cuando algo falla en la red

La red **no garantiza** que los mensajes lleguen. Cada caso se resuelve así:

### 8.1 Se pierde el comando
```
 Emisor ──COMANDO "a1b2"──✕  (se perdió)
   ...2 segundos sin respuesta...
 Emisor ──COMANDO "a1b2"──▶ Ejecutor   (mismo ticket)
                            "no lo conozco" → lo ejecuta normalmente
```
El Emisor **reintenta con el mismo ticket**. El servidor nunca lo vio, así que lo ejecuta por primera vez.

### 8.2 Se pierde la respuesta (el servidor sí lo ejecutó)
```
 Emisor ──COMANDO "a1b2"──▶ Ejecutor → ejecuta, secuencia 17
 Emisor ✕──── EVENTO 17 ────           (se perdió)
   ...2 segundos sin respuesta...
 Emisor ──COMANDO "a1b2"──▶ Ejecutor
                            "a1b2 ya lo hice" → reenvía el MISMO evento 17
                            (NO lo vuelve a ejecutar)
```
Para esto el Ejecutor **recuerda la respuesta de cada ticket**. Si vuelve a ver un ticket, reenvía la misma respuesta. Así **una jugada nunca se hace dos veces**.

### 8.3 Llega un evento repetido
El Aplicador sabe que ya aplicó hasta el 17. Si le llega otro 17, **lo ignora**.

### 8.4 Se pierde un evento de otro jugador (hay un hueco)
```
 Aplicador: tengo hasta el 15 ... me llega el 17
            → "me falta el 16"
            → guardo el 17 sin aplicarlo
            → le pido al servidor: SOLICITAR_HISTORIAL desde 16
 Servidor:  reenvía 16 y 17
 Aplicador: aplica 16, luego 17
```
Nunca aplica fuera de orden: **la réplica siempre avanza igual que la Partida real**.

### 8.5 Se pierde el último evento (nadie viene después para delatar el hueco)
El Aplicador tiene un **temporizador**. Si pasa un rato sin avances y sabe que debería haber algo, **vuelve a pedir el historial**.

### 8.6 No hay conexión
Después de **3 intentos** (unos 6 segundos), el Emisor lanza `Exception("Sin conexión con el servidor")` y la Vista lo muestra en el `JOptionPane` de siempre.

### Resumen
| Qué se pierde | Quién lo nota | Cómo se arregla |
|---|---|---|
| El comando | El Emisor (no llega respuesta) | Reintenta con el mismo ticket |
| La respuesta | El Emisor (no llega respuesta) | Reintenta; el servidor reenvía la respuesta guardada |
| Un evento | El Aplicador (hueco en la secuencia) | Pide el historial desde el que falta |
| El último evento | El temporizador del Aplicador | Pide el historial |
| Todo | El Emisor (3 intentos) | Excepción "Sin conexión" |

---

## 9. ¿Por qué la ventana no se congela mientras el Emisor espera?

Swing tiene **un solo hilo** que pinta la ventana y atiende los clics. Si ese hilo se queda esperando "a lo bruto" (por ejemplo, con `Thread.sleep`), la ventana **se congela**.

El Emisor espera con **`SecondaryLoop`**, una herramienta estándar de Java. Es lo mismo que usa `JOptionPane`: cuando aparece un mensaje, el código que lo llamó se queda esperando, pero la ventana **sigue pintándose**.

Mientras el Emisor espera:
- la ventana se sigue pintando;
- los eventos de **otros jugadores** se siguen aplicando a la réplica;
- si el usuario da **otro clic**, el Emisor lo rechaza con `"Espera la respuesta del servidor"`. Solo hay **una petición a la vez**.

---

## 10. ¿Por qué el Emisor espera `APLICADOS` y no el evento directamente?

Porque el evento puede **llegar antes de poder aplicarse**:

```
 Llega el evento 17 (el de Luis), pero el 16 todavía no llega.
 El Aplicador guarda el 17 y espera al 16.
```

Si el Emisor despertara al **ver** el 17, el Modelo seguiría su camino **sin que la réplica tenga todavía la jugada**. Por eso el Emisor espera el aviso `APLICADOS`, que el Aplicador manda **después** de aplicar. Así, cuando el método regresa, **la réplica ya está actualizada, siempre**.

> **Nota:** esto mejora la regla de `Decision_Errores_EDA.md` ("el Aplicador se suscribe
> antes que el Emisor en `EVENTOS`"). Con `APLICADOS`, esa regla ya no hace falta.
> **Falta confirmarlo** para actualizar ese documento.

---

## 11. Qué recuerda cada pieza

| Pieza | Qué guarda | Para qué |
|---|---|---|
| **Emisor** | El ticket que está esperando | Reconocer su respuesta y rechazar un segundo clic |
| **Ejecutor** | Quién es cada buzón (`buzón → jugador`) | Saber quién juega y que nadie juegue por otro |
| | El historial (todos los eventos aceptados) | Mandárselo a quien entra tarde o perdió algo |
| | La respuesta de cada ticket | No ejecutar dos veces un reintento |
| **Aplicador** | El número de secuencia que espera | Aplicar en orden e ignorar repetidos |
| | Los eventos que llegaron adelantados | Aplicarlos cuando llegue el que falta |

---

## 12. Cómo trabaja cada pieza (pseudocódigo)

### Emisor
```
cuando el Modelo llama una acción (seleccionarPunto, votar, registrarJugador, ...):
    si ya estoy esperando otra:  lanzar "Espera la respuesta del servidor"
    ticket = nuevo id
    mandar COMANDO con el ticket
    repetir hasta 3 veces:
        esperar hasta 2 s (sin congelar la ventana)
        si llegó respuesta: salir
        si no: reenviar el MISMO comando
    si nunca llegó:     lanzar "Sin conexión con el servidor"
    si fue un rechazo:  lanzar Exception(mensaje del servidor)
    si fue aceptado:    regresar normal

cuando llega APLICADOS o ERRORES:
    si trae mi ticket: guardar la respuesta y dejar de esperar
```

### Ejecutor
```
cuando llega un COMANDO:
    si ya respondí este ticket:      reenviar la misma respuesta y terminar
    si es SOLICITAR_HISTORIAL:       mandar el historial desde donde pidió y terminar
    jugador = el que corresponde al buzón que lo mandó
    intentar ejecutarlo en la Partida real
        si salió bien:
            evento = hecho + ticket + siguiente secuencia
            guardarlo en el historial y como respuesta del ticket
            si es un registro: mandarle TODO el historial al nuevo, y a los demás solo este evento
            si no:             mandarlo a todos
        si lanzó excepción:
            rechazo = ticket + mensaje de la excepción
            guardarlo como respuesta del ticket
            mandarlo solo al que lo pidió
```

### Aplicador
```
cuando llega un EVENTO:
    si su secuencia es menor a la que espero:  ignorarlo (repetido)
    guardarlo
    mientras tenga guardado el que espero:
        aplicarlo a la réplica (en el hilo de la ventana)
        avisar APLICADOS (con su ticket)
        esperar el siguiente
    si quedan guardados (hay un hueco):  pedir el historial desde el que falta

temporizador:
    si pasa un rato sin avanzar y falta algo:  pedir el historial
```

---

## 13. Qué NO cambia

| Parte | ¿Cambia? |
|---|---|
| Vista (`JOptionPane`, `try/catch`) | **No** |
| Control | **No** |
| Modelo (incluido el "deshacer" de registro y abandono) | **No** |
| Dominio (`Partida`, excepciones, mensajes) | **No** |
| Mensajería y Red | **No** |

Todo el trabajo nuevo está en **tres clases del EDA**: Emisor, Ejecutor y Aplicador.

---

## 14. Preguntas que te pueden hacer

**¿No es trampa esperar la respuesta, si EDA es asíncrono?**
No. Un **comando** necesita respuesta, porque el usuario tiene que saber si su jugada se aceptó. Para eso existe el patrón *Request-Reply*. Los **eventos**, que son los que van a todos los jugadores, sí viajan sin esperar a nadie (*Publish-Subscribe*). Cada tipo de mensaje usa el patrón que le corresponde.

**¿Qué pasa si el servidor ejecuta la jugada pero la respuesta se pierde?**
El Emisor reintenta con el mismo ticket y el servidor reenvía la respuesta guardada sin volver a ejecutar. Patrón *Idempotent Receiver*.

**¿Cómo sabe el Emisor cuál respuesta es la suya?**
Por el `idSolicitud`. Patrón *Correlation Identifier*.

**¿Cómo se asegura que todas las réplicas queden iguales?**
Todas aplican los **mismos eventos**, en el **mismo orden** (la secuencia), empezando desde el primero (el historial). Una réplica puede ir **atrás** del servidor, pero **nunca adelante**: solo cambia cuando el servidor ya aceptó.

**¿Por qué no se cambió el MVC?**
Porque el Emisor se comporta exactamente como la Partida: regresa o lanza la misma excepción. Para el Modelo, la red es **invisible**.

**¿Qué falta para que funcione?**
La **semilla del orden aleatorio** en `Partida.empezarJuego()`. Sin ella, cada réplica sortea el orden de turnos distinto. Es una decisión pendiente.
