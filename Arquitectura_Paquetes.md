# Timbiriche en red: paquetes y clases

> Descripción hecha **a partir del código** (no del diagrama), al 2026-12-01.
> Para cada paquete: qué responsabilidad tiene. Para cada clase: cuál es su objetivo.

---

## 0. Vista general

El sistema son **cuatro tipos de nodo** que se comunican por TCP (más un modo local sin red):

| Programa | Proyecto | Clase de arranque | Qué es |
|---|---|---|---|
| Directorio Central | `Componentes/directorio-central` | `directorio.DirectorioCentralMain` | Sabe qué buzones existen y en qué IP/puerto están |
| Broker | `Componentes/broker` | `broker.MainBroker` | Ruteador **genérico** por tópico: recibe SUSCRIBIR/DESUSCRIBIR/PUBLICAR y reenvía a los suscritos. Sus tópicos los crea su Ensamblador |
| Partida (nodo central) | `Componentes/Timbiriche_Arquisofts_final_final` | `MainServidor` | Tiene la **Partida real**; única autoridad del juego |
| Jugador (uno por persona) | `Componentes/Timbiriche_Arquisofts_final_final` | `MainJugador` | Ventanas del juego (MVC) sobre una **réplica** de la Partida |
| (modo local, sin red) | `Componentes/Timbiriche_Arquisofts_final_final` | `Timbiriche_Arquisofts` | Varias ventanas sobre una sola Partida, en un solo proceso |

Ningún nodo tiene un broker local. Cada nodo conoce solo su IP/puerto y los del Directorio (su `.config`); al Broker lo encuentra **por nombre** (`BROKER`) en el Directorio. Una jugada viaja **Jugador → Broker → Partida → Broker → Jugadores**.

Capas, de arriba hacia abajo, en el nodo jugador:

```
 View ─▶ Control ─▶ Model ─(acciones)──▶ eda.jugador.Emisor ──┐ COMANDOS
                      ▲   └(consultas)─▶ Dominio (réplica)    ▼
                      │                      ▲         eda.jugador.ConectorJugador ─ Mensajería ─ Red ─▶ NodoBroker
                      │        eda.jugador.Aplicador ◀─ EVENTOS ─┤
                      └── eda.jugador.ReceptorRechazos ◀─ ERRORES ┘
```

En el nodo Partida: `NodoBroker ─COMANDOS─▶ ConectorPartida ─▶ eda.central.Ejecutor ─▶ Dominio (Partida real)`, y las respuestas salen por el mismo Conector al Broker: `EVENTOS` sin destinatario (a todos los suscritos), `ERRORES` e historial con `destinatario` (solo a ese jugador).

---

## 1. Proyecto del juego (`Timbiriche_Arquisofts_final_final`)

### 1.1 `com.mycompany.timbiriche_arquisofts` — puntos de entrada

| Clase | Objetivo |
|---|---|
| `MainServidor` | Arranca el nodo Partida. Argumento: la ruta de su `.config` (por omisión `config/partida.config`). |
| `MainJugador` | Arranca un jugador (una ventana). Argumento: la ruta de su `.config` (por omisión `config/jugador.config`); con `nodo.puerto=0` busca un puerto libre para poder abrir varios jugadores en la misma máquina. |
| `Timbiriche_Arquisofts` | Modo **local**: una sola `Partida` compartida y un MVC por jugador, sin red ni EDA. Útil para probar el juego aislado. |

### 1.2 `ensamblador` — raíces de composición

Crean todos los objetos y los conectan. Después de arrancar no intervienen.

| Clase | Objetivo |
|---|---|
| `ConfiguracionRed` | (record) Dónde escucha el nodo y dónde está el Directorio. Constante `BUZON_BROKER = "BROKER"` (el nombre, no la dirección). `leer(ruta)` la carga de un `.config` (`nodo.ip`, `nodo.puerto`, `directorio.ip`, `directorio.puerto`); arma la configuración de Mensajería y ofrece `puertoLibre()`. |
| `EnsambladorPartida` | Arma el nodo Partida: `Partida` real (semilla al azar), Mensajería con el buzón `"PARTIDA"` (`BUZON_PARTIDA`), `ConectorPartida` y `Ejecutor`. Registra el conector como receptor y observador de buzones, arranca y se suscribe a COMANDOS. Al cerrar, da de baja el buzón. |
| `EnsambladorJugador` | Arma el nodo jugador: réplica + `FachadaPartida`, Mensajería con un buzón único (`jugador-<UUID>`), `ConectorJugador`, `Emisor`, `Aplicador`, `ReceptorRechazos` y el MVC completo. Respeta el orden de suscripción (`ModeloRegistro` primero) y que `Aplicador` y `ReceptorRechazos` usen el mismo hilo de Swing. |
| `Ensamblador` | Arma el modo local: un MVC por jugador conectado directamente a la `Partida`. |

### 1.3 `Dominio` — reglas del juego

No sabe nada de Swing, de la red ni del EDA. Avisa lo que pasa con `ObserverDominio` y el enum `Event`, incluidos los **rechazos** (en lugar de lanzar excepciones).

**Coordinación y puerta de entrada**

| Clase | Objetivo |
|---|---|
| `Partida` | Coordina todo el juego: registro, votación del lobby, turnos, jugadas, votación para terminar, abandono, resultados. Valida cada acción y, si no procede, **notifica un Event de rechazo**. Tiene una **semilla** para que el sorteo de turnos sea igual en el servidor y en las réplicas (`Partida(long)`, `getSemilla`, `fijarSemilla`, `empezarJuego(long)`). |
| `FachadaPartida` | Implementa las mismas interfaces de rol que `Partida` y solo delega en ella. En `EnsambladorJugador` es lo que los Modelos usan para consultar la réplica. Queda lista para el pendiente de traducir a DTO (`Pendientes.md`, punto 7). |

**Interfaces de rol** (cada Modelo recibe solo las de su pantalla, separadas en lectura y escritura)

| Interfaz | Objetivo |
|---|---|
| `IRegistroConsulta` | Avatares disponibles y lista de jugadores (para saber si el registro aceptado es el mío). |
| `IRegistroAcciones` | `registrarJugador`. |
| `ILobbyConsulta` | Jugadores y votación del lobby. |
| `ILobbyAcciones` | `votar`, `quitarVoto`, `abandonar`. |
| `IJuegoConsulta` | Jugadas, jugador en turno, jugadores, punto seleccionado, última jugada, votación, resultado de la votación, dimensión. |
| `IJuegoAcciones` | `seleccionarPunto`, `abandonar`, `votar`, `proponerFin`. |
| `IFinalConsulta` | Clasificación y ganadores. (El rol Final no tiene acciones.) |

**Entidades y valores**

| Clase | Objetivo |
|---|---|
| `Tablero` | La cuadrícula: genera puntos, líneas y recuadros; dice qué destinos tiene un punto (`seleccionarPunto`), traza líneas (`jugarLinea`) y si ya está completo. |
| `Punto` | Una intersección del tablero (fila, columna). |
| `Linea` | Une dos puntos; sabe su orientación, qué jugador la trazó y qué recuadros toca. |
| `Recuadro` | Un cuadro formado por cuatro líneas; sabe si está cerrado y quién es su dueño. |
| `Jugada` | Una línea trazada por un jugador y los recuadros que cerró con ella. |
| `PuntoSeleccionado` | El punto que eligió el jugador en turno y las líneas que puede trazar desde ahí. |
| `Jugador` | Nombre, color lógico, avatar y puntaje. |
| `Votacion` | Guarda los votos y decide el resultado (para empezar desde el lobby y para terminar la partida). |
| `Avatar` | (enum) TORTUGA, DELFIN, LOBO, OSO. |
| `ColorJugador` | (enum) Color **lógico** COLOR_1..COLOR_4; cada jugador lo pinta según su esquema. |
| `EstadoPartida` | (enum) PREPARANDO, EN_CURSO, TERMINADA. *(VOTANDO está declarado pero no se usa.)* |
| `Orientacion` | (enum) HORIZONTAL, VERTICAL. |
| `Voto` | (enum) FAVOR, EN_CONTRA. |
| `ResultadoVotacion` | (enum) GANO_A_FAVOR, GANO_EN_CONTRA, EMPATE, EN_PROCESO, SIN_JUGADORES, SIN_VOTACION. |

### 1.4 `eventos`

| Clase | Objetivo |
|---|---|
| `Event` | Lo que viaja por el observer: **hechos** del dominio (JUGADOR_REGISTRADO, LINEA_TRAZADA, CAMBIO_TURNO…), un evento entre modelos (RESULTADOS_SOLICITADOS) y **rechazos** (NOMBRE_REPETIDO, NO_ES_TU_TURNO, YA_VOTASTE…, 18 en total). `esRechazo()` distingue unos de otros. Solo dice *qué* pasó; el detalle se consulta con los get. |

### 1.5 `Model` — estado de cada pantalla

Cada jugador tiene sus propios Modelos. Escuchan al dominio, releen lo que cambió, lo convierten a DTO y avisan a su Vista. Un comando es una **solicitud**: no se supone que se aceptó hasta que llega el evento.

| Clase | Objetivo |
|---|---|
| `ModeloRegistro` | Pantalla de registro. Guarda los avatares libres. Es el único que da de **alta y baja** al jugador en la `Session`: pide el registro sin confirmarlo, lo confirma si su nombre y avatar aparecen en la lista, y lo limpia si llega un rechazo. **Debe suscribirse primero.** |
| `ModeloLobby` | Sala de espera. Lista de jugadores con su voto. Maneja `votar`, `quitarVoto` y `abandonar` como solicitudes; reconoce cuándo se aceptaron por el estado del dominio. |
| `ModeloJuego` | Pantalla de partida: panel de jugadores, tablero, selección y votación para terminar. Maneja `seleccionarPunto`, `proponerFin`, `votarFin` y `abandonarJuego` como solicitudes. Al terminar la partida avisa RESULTADOS_SOLICITADOS. |
| `ModeloFinal` | Pantalla de resultados. No escucha al dominio sino a `ModeloJuego`; cuando le toca, arma la clasificación. |
| `Session` | Quién es este jugador, su esquema de colores y si el dominio ya **confirmó** su registro (`registroPendiente`, `limpiar`). |
| `SessionConsulta` | Vista de solo lectura de la Session. |
| `Solicitud` | (enum) La solicitud pendiente de un Modelo (NINGUNA, SELECCION, VOTO, QUITAR_VOTO, PROPUESTA, ABANDONO). Sirve para saber si un rechazo es **mío**. |
| `DTOMapper` | Convierte entidades del dominio a DTO, agregando lo que depende del jugador (`esTu`, colores reales). |
| `EsquemaColores` | (enum) Paletas AQUA_POP, PACIFIC, NEON: convierten `ColorJugador` en `java.awt.Color`. |
| `ObserverDominio` | Contrato con que el dominio (o el EDA) avisa a los Modelos. |
| `ObserverModelo` | Contrato con que un Modelo avisa a sus Vistas (y `ModeloJuego` a `ModeloFinal`). |
| `IConsultaRegistro` | Lo que la Vista de registro puede leer: avatares libres y si ya estoy registrado. |
| `IConsultaLobby` | Lo que la Vista del lobby puede leer: jugadores y si estoy activo. |
| `IConsultaJuego` | Lo que la Vista de juego puede leer; une las tres siguientes. |
| `IConsultaJugadores` | Panel de jugadores: jugador en turno y lista. |
| `IConsultaTablero` | Tablero: turno, jugadas, última jugada, selección y dimensión. |
| `IConsultaVotacion` | Estado de la votación para terminar. |
| `IConsultaFinal` | Resultados finales. |

### 1.6 `Control`

Traducen lo que hace el usuario en una llamada al Modelo. No tienen lógica propia.

| Clase | Objetivo |
|---|---|
| `ControlRegistro` | `manejarRegistro(nombre, avatar, colores)`. |
| `ControlLobby` | `votar`, `quitarVoto`, `solicitarAbandono`. |
| `ControlEjercerTurno` | `seleccionarPunto`, `solicitarVotacion`, `votarFin`, `verResultados`, `solicitarAbandono`. |
| `ControlFinal` | `salir`. |

### 1.7 `View` — pantallas Swing

Solo muestran lo que el Modelo ya guardó (DTO) y mandan las acciones al Control. Se muestran u ocultan solas según los eventos.

| Clase | Objetivo |
|---|---|
| `VistaRegistro` | Nombre, avatar y esquema de colores. Muestra el rechazo del registro (`JOptionPane`) cuando le llega el evento. |
| `VistaLobby` | Sala de espera con los jugadores y sus votos; muestra los rechazos de sus acciones. |
| `VistaJuego` | Ventana de partida; alterna entre tablero, votación y confirmación de abandono (`CardLayout`); muestra los rechazos. |
| `VistaFinal` | Resultados: ganadores en tarjeta grande y el resto en tarjetas pequeñas. |
| `TableroPanel` | Dibuja puntos, líneas y recuadros, y convierte el clic en `seleccionarPunto`. |
| `PanelJugadores` | Columna con la tarjeta de cada jugador. |
| `TarjetaJugadorPanel` | Tarjeta de un jugador (avatar, nombre, puntaje, turno). |
| `PanelVotacion` | Votación para terminar: en curso, terminada por acuerdo o rechazada. |
| `PanelAbandono` | Confirmación para abandonar la partida. |
| `PanelMensaje` | Base de los paneles de aviso que ocupan toda la ventana. |
| `AvatarCirculo` | Avatar dentro de un círculo del color del jugador (con estrella para ganadores). |
| `RecursosAvatar` | Carga y escala las imágenes de los avatares (con caché y una imagen por defecto). |
| `MensajesError` | Traduce cada Event de rechazo al texto que ve el usuario. |

### 1.8 `dto` — datos ya listos para pintar

Inmutables; no tienen lógica. Llevan los datos que dependen del jugador (`esTu`, `java.awt.Color`).

| Clase | Objetivo |
|---|---|
| `JugadorPanelDTO` | Jugador en el panel de partida (nombre, puntaje, esTu, enTurno, color, avatar). |
| `JugadorLobbyDTO` | Jugador en el lobby (nombre, color, ya votó, esTu, avatar). |
| `JugadorFinalDTO` | Jugador en resultados (puesto, ganador, puntaje…). Los empatados comparten puesto. |
| `JugadorTableroDTO` | Color del jugador en turno y si soy yo (para el marco del tablero). |
| `JugadaDTO` | Línea trazada, recuadros cerrados, color e inicial del jugador. |
| `LineaDTO`, `PuntoDTO`, `RecuadroDTO` | Coordenadas para dibujar. |
| `SeleccionDTO` | Punto seleccionado, destinos posibles y color. |
| `VotacionDTO` | Resultado, votos a favor y en contra (anónimos) y si ya voté. |

### 1.9 `eda` — lo común del Event-Driven (lo usan los dos nodos)

| Clase | Objetivo |
|---|---|
| `Topicos` | (enum) Tópicos que los nodos conocen de antemano: COMANDOS (jugador → partida), EVENTOS (partida → todos), ERRORES (partida → el que pidió). Deben coincidir con `EnsambladorBroker.TOPICOS`. |
| `IPublisher` | Lo único que conoce un productor: `publicar(topico, mensaje)`. |
| `IConsumer` | Lo que implementa un consumidor: `recibir(topico, mensaje)`. |
| `Json` | Utilidad para objetos JSON planos: `vacio`, `agregar` (reemplaza si existe), `extraer`, `extraerNumero`, `tiene`, `escapar`. |
| `TipoEvento` | (enum) Valor de `tipoEvento`: las acciones del juego, PARTIDA_CREADA (lleva la semilla), SOLICITAR_HISTORIAL y RECHAZO. Un comando y su evento usan el mismo tipo; el evento además trae `secuencia`. |
| `Campos` | Nombres de los campos del JSON en un solo lugar. Los del protocolo con el Broker: `operacion`, `topico`, `destinatario` (opcional) y `remitente` (lo pone el Broker). |

### 1.10 `eda.jugador` — EDA del nodo jugador

| Clase | Objetivo |
|---|---|
| `ConectorJugador` | Conexión **fija** con el NodoBroker (no es un broker: no tiene lista de consumidores). `iniciar()` manda SUSCRIBIR de EVENTOS y ERRORES; `publicar` manda PUBLICAR al buzón `BROKER`; al recibir: EVENTOS → `Aplicador`, ERRORES → `ReceptorRechazos`. Como `IObservadorBuzones`, se vuelve a suscribir cuando el Directorio anuncia al `BROKER`. |
| `Emisor` | **Productor.** Para los Modelos ocupa el lugar de la Partida (implementa las interfaces de acciones), pero publica un COMANDO (sin destinatario) y regresa de inmediato. |
| `Aplicador` | **Consumidor de EVENTOS** y el único que cambia la réplica. Aplica los eventos **en orden de secuencia**: ignora repetidos, guarda adelantados y pide el historial si hay un hueco; además lo pide cada cierto tiempo para recuperar el último evento perdido. Aplica la semilla del servidor (PARTIDA_CREADA). |
| `ReceptorRechazos` | **Consumidor de ERRORES.** Convierte el rechazo en el `Event` correspondiente y avisa a los Modelos por su `ObserverDominio`, sin tocar la réplica. Usa el mismo hilo que el Aplicador para conservar el orden. |

### 1.11 `eda.central` — EDA del nodo central

| Clase | Objetivo |
|---|---|
| `ConectorPartida` | Conexión **fija** con el NodoBroker. `iniciar()` manda SUSCRIBIR de COMANDOS; al recibir COMANDOS llama al `Ejecutor`; `publicar` manda PUBLICAR al `BROKER`. Se vuelve a suscribir cuando el Directorio anuncia al `BROKER`. |
| `Ejecutor` | **Consumidor de COMANDOS y única autoridad.** Identifica al jugador por su buzón (el `remitente` que puso el Broker, no el nombre del JSON), ejecuta sobre la Partida real y, si se aceptó, arma el evento, le da su secuencia, lo guarda en el historial y lo difunde; si se rechazó, manda ERRORES solo al remitente. Atiende `SOLICITAR_HISTORIAL` (también a quien aún no se registra), manda el historial completo a quien entra tarde y tiene `jugadorDesconectado(buzon)` para cuando Mensajería avise bajas. |

---

## 2. Componente Mensajería (`Componentes/mensajeria`)

Entrega mensajes entre **buzones** con nombre, sin que el cliente conozca IPs ni puertos. La usan los Conectores del juego y el Broker.

| Paquete | Clases | Objetivo |
|---|---|---|
| `mensajeria.contratos` | `IMensajeria`, `IMensajeCliente`, `IReceptorMensajes`, `IObservadorBuzones` | Lo único que ve el cliente: iniciar/detener, crear y enviar mensajes, activar/desactivar su buzón, registrar receptores y observadores de altas/bajas de buzones (`buzonRegistrado`, `buzonDesactivado`). |
| `mensajeria.servicio` | `Mensajeria`, `MensajeriaFactory`, `ConfiguracionMensajeria` | Fachada del componente, fábrica que conecta todas las piezas internas y parámetros del nodo. |
| `mensajeria.salida` | `Dispatcher`, `Sender`, `DispatcherConTimeout`, `Buzon`, `PingAlive` | Valida el destinatario y asigna la dirección física, envía en un solo hilo, limita el tiempo de envío, activa/desactiva el buzón en el Directorio y manda los ALIVE periódicos. |
| `mensajeria.entrada` | `ReceptorMensajes`, `Handler`, `BuzonCliente`, `Administrador` | Recibe de la red, separa mensajes NORMAL (al cliente) de ADMINISTRACIÓN (altas y bajas del directorio) y los entrega en el hilo `Handler`. |
| `mensajeria.directorio` | `DirectorioLocal` | Copia local de nombre de buzón → IP/puerto, que mantiene al día el Directorio Central. Avisa cada alta y baja a los `IObservadorBuzones`. |
| `mensajeria.comunes` | `ColaMensajes` | Cola concurrente con observadores (entrada y salida). |
| `mensajeria.interno` | `IMensajeriaInterna`, `IConsultaDirectorio`, `IActualizacionDirectorio`, `IObservadorCola` | Contratos entre piezas internas. |
| `mensajeria.modelo` | `Mensaje`, `MensajeJson`, `JsonMinimo`, `EntradaDirectorio`, `DireccionFisica`, `TipoMensaje`, `AccionAdministrativa` | El mensaje y su formato de transporte. |
| `juego` | `ClienteMensajeria`, `NodoDemo` | Demostración previa al EDA. **No se usa**: su lugar lo ocupan los Conectores. |

## 2b. Componente Broker (`Componentes/broker`)

Nodo de red aparte, con su propia Mensajería. **No conoce el juego**: no tiene tópicos escritos en su código ni lee `tipoEvento`.

| Paquete | Clases | Objetivo |
|---|---|---|
| `broker` | `MainBroker`, `ConfiguracionBroker`, `EnsambladorBroker` | Arranque (lee `config/broker.config`: `nodo.*` y `directorio.*`). El Ensamblador crea Mensajería con el buzón `"BROKER"` y **da de alta los tópicos** (`TOPICOS = {COMANDOS, EVENTOS, ERRORES}`) antes de activar el buzón: es el único lugar donde se crean. |
| `broker.ruteo` | `Broker`, `TablaSuscripciones` | `Broker` es `IReceptorMensajes` e `IObservadorBuzones`: SUSCRIBIR/DESUSCRIBIR actualizan la tabla tópico → buzones; PUBLICAR agrega `remitente` (el buzón que lo mandó) y reenvía al `destinatario` si viene, o a todos los suscritos. Tópico inexistente: se descarta. Si el Directorio da de baja un buzón, se quitan sus suscripciones. |
| `broker.protocolo` | `OperacionBroker`, `CamposBroker`, `JsonMinimo` | El protocolo: SUSCRIBIR, DESUSCRIBIR, PUBLICAR, los nombres de campo y lo mínimo de JSON para leerlos. |

## 3. Componente Directorio Central (`Componentes/directorio-central`)

Programa aparte que lleva el registro de buzones activos y avisa a todos los nodos de altas y bajas.

| Paquete | Clases | Objetivo |
|---|---|---|
| `directorio` | `DirectorioCentralMain` | Arranca el Directorio. Argumento: la ruta de su `.config` (por omisión `config/directorio.config`, con `127.0.0.1:5000`); lo lee `ConfiguracionDirectorioCentral.leer(ruta)`. |
| `directorio.servicio` | `DirectorioCentral`, `DirectorioCentralFactory`, `ConfiguracionDirectorioCentral` | Fachada, fábrica y parámetros (tiempo máximo sin ALIVE, intervalo de revisión). |
| `directorio.administracion` | `ReceptorDirectorio`, `ManejadorAdministracion`, `NotificadorMensajeria`, `DispatcherConTimeout` | Recibe REGISTRAR / DESACTIVAR / ALIVE, actualiza el registro, sincroniza al buzón nuevo y avisa altas y bajas a todos. |
| `directorio.registro` | `RegistroBuzones`, `RegistroBuzon` | Tabla de buzones activos con la hora de su último ALIVE. |
| `directorio.monitor` | `MonitorAlive` | Da de baja los buzones que dejaron de mandar ALIVE. |
| `directorio.contratos` | `IDirectorioCentral`, `IRegistroBuzones`, `IMensajeCliente` | Contratos del componente. |
| `directorio.modelo` | (mismas clases que `mensajeria.modelo`) | Formato del mensaje. **Copia duplicada** de las de Mensajería. |

## 4. Componente Red (`Componentes/Red`, tres módulos Maven)

Transporte de bytes por TCP. No sabe de buzones ni de juego.

| Módulo / paquete | Clases | Objetivo |
|---|---|---|
| `ComponenteConexion` › `entrada` | `ServidorTCP`, `Receptor` | Escucha un puerto y entrega los bytes recibidos a quien los consume. |
| `ComponenteConexion` › `salida` | `Dispatcher`, `ClienteTCP`, `DispatcherFactory` | Envía bytes a un host y puerto (un intento, sin reintentos). |
| `ComponenteConexion` › `contratos` | `IDispatcher`, `IReceptorExterno` | Contratos de envío y recepción. |
| `ComponenteConexion` › `comunes` | `ContextoConexion`, `Observer`, `Subject` | Datos de una conexión y el patrón observer interno. |
| `Code_Desc` › `org.codedesc` | `Serializador`, `Deserializador`, `CodeDescFactory`, `ISerializador`, `IDeserializador` | Convierte objetos a bytes y de regreso (serialización de Java). |
| `Integracion` › `org.timbiriche.ensamblador` | `EnsambladorGlobal`, `ComponentesEnsamblados` | Une conexión y serialización en un solo paso; es lo que usa Mensajería. |
| `Integracion` › `org.timbiriche.pruebas` | `PruebaDosNodos` | Prueba manual de dos nodos. |

---

## 5. Observaciones encontradas al revisar el código

| Dónde | Observación |
|---|---|
| `Dominio.Partida` | Sigue implementando las 7 interfaces de rol, igual que la fachada (pendiente: quitárselas). |
| `Dominio.EstadoPartida.VOTANDO` | Declarado, pero no se usa. |
| `mensajeria.juego` | Paquete de demostración sin uso. |
| `directorio.modelo` / `mensajeria.modelo` | Clases duplicadas en los dos proyectos. |
| `Red` › `EnsambladorGlobal` | Si llegan bytes inválidos, la excepción detiene el `ServidorTCP` del nodo. |
