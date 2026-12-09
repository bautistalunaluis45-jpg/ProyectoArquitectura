# Guía de estudio — Arquitectura de Timbiriche en red

Al 9 de diciembre de 2026.

## Panorama

Timbiriche en red es un juego por turnos para 2 a 4 jugadores. Corre en 4 tipos de programa que se comunican solo por mensajes. Una sola **Partida** decide todo, y cada jugador tiene una **copia (réplica)** que se actualiza con lo que la Partida acepta.

| # | Programa (nodo) | Clase `main` | Puerto | Cuántos | Qué hace |
| --- | --- | --- | --- | --- | --- |
| 1 | Directorio Central | `DirectorioCentralMain` | 5000 | 1 | Guía telefónica: traduce un nombre de buzón a IP y puerto |
| 2 | Broker | `MainBroker` | 5500 | 1 | Cartero: recibe cada mensaje y lo reenvía a quienes están suscritos a su tópico |
| 3 | Partida (servidor) | `MainServidor` | 6000 | 1 | Árbitro: aplica las reglas y decide qué jugada vale |
| 4 | Jugador | `MainJugador` | libre (7000 en red) | 2 a 4 | Interfaz Swing (MVC) sobre su réplica de la Partida |

```mermaid
flowchart TB
    J["<b>Nodo Jugador (2 a 4)</b><br/>MVC en Swing + réplica de la Partida<br/>Emisor publica comandos<br/>Aplicador aplica eventos en orden"]
    B["<b>Broker</b><br/>Tópicos COMANDOS, EVENTOS, ERRORES<br/>Reenvía a los suscritos del tópico<br/>Agrega el remitente real"]
    P["<b>Nodo Partida (servidor)</b><br/>Partida real: aplica las reglas<br/>Ejecutor: un comando a la vez<br/>Historial numerado por secuencia"]
    D["<b>Directorio Central</b><br/>buzón → IP:puerto<br/>Avisa altas y bajas<br/>El juego no pasa por aquí"]

    J -- COMANDOS --> B
    B -- "EVENTOS a todos / ERRORES solo a uno" --> J
    B -- COMANDOS --> P
    P -- "EVENTOS numerados / ERRORES con destinatario" --> B
    J -.- D
    B -.- D
    P -.- D
```

Las flechas son mensajes por el Broker; las líneas punteadas, el registro y la búsqueda de nombres en el Directorio, que no lleva tráfico del juego.

Se abren en ese orden. Los nodos no conocen IPs entre sí: se buscan **por nombre** (`BROKER`, `PARTIDA`, `jugador-<UUID>`) en el Directorio.

**El recorrido de una jugada**, en una línea:

> Jugador → (COMANDOS) → Broker → Partida decide → (EVENTOS) → Broker → todos los jugadores

Si la Partida rechaza la jugada, la respuesta va por **ERRORES** y solo al jugador que la mandó.

También existe una **versión local** (`Timbiriche_Arquisofts.main`): una sola Partida en memoria y una ventana por jugador, sin red. Sirve para probar el MVC y el dominio sin Broker ni Directorio.

## Estilos arquitectónicos

El proyecto combina cuatro estilos. Cada uno resuelve un problema distinto, y conviene poder decir cuál y por qué.

| Estilo | Dónde se ve | Qué problema resuelve |
| --- | --- | --- |
| **MVC** | Nodo Jugador: `View`, `Control`, `ModeloPresentacion` | Separa la pantalla (Swing) de la lógica. La Vista solo dibuja, el Control solo traduce clics, el Modelo prepara los datos. |
| **Event-Driven (EDA) con Broker** | Paquete `ModeloJuego.eda` + nodo Broker | Los nodos no se llaman entre sí: publican mensajes en tópicos (`COMANDOS`, `EVENTOS`, `ERRORES`) y el Broker los reparte. Productor y consumidor no se conocen. |
| **Servidor con autoridad + réplicas** | `Ejecutor` (servidor) y `Aplicador` (jugador) | Solo una Partida decide, así no hay dos versiones de la verdad. Cada jugador repite los eventos aceptados en su copia, en el mismo orden, y llega al mismo estado. |
| **Capas** | Juego/Broker → Mensajería → Red | Cada capa solo conoce a la de abajo y por sus interfaces. El juego no sabe de sockets; Mensajería no sabe de Timbiriche. |

### Comando contra evento

Es la distinción más importante de la parte EDA:

- **Comando** = una *petición* («quiero seleccionar el punto 3,4»). La manda un jugador y puede **rechazarse**.
- **Evento** = un *hecho* ya aceptado («Luis seleccionó el punto 3,4»). Lo manda solo la Partida, va **numerado** (`secuencia`) y ya no se discute.

Por eso los comandos van a un solo consumidor (la Partida) y los eventos a todos los jugadores.

## Nodo Jugador

El nodo Jugador es un MVC completo que **lee** de su réplica de la Partida y **escribe** mandando comandos. Nunca cambia la réplica por su cuenta: solo cambia cuando llega un evento aceptado.

### El MVC: una pantalla, un Modelo

| Pantalla | Vista | Control | Modelo |
| --- | --- | --- | --- |
| Registro (nombre y avatar) | `VistaRegistro` | `ControlRegistro` | `ModeloRegistro` |
| Sala de espera y votación para empezar | `VistaLobby` | `ControlLobby` | `ModeloLobby` |
| Tablero | `VistaJuego` | `ControlEjercerTurno` | `ModeloPresentacionJuego` |
| Resultados | `VistaFinal` | `ControlFinal` | `ModeloFinal` |

- **Vista:** dibuja con Swing y recibe solo **DTOs** (`JugadorLobbyDTO`, `LineaDTO`…), nunca objetos del dominio. Se entera de cambios como `ObserverModelo`.
- **Control:** recibe el clic y llama al Modelo. No tiene lógica.
- **Modelo de presentación:** consulta la réplica por una interfaz `…Consulta`, manda acciones por una interfaz `…Acciones`, convierte con `DTOMapper` y avisa a su Vista. Es `ObserverJuego` de la réplica.
- **`Session`:** guarda lo que la Partida no sabe: quién es el jugador de **esta** ventana (`jugadorLocal`), sus colores y si su registro ya se confirmó.

### La parte EDA del jugador

| Clase | Rol | Qué hace |
| --- | --- | --- |
| `Emisor` | Productor | Implementa `IRegistroAcciones`, `ILobbyAcciones` e `IJuegoAcciones`. Convierte cada acción en un comando JSON y lo publica en `COMANDOS`. |
| `Aplicador` | Consumidor de `EVENTOS` | Ordena los eventos por `secuencia` y los repite en la réplica, en el hilo de Swing. Si detecta un hueco, pide el historial. |
| `ReceptorRechazos` | Consumidor de `ERRORES` | Lee el rechazo y se lo pasa a los Modelos como un `Event`. |
| `ConectorJugador` | Puente con Mensajería | Se suscribe en el Broker a `EVENTOS` y `ERRORES`, publica los comandos y reparte lo que llega a su consumidor. |

La clave para la defensa: **los Modelos no saben que hay red**. Reciben las mismas interfaces que en la versión local. En red, la de *Consulta* es la fachada de la réplica y la de *Acciones* es el `Emisor`; en local, las dos son la fachada de la Partida real.

### Confirmación por estado

Cuando el jugador hace algo, el Modelo **no** cambia la pantalla de inmediato. Marca una `Solicitud` pendiente (`SELECCION`, `VOTO`, `ABANDONO`…) y espera:

- Si llega el evento normal (por ejemplo `LINEA_TRAZADA`), refresca desde la réplica.
- Si llega un rechazo y **él** tenía una solicitud pendiente, sabe que el error es suyo y lo muestra. Si no tenía nada pendiente, lo ignora.

### `EnsambladorJugador`: quién arma todo

Es la raíz de composición: el único lugar donde se usa `new` para conectar piezas. En orden:

1. Crea el buzón `jugador-<UUID>`, la réplica (`Partida`) y su `FachadaPartida`.
2. Crea Mensajería y el `ConectorJugador`, y después `Emisor`, `Aplicador` y `ReceptorRechazos`.
3. Crea la `Session`, los 4 Modelos, 4 Controles y 4 Vistas.
4. Suscribe los Modelos a la réplica y a los rechazos (`ModeloRegistro` primero, porque confirma la `Session`), y las Vistas a sus Modelos.
5. Activa el buzón en el Directorio, se suscribe en el Broker, pide el historial y muestra `VistaRegistro`.

## ModeloJuego: el dominio

`ModeloJuego` tiene las reglas del Timbiriche y es **el mismo código** en el servidor y en cada jugador. En el servidor es la Partida real; en el jugador, la réplica.

### Las clases principales

| Clase | Qué es |
| --- | --- |
| `Partida` | Estado y reglas: jugadores, turno, tablero, votación, jugadas. Avisa a sus observadores con un `Event`. Es una clase normal: **no implementa** las interfaces de rol. |
| `FachadaPartida` | Implementa las 7 interfaces de rol y delega en la `Partida`. Es lo único que ven los Modelos de presentación. |
| `Tablero`, `Punto`, `Linea`, `Recuadro`, `Jugada` | El tablero de puntos, las líneas trazadas, los cuadros cerrados y el historial de jugadas. |
| `Jugador`, `Avatar`, `ColorJugador` | Quién juega, con qué avatar y color. |
| `Votacion`, `Voto`, `ResultadoVotacion` | Las dos votaciones: para empezar (en el lobby) y para terminar antes de tiempo (en el juego). |
| `EstadoPartida` | `PREPARANDO` → `EN_CURSO` → `TERMINADA`. |
| `Event` + `ObserverJuego` | Lo que la Partida avisa y quién escucha. |

### Interfaces de rol (separación de interfaces)

Cada pantalla ve solo lo que necesita, separado en *Consulta* (leer) y *Acciones* (pedir algo):

| Pantalla | Consulta | Acciones |
| --- | --- | --- |
| Registro | `IRegistroConsulta`: avatares libres, jugadores | `IRegistroAcciones`: registrarJugador |
| Lobby | `ILobbyConsulta`: votación, jugadores | `ILobbyAcciones`: votar, quitarVoto, abandonar |
| Juego | `IJuegoConsulta`: jugadas, turno, jugadores, selección, votación, dimensión | `IJuegoAcciones`: seleccionarPunto, abandonar, votar, proponerFin |
| Final | `IFinalConsulta`: clasificación, ganadores | — |

Separarlas es lo que permite que en red las *Acciones* las implemente el `Emisor` y las *Consultas* la fachada de la réplica, sin que el Modelo cambie.

### Errores como eventos

La Partida **no lanza excepciones** cuando una regla no se cumple. Avisa con un `Event` cuyo `esRechazo()` es `true`: `NO_ES_TU_TURNO`, `NOMBRE_REPETIDO`, `AVATAR_OCUPADO`, `JUGADA_INVALIDA`, `PARTIDA_COMPLETA`, etc. Así un rechazo viaja por el mismo camino que cualquier evento, y en red el `Ejecutor` lo detecta y lo manda por `ERRORES`.

Los eventos normales solo dicen **qué pasó** (`LINEA_TRAZADA`, `CAMBIO_TURNO`…). Quien los recibe pide los detalles con los `get` de su interfaz de Consulta.

### Reglas que conviene saber

- **Registro:** solo en `PREPARANDO`, máximo 4 jugadores, nombre de 1 a 15 caracteres, sin repetir nombre ni avatar.
- **Inicio:** la partida empieza cuando **todos** los registrados (mínimo 2) votan a favor en el lobby, o en cuanto se registra el **cuarto** jugador. En el lobby no se puede votar en contra.
- **Orden de turnos:** se sortea con `Collections.shuffle(jugadores, new Random(semilla))`. Con la misma semilla y los mismos jugadores, sale el mismo orden en el servidor y en cada réplica.
- **Fin anticipado:** alguien propone terminar y se necesita unanimidad; un voto en contra la tumba.

### Modelo de presentación y DTOs

Los Modelos convierten los objetos del dominio a **DTOs** con `DTOMapper` antes de dárselos a la Vista. Así la Vista no puede llamar métodos de `Partida` ni depender de sus cambios.

## Nodo Partida (servidor)

El nodo Partida no tiene ventanas. Tiene la **Partida real**, el `Ejecutor` que la maneja y el `ConectorPartida` que lo une al Broker. Lo arma `EnsambladorPartida` y se registra en el Directorio con el nombre fijo `PARTIDA`.

### El `Ejecutor`: un comando a la vez

Es el único consumidor de `COMANDOS`. Su método `recibir` es `synchronized`, así que procesa **un comando a la vez** y no hay dos jugadas mezclándose. Según el `tipoEvento` del comando:

| Comando | Qué hace el Ejecutor |
| --- | --- |
| `SOLICITAR_HISTORIAL` | Le manda a ese buzón los eventos desde `desde`, uno por uno, y lo marca como conectado. |
| `REGISTRAR_JUGADOR` | Llama `partida.registrarJugador`. Si se acepta, guarda `buzón → nombre`, agrega el evento al historial y lo difunde. |
| `VOTAR`, `QUITAR_VOTO`, `ABANDONAR`, `PROPONER_FIN`, `SELECCIONAR_PUNTO` | Busca el nombre por el buzón, llama el método de la Partida y, si se acepta, agrega el evento al historial y lo difunde. |

### Cómo sabe si se aceptó

El Ejecutor se suscribe a la Partida como observador. Antes de cada comando pone `rechazo = null`; si durante la llamada la Partida avisa un evento con `esRechazo()`, lo guarda. Al terminar:

- `rechazo == null` → se aceptó: el evento se numera y se publica en `EVENTOS` **sin destinatario** (va a todos).
- `rechazo != null` → se publica en `ERRORES` **con destinatario** = el buzón que lo pidió. No entra al historial.

### Historial y secuencia

Cada evento aceptado recibe un número `secuencia` (1, 2, 3…) y se guarda en `historial`. El evento 1 siempre es `PARTIDA_CREADA` con la **semilla**. Con el historial, un jugador que entra tarde o que perdió un mensaje puede reconstruir la partida exacta.

### Identidad por buzón (nadie juega por otro)

El Ejecutor guarda `jugadorPorBuzon`: `"jugador-3f2a…" → "Luis"`. En cada jugada **ignora el nombre que viene en el JSON** y usa el que corresponde al `remitente`. El `remitente` lo agrega el Broker, no el jugador, así que no se puede falsificar. Un buzón sin jugador registrado recibe `JUGADOR_NO_EXISTE`.

### Dos estructuras que no hay que confundir

| Estructura | Qué guarda | Para qué |
| --- | --- | --- |
| `conectados` | Buzones que ya recibieron el historial | Saber a quién hay que mandarle todo cuando se registra tarde. Incluye a quien solo observa desde la pantalla de registro. |
| `jugadorPorBuzon` | Buzón → nombre del jugador | Saber quién hizo cada jugada. Se borra la entrada al abandonar. |

## Nodo Broker

El Broker es un nodo aparte que **solo reparte mensajes**: no sabe nada de Timbiriche. Lo arma `EnsambladorBroker`, se registra en el Directorio como `BROKER` y crea los tres tópicos al arrancar: `COMANDOS`, `EVENTOS` y `ERRORES`.

### Las tres operaciones

Cada mensaje que le llega trae un campo `operacion` y un `topico`:

| Operación | Qué hace el Broker |
| --- | --- |
| `SUSCRIBIR` | Anota al remitente en la lista de ese tópico (`TablaSuscripciones`). |
| `DESUSCRIBIR` | Lo quita de esa lista. |
| `PUBLICAR` | Le agrega `remitente` al mensaje y lo reenvía (ruteo). |

### Ruteo

- **Sin `destinatario`:** lo reenvía a **todos** los suscritos del tópico. Así se difunde un evento.
- **Con `destinatario`:** lo reenvía **solo** a ese buzón, si está suscrito. Así llegan un rechazo o un historial a un solo jugador.
- **Tópico que no existe:** lo descarta y deja un aviso en el log.

### Quién se suscribe a qué

| Nodo | Publica en | Se suscribe a |
| --- | --- | --- |
| Jugador | `COMANDOS` | `EVENTOS`, `ERRORES` |
| Partida | `EVENTOS`, `ERRORES` | `COMANDOS` |

### El `remitente` (anti-suplantación)

El Broker toma el remitente del sobre de Mensajería, no del JSON, y lo escribe con `JsonMinimo.agregar`, que **reemplaza** el valor si ya venía uno. Si un jugador tramposo pone `"remitente": "jugador-otro"`, el Broker lo pisa con el verdadero. Por eso el `Ejecutor` puede confiar en él.

Del otro lado, `ConectorPartida` solo acepta mensajes cuyo remitente sea `BROKER`: nadie puede saltarse al Broker y mandarle comandos directo a la Partida.

### Cuando un buzón se va

El Broker es observador del Directorio (`IObservadorBuzones`). Cuando un buzón se da de baja, `buzonDesactivado` lo quita de **todos** los tópicos para no seguir mandándole mensajes.

## Directorio Central, Mensajería y Red (lo mínimo)

Estos tres componentes son la **infraestructura de comunicación**. El juego y el Broker no ven sockets ni IPs: solo usan la interfaz `IMensajeria`.

| Componente | Qué hace, en una frase | Con quién habla |
| --- | --- | --- |
| **Directorio Central** | Guarda `buzón → IP:puerto` de cada nodo vivo y avisa a todos cuando un buzón se registra o se da de baja. | Con la Mensajería de cada nodo. Directamente con Red, sin Mensajería. |
| **Mensajería** | Da a cada nodo un **buzón con nombre**: enviar un texto a un nombre y recibir los que le llegan. Pregunta al Directorio dónde está cada nombre. | Con el Directorio y con Red. La usan el Jugador, la Partida y el Broker. |
| **Red** | Lleva bytes por TCP: serializa, abre el socket, envía y recibe. | Solo con Mensajería y con el Directorio. |

### Lo que el juego usa de Mensajería

| Método o interfaz | Para qué lo usan los conectores y el Broker |
| --- | --- |
| `crearMensaje(destinatario, contenido)` + `enviarMensaje(m)` | Mandar un JSON al buzón `BROKER` (o, desde el Broker, a un jugador). |
| `IReceptorMensajes.recibirMensaje(m)` | Recibir lo que llega. `m.getRemitente()` es el buzón que lo mandó. |
| `iniciar()` / `activarBuzon()` / `detener()` | Arrancar, registrarse en el Directorio y darse de baja al cerrar. |
| `IObservadorBuzones.buzonRegistrado` / `buzonDesactivado` | Enterarse de que el Broker (u otro buzón) apareció o se fue. |

### Por qué importan para la arquitectura

- **Nadie conoce IPs ajenas.** Cada `.config` solo dice la IP propia y la del Directorio; al Broker se le encuentra por el nombre `BROKER`.
- **Re-suscripción automática.** Si el Broker se reinicia, el Directorio avisa `buzonRegistrado("BROKER")` y los conectores vuelven a suscribirse solos.
- **Limpieza.** Si un buzón muere, el Directorio avisa `buzonDesactivado` y el Broker lo saca de los tópicos.
- **Dependencias por Maven.** Red y Mensajería se instalan como `.jar` (`mvn install`). El juego y el Broker declaran solo Mensajería; Red llega como dependencia transitiva y nunca se importa directamente.

## Flujos paso a paso

Si entiendes estos seis recorridos, entiendes el proyecto. En todos, el jugador nunca le habla directo a la Partida: siempre pasa por el Broker.

### 1. Arranque

1. **Directorio** abre el puerto 5000.
2. **Broker** se registra como `BROKER` y crea `COMANDOS`, `EVENTOS` y `ERRORES`.
3. **Partida** crea la `Partida` con una semilla al azar. El `Ejecutor` guarda el evento 1, `PARTIDA_CREADA` con esa semilla. Se registra como `PARTIDA` y se suscribe a `COMANDOS`.
4. **Cada Jugador** crea su buzón `jugador-<UUID>` y su réplica, se suscribe a `EVENTOS` y `ERRORES`, y publica `SOLICITAR_HISTORIAL desde=1`.
5. El Ejecutor le manda el historial. El `Aplicador` aplica `PARTIDA_CREADA`: la réplica toma la **misma semilla** que el servidor (`fijarSemilla`). Aparece `VistaRegistro`.

### 2. Registro

1. El usuario escribe nombre y elige avatar. `ControlRegistro` → `ModeloRegistro`, que guarda el nombre en la `Session` **sin confirmar**.
2. `Emisor` publica `REGISTRAR_JUGADOR` en `COMANDOS`. El Broker le agrega el `remitente` y se lo pasa a la Partida.
3. El Ejecutor llama `partida.registrarJugador`. Se acepta: guarda `buzón → nombre` y difunde el evento con su `secuencia`.
4. Todos los Aplicadores lo repiten en su réplica, que avisa `JUGADOR_REGISTRADO` a sus Modelos.
5. En la ventana de quien se registró, `ModeloRegistro` ve que su nombre ya está en la lista: **confirma** la `Session` y pasa al lobby. En las demás ventanas solo se actualiza la lista.

### 3. Jugada aceptada (seleccionar un punto)

1. Clic en el tablero → `ControlEjercerTurno` → `ModeloPresentacionJuego`, que marca `Solicitud.SELECCION` como pendiente.
2. `Emisor` publica `SELECCIONAR_PUNTO` con `x` y `y`.
3. El Ejecutor usa el **nombre del buzón**, no el del JSON, y llama `partida.seleccionarPunto`.
4. Sin rechazo: el evento se numera y va a todos por `EVENTOS`.
5. Cada réplica lo repite y avisa `PUNTO_SELECCIONADO` o, si es el segundo punto, `LINEA_TRAZADA` y `CAMBIO_TURNO`. Los Modelos refrescan desde la réplica y las Vistas se repintan.

### 4. Jugada rechazada

1. Igual que la anterior hasta el paso 3, pero la Partida avisa `NO_ES_TU_TURNO`.
2. El Ejecutor publica en `ERRORES` con `destinatario` = el buzón del jugador. No entra al historial.
3. El Broker se lo entrega solo a ese jugador. `ReceptorRechazos` lo convierte en `Event` y lo pasa a los Modelos.
4. Solo el Modelo que tenía una `Solicitud` pendiente lo toma como suyo y muestra el mensaje. Los demás lo ignoran.

### 5. Entrar tarde o perder un evento

1. Un jugador que abre la ventana a media partida pide `SOLICITAR_HISTORIAL desde=1` y recibe todos los eventos, en orden.
2. El `Aplicador` lleva la cuenta `esperado`. Si llega la secuencia 8 cuando esperaba la 7, guarda la 8 en `adelantados` y pide el historial desde 7.
3. Los duplicados (secuencia menor que `esperado`) se descartan.
4. Resultado: todas las réplicas aplican los mismos eventos en el mismo orden y llegan al mismo estado.

### 6. Abandonar

1. El jugador pulsa abandonar → `Emisor` publica `ABANDONAR`.
2. El Ejecutor llama `partida.abandonar`, difunde el evento y **borra** la entrada `buzón → nombre`. El buzón sigue conectado y podría volver a registrarse.
3. Cada réplica quita al jugador. Si con eso queda uno solo en juego, la Partida termina y todos pasan a resultados.

## Decisiones clave y preguntas probables

| Decisión | Por qué | Alternativa descartada |
| --- | --- | --- |
| Una Partida con autoridad + réplicas | Hay una sola verdad; las réplicas solo repiten hechos aceptados | Que cada jugador decida y se pongan de acuerdo: dos jugadas simultáneas darían estados distintos |
| Comandos y eventos separados | Un comando puede fallar, un evento no. Separarlos deja claro quién decide | Mandar el estado completo tras cada jugada: más datos y sin historial |
| Broker como nodo propio | Productores y consumidores no se conocen; se pueden sumar jugadores sin tocar la Partida | Que la Partida le mande a cada jugador directo: tendría que llevar la lista de destinos |
| Errores como eventos | Un rechazo viaja igual que un hecho y llega al Modelo correcto | Excepciones: no cruzan la red y obligan a `try/catch` en la Vista |
| Semilla en el primer evento | El sorteo de turnos sale igual en todas las réplicas sin mandar el orden | Mandar la lista ordenada: otro tipo de evento y otra cosa que sincronizar |
| Identidad por buzón | El nombre lo pone el Ejecutor según el `remitente`; nadie juega por otro | Confiar en el nombre del JSON: cualquiera podría suplantar |
| `FachadaPartida` con interfaces de rol | Cada Modelo ve solo lo suyo; en red las Acciones las cambia el `Emisor` sin tocar el Modelo | Que `Partida` implemente las interfaces: la fachada sobraría y el dominio quedaría atado a la UI |
| Ensambladores | Un solo lugar crea y conecta todo; las clases no hacen `new` de sus dependencias | Que cada clase cree lo que usa: imposible cambiar local por red |

### Preguntas que te pueden hacer

**¿Por qué el jugador tiene una copia de la Partida si el servidor ya la tiene?**
Para pintar la pantalla sin preguntarle al servidor cada vez. La réplica solo cambia con eventos aceptados, así que nunca se adelanta ni contradice al servidor.

**¿Qué pasa si dos jugadores mandan una jugada al mismo tiempo?**
El `Ejecutor` es `synchronized`: procesa una y después la otra. La segunda se evalúa con el estado ya cambiado y probablemente se rechaza con `NO_ES_TU_TURNO`.

**¿Cómo garantizan que todas las réplicas queden iguales?**
Mismo código de dominio, misma semilla, mismos eventos en el mismo orden (`secuencia`). Si falta uno, el `Aplicador` pide el historial.

**¿Puede un jugador hacer trampa mandando un JSON con otro nombre?**
No. El Ejecutor ignora el nombre del JSON y usa el del buzón. El buzón lo escribe el Broker desde el sobre de Mensajería y pisa cualquier `remitente` falso.

**¿Dónde está el patrón Observer?**
En dos niveles: la `Partida` avisa a los Modelos (`ObserverJuego`) y los Modelos avisan a las Vistas (`ObserverModelo`).

**¿Para qué sirve la fachada si solo delega?**
Para que los Modelos dependan de interfaces pequeñas y no de `Partida`. Sin ella, cada Modelo vería todos los métodos del dominio.

**¿Por qué el Broker no sabe de Timbiriche?**
Para que sea reutilizable y no cambie cuando cambian las reglas. Solo conoce `operacion`, `topico`, `destinatario` y `remitente`.

**¿Qué pasa si se reinicia el Broker?**
Al volver se registra en el Directorio, que avisa a todos; los conectores reciben `buzonRegistrado("BROKER")` y se vuelven a suscribir. Lo que se haya mandado mientras estaba caído se pierde, pero el `Aplicador` lo recupera con el historial cuando detecta el hueco.

## Limitaciones y autoevaluación

Es mejor reconocer estas limitaciones antes de que las encuentren. Todas son conocidas y tienen explicación.

| Limitación | Por qué pasa | Cómo se resolvería |
| --- | --- | --- |
| Si un jugador se cae de golpe, no se le saca de la partida | `Ejecutor.jugadorDesconectado` existe, pero `ConectorPartida.buzonDesactivado` todavía no lo llama | Que el conector avise al Ejecutor cuando el Directorio da de baja un buzón de jugador |
| Una partida por arranque del servidor | La `Partida` no tiene un método para reiniciarse | Crear una Partida y un historial nuevos al terminar |
| Todo vive en memoria | Historial y `jugadorPorBuzon` no se guardan en disco | Persistir el historial; con él se reconstruye todo |
| Un comando perdido no se reintenta | El `Emisor` publica y no espera acuse | Reintentar si la `Solicitud` pendiente no se resuelve a tiempo |
| Cerrar la ventana = perder al jugador | El buzón es un UUID nuevo cada vez | Un identificador estable guardado en disco |
| El Directorio tiene su propia copia del protocolo | No depende de Mensajería para evitar un ciclo | Un módulo común solo con el formato del mensaje |

### Preguntas para repasar

Contesta sin mirar el documento. Si te atoras, vuelve a la sección indicada.

- [ ] ¿Qué diferencia hay entre un comando y un evento, y quién publica cada uno? *(Estilos)*
- [ ] ¿En qué orden se abren los 4 programas y por qué ese orden? *(Panorama, Flujo 1)*
- [ ] ¿Qué dos interfaces recibe cada Modelo y quién las implementa en local y en red? *(Nodo Jugador)*
- [ ] ¿Cómo sabe el Ejecutor si la Partida aceptó o rechazó un comando? *(Nodo Partida)*
- [ ] ¿Qué hace el Broker con un mensaje que trae `destinatario` y con uno que no? *(Nodo Broker)*
- [ ] ¿Por qué nadie puede jugar con el nombre de otro? *(Nodo Partida, Nodo Broker)*
- [ ] ¿Cómo llega la misma semilla a todas las réplicas y para qué sirve? *(Flujo 1, ModeloJuego)*
- [ ] ¿Qué hace el `Aplicador` si llega la secuencia 9 cuando esperaba la 7? *(Flujo 5)*
- [ ] ¿Cómo sabe una ventana que un rechazo es suyo y no de otro jugador? *(Nodo Jugador, Flujo 4)*
- [ ] ¿Por qué `Partida` ya no implementa las interfaces de rol? *(ModeloJuego, Decisiones)*
- [ ] ¿Qué parte del sistema conoce las IPs y cuál solo nombres? *(Directorio, Mensajería y Red)*
- [ ] ¿Qué pasa hoy si un jugador cierra el programa a la fuerza? *(Limitaciones)*
