# Defensa de la arquitectura — Timbiriche en red con EDA

> Cada sección: **la decisión**, **por qué** y **qué te pueden preguntar** (con la respuesta).
> Al final: preguntas generales, limitaciones que conviene reconocer y un orden para exponer.
>
> Documentos relacionados: `Arquitectura_Paquetes.md` (qué hace cada clase), `Defensa_Broker_Local.md`
> (detalle del Broker local), `Pendiente_Fachada_DTO.md`.
> **Ojo:** `Decision_Errores_EDA.md` y `Enfoque_B_Explicado.md` describen el enfoque B (Request-Reply con
> espera), que **ya no es el diseño actual** (ver decisión 6). No los presentes como vigentes.

---

## Índice
1. Servidor con autoridad + réplicas en cada jugador
2. Cómo está aplicado EDA: comandos, eventos y tópicos
3. Un Broker en cada nodo
4. Un solo Puente entre EDA y Mensajería
5. Orden, secuencia e historial (consistencia de las réplicas)
6. Errores como eventos del dominio (y no excepciones)
7. Confirmación por estado (solicitudes pendientes)
8. Semilla determinista
9. Identidad por buzón (nadie juega por otro)
10. El Ejecutor: un comando a la vez, un evento por comando
11. Un Modelo por pantalla
12. Interfaces de rol separadas (Consulta / Acciones)
13. Ensambladores: raíces de composición
14. La Fachada del Dominio
15. Componentes separados: Mensajería, Directorio y Red
16. JSON propio y mensajes como texto
17. Hilos
18. Preguntas generales
19. Limitaciones que conviene reconocer
20. Orden sugerido para exponer

---

## 1. Servidor con autoridad + réplicas en cada jugador

**Decisión.** El nodo central tiene la **Partida real** y es la única que decide. Cada jugador tiene una **réplica** de la Partida que solo cambia cuando el servidor le avisa que algo se aceptó.

**Por qué.**
- Una sola autoridad evita conflictos: dos jugadores no pueden "ganar" la misma línea en sus propias copias.
- La réplica permite que el MVC del jugador **consulte localmente** (tablero, turno, puntajes) sin preguntar por la red cada vez que se repinta.
- El MVC + Dominio que ya existía se reutiliza **sin reescribir las reglas**: la réplica es la misma clase `Partida`.
- Es un patrón conocido: **replicación de máquina de estados** (*state machine replication*) — todas las copias aplican las mismas operaciones, en el mismo orden, desde el mismo estado inicial, y terminan iguales.

**Preguntas probables.**
- **"¿Para qué una réplica si el servidor ya tiene la partida? ¿No sería más simple mandar el estado completo?"**
  Mandar el estado completo en cada cambio significa serializar tablero, jugadores, jugadas y votación cada vez; con la réplica solo viaja **la acción** (unos cuantos campos) y cada nodo la repite. Además reutiliza las reglas del dominio en vez de escribir un "pintor de estado" aparte.
- **"¿Y si la réplica se desincroniza?"**
  No puede adelantarse: solo cambia por eventos ya aceptados. Puede **atrasarse** (si se pierde un evento), y para eso está la secuencia + historial (decisión 5). Además el `Aplicador` detecta y registra si la réplica rechaza algo que el servidor aceptó ("réplica desincronizada").
- **"¿La réplica no permite hacer trampa?"**
  La réplica no decide nada: cualquier acción pasa por el servidor, que valida con su propia Partida y con la identidad del buzón (decisión 9).

---

## 2. Cómo está aplicado EDA: comandos, eventos y tópicos

**Decisión.** Toda la comunicación es por **mensajes en tópicos**, a través de un Broker:

| Tópico | Qué viaja | De → a | Quién publica / consume |
|---|---|---|---|
| `COMANDOS` | Una **intención** ("quiero seleccionar (2,3)"). Puede rechazarse. | jugador → servidor | `Emisor` publica; `Ejecutor` consume |
| `EVENTOS` | Un **hecho aceptado** con `secuencia`. No se discute. | servidor → todos | `Ejecutor` publica; `Aplicador` consume |
| `ERRORES` | Un **rechazo** de un comando. | servidor → solo el que pidió | `Ejecutor` publica; `ReceptorRechazos` consume |

Piezas (productor / consumidor):
- **Jugador:** `Emisor` (productor de comandos), `Aplicador` (consumidor de eventos), `ReceptorRechazos` (consumidor de errores).
- **Servidor:** `Ejecutor` (consume comandos y produce eventos o errores).
- **Ambos:** `Broker` (entrega local) y `PuenteMensajeria` (cruza la red).

**Características de EDA que se cumplen:**
- **Desacoplamiento:** el `Emisor` no conoce al `Ejecutor`; el `Ejecutor` no conoce a los `Aplicador`. Solo conocen tópicos.
- **Asincronía:** el `Emisor` publica y regresa; la respuesta llega después como evento.
- **Publish-Subscribe:** un evento aceptado se entrega a todos los suscritos.
- **Registro de eventos:** el historial numerado permite reconstruir cualquier réplica (decisión 5).
- **Consistencia eventual:** las réplicas pueden ir atrás del servidor un instante, nunca adelante.

**Preguntas probables.**
- **"¿Esto no es cliente-servidor con pasos extra?"**
  La topología es estrella (todos hablan con el servidor), pero la **forma de comunicarse** es por eventos: nadie llama métodos de otro nodo ni espera respuesta, los consumidores se suscriben por tópico y los productores no saben quién consume. Cliente-servidor describe *dónde* está la autoridad; EDA describe *cómo* se comunican las piezas. No son excluyentes.
- **"El evento se llama igual que el comando (`SELECCIONAR_PUNTO`). ¿Entonces no distinguen comandos de eventos?"**
  Sí se distinguen: van por **tópicos distintos** y el evento trae `secuencia`, que significa "aceptado y con lugar en el historial". El evento es literalmente "el comando que el servidor aceptó", que es justo lo que replica cada nodo. Se podría renombrar en pasado (`PUNTO_SELECCIONADO`) sin cambiar el diseño; es cosmético.
- **"¿Por qué no Event Sourcing completo?"**
  Lo usamos en parte: el historial es la fuente para reconstruir réplicas. No reconstruimos el **servidor** desde el historial (no lo persistimos en disco) porque una partida vive minutos; sería agregar persistencia sin un caso de uso real.
- **"¿Por qué los rechazos no son simplemente eventos en `EVENTOS`?"**
  Porque un rechazo **no le importa a nadie más** que al que pidió y **no cambia el estado**: no tiene secuencia ni entra al historial. Mezclarlo con los hechos obligaría a cada réplica a filtrarlo.

---

## 3. Un Broker en cada nodo

(Detalle completo en `Defensa_Broker_Local.md`.)

**Decisión.** Cada nodo tiene su **propio Broker local**. Lo que cruza la red lo llevan Mensajería y el Directorio, a través del Puente.

**Por qué.**
- **Transparencia de ubicación:** el `Emisor` publica en `COMANDOS` sin saber que el `Ejecutor` está en otra máquina; el `Aplicador` recibe `EVENTOS` sin saber que vinieron por TCP.
- **El Puente no conoce a sus consumidores:** publica en el tópico que trae el mensaje. Sin Broker, el Puente tendría que tener referencias al `Aplicador`, al `ReceptorRechazos`, etc.
- **El mismo código en los dos nodos:** `Broker`, `Puente`, `Json`, `Topicos`; solo cambian las suscripciones del Ensamblador.
- **Se prueba sin red:** en las pruebas conectamos los Brokers con una red simulada (incluso con pérdidas) sin tocar ninguna clase.

**Preguntas probables.**
- **"Si ya hay un Broker en el servidor, ¿para qué otro en el jugador?"**
  El del servidor **no reparte entre nodos**: también es local. Cada nodo tiene su bus; Mensajería los une. No hay un Broker "sobrante".
- **"Hoy cada tópico tiene uno o dos consumidores. ¿No es indirección de más?"**
  La alternativa no es "nada", es un `switch` dentro del Puente que llame a cada consumidor: un broker hecho a mano y fijo. El Broker son ~40 líneas y además aísla fallas (si un consumidor lanza una excepción, no tumba al publicador).
- **"¿Por qué no usar RabbitMQ o Kafka?"**
  El proyecto pide construir la comunicación (Red, Mensajería, Directorio) como componentes propios. Un broker externo reemplazaría justo lo que se evalúa. Nuestro diseño es el mismo patrón a escala de un juego.

---

## 4. Un solo Puente entre EDA y Mensajería

**Decisión.** `PuenteMensajeria` es **la misma clase** en los dos nodos. Es la única pieza que conoce los dos mundos (tópicos y buzones).

**Por qué.**
- El Puente **no toma decisiones**: el destino lo pone quien publica (`destinatario`), y el Puente solo agrega `topico` al salir y `remitente` al entrar.
- La diferencia entre nodos (qué sale y qué entra) está en **a qué tópicos lo suscribe el Ensamblador**, no en la clase.
- Atrapa toda excepción: una falla de Mensajería no llega al Emisor ni tumba el hilo de recepción.
- Evita el eco: no reenvía a la red el mismo mensaje que acaba de entrar, pero sí deja salir la respuesta que el nodo genera en el mismo hilo (este caso lo detectó la prueba con red real).

**Preguntas probables.**
- **"¿Por qué el Emisor sabe que el destino es `SERVIDOR`? ¿No es acoplamiento a la red?"**
  El Emisor recibe ese nombre por constructor (lo da el Ensamblador); no conoce IPs ni puertos. Es un nombre lógico, igual que un tópico.
- **"¿Por qué no dos clases, una por nodo?"**
  Las diferencias que había (destino fijo, sellar origen, reaccionar a bajas) se resolvieron sacando esas decisiones del Puente. Lo que queda es idéntico; duplicarlo sería duplicar código.

---

## 5. Orden, secuencia e historial (consistencia de las réplicas)

**Decisión.**
- El `Ejecutor` numera cada evento aceptado (`secuencia` 1, 2, 3…) y lo guarda en un **historial**.
- El `Aplicador` aplica **estrictamente en orden**: ignora repetidos, guarda adelantados y, si hay un hueco, pide `SOLICITAR_HISTORIAL` desde el que falta. Además lo pide periódicamente.
- Quien entra tarde recibe **todo el historial**.

**Por qué.** Red hace un solo intento de envío y no confirma entrega. La secuencia convierte una red que puede perder y desordenar en una entrega **ordenada y sin huecos** para la réplica.

**Evidencia.** Prueba con red simulada que **perdió 52–68 eventos y los desordenó**: las tres réplicas terminaron idénticas al servidor. Prueba con red real (TCP) también.

**Preguntas probables.**
- **"¿Y si se pierde el último evento? Nadie viene después a delatar el hueco."**
  Por eso el `Aplicador` también pide el historial cada cierto tiempo (1 s): si no le falta nada, el servidor no manda nada.
- **"¿Eso no satura la red?"**
  Es un mensaje pequeño por jugador por segundo, y el servidor solo responde si hay algo pendiente. Para 4 jugadores es despreciable.
- **"¿Qué pasa con un evento duplicado?"**
  Su secuencia es menor a la esperada: se ignora. Aplicar es idempotente por diseño.
- **"¿Cómo ve el jugador que entra tarde lo que ya pasó?"**
  Al registrarse (o desde que abre la ventana, porque pide el historial) recibe todos los eventos desde el 1 y su réplica los repite.

---

## 6. Errores como eventos del dominio (y no excepciones)

**Decisión.** Cuando una acción no procede, la `Partida` **notifica un `Event` de rechazo** (`NO_ES_TU_TURNO`, `NOMBRE_REPETIDO`, …) en vez de lanzar una excepción. En red, el servidor lo manda por `ERRORES` solo al que pidió, y el `ReceptorRechazos` se lo entrega a los Modelos por el mismo `ObserverDominio`. La Vista traduce el valor a texto (`MensajesError`).

**Por qué.**
- **Con red, una excepción no puede regresar:** el comando se ejecuta en otra máquina, después de que la llamada del jugador ya terminó. Un evento sí puede viajar.
- **Mismo camino en local y en red:** el Modelo reacciona igual si el rechazo lo emitió la Partida local o si llegó del servidor.
- **El dominio no conoce la red:** solo avisa qué pasó; quién lo transporte es asunto del EDA.
- El profesor lo pidió así.

**Historia de la decisión (por si preguntan "¿lo pensaron?").** Se evaluó *Request-Reply* (el `Emisor` esperaba la respuesta con `SecondaryLoop` y lanzaba la misma excepción, sin tocar el MVC). Se descartó porque convierte algo asíncrono en síncrono, tiene ambigüedad cuando se acaba el tiempo de espera y deja ejecutar eventos de otros jugadores a mitad de una llamada. Al aceptar modificar el MVC, la opción asíncrona quedó como la correcta.

**Preguntas probables.**
- **"`Event` describe cosas que pasaron. Un rechazo no es un cambio de estado. ¿No están mezclando?"**
  Es una notificación del dominio hacia quien lo observa: "tu solicitud no procedió". Están marcados con `esRechazo()` y nunca cambian estado ni entran al historial. Separarlos en otro enum duplicaría el canal de observación sin ganar nada.
- **"¿Cómo sabe la Vista qué mensaje mostrar si el enum no lleva texto?"**
  Por el valor: `MensajesError` lo traduce. Es mejor así: el dominio dice **qué** falló, la Vista decide **cómo** decirlo.
- **"Si el rechazo le llega a todos los Modelos, ¿cómo saben de quién es?"**
  Ver decisión 7: solo lo toma el Modelo que tiene una solicitud pendiente. En red, además, `ERRORES` solo se manda al nodo que pidió.
- **"¿Por qué un consumidor aparte (`ReceptorRechazos`) y no el `Aplicador`?"**
  Una responsabilidad por consumidor: el `Aplicador` mantiene la réplica; el `ReceptorRechazos` entrega rechazos que no tocan la réplica. Usan el mismo hilo para conservar el orden.

---

## 7. Confirmación por estado (solicitudes pendientes)

**Decisión.** Un comando es una **solicitud**: el Modelo no supone que se aceptó.
- Cada Modelo guarda su `Solicitud` pendiente (`SELECCION`, `VOTO`, `ABANDONO`…).
- **Aceptación:** se reconoce por el **estado del dominio**, no por el momento en que llega el evento. Ej.: un voto se aceptó si llega `VOTO_REGISTRADO` **y mi voto aparece**; un abandono, si **ya no aparezco** en la lista.
- **Registro:** `Session.confirmed`. Se confirma si en la lista aparece un jugador con **mi nombre y mi avatar**.
- **Rechazo:** solo lo toma el Modelo que tiene la solicitud pendiente.

**Por qué.** Antes, los Modelos sabían que un evento era "suyo" porque llegaba **durante** la llamada (síncrono). Con red eso ya no es cierto: entre pedir y recibir pueden llegar eventos de otros. Confirmar por estado funciona igual en local y en red.

**Evidencia.** 65 comprobaciones de Modelos (incluye dos jugadores pidiendo el mismo nombre "al mismo tiempo").

**Preguntas probables.**
- **"¿Qué pasa si dos jugadores piden el mismo nombre al mismo tiempo?"**
  El servidor acepta a uno y rechaza al otro. Como se confirma por nombre **y avatar**, el rechazado no se confunde con el evento del otro. Solo fallaría si además eligieran el mismo avatar en el mismo instante (limitación documentada; con el buzón de origen se cerraría por completo).
- **"¿No es más simple el `try/catch` de antes?"**
  Más simple, pero solo funciona si todo es síncrono y local.

---

## 8. Semilla determinista

**Decisión.** `Partida` tiene una semilla; el sorteo de turnos usa `new Random(mezclar(semilla))`. El servidor manda su semilla en el **primer evento** (`PARTIDA_CREADA`) y cada réplica la adopta con `fijarSemilla`.

**Por qué.** El sorteo de turnos era lo único no determinista del dominio. Sin semilla compartida, cada réplica repartiría turnos distintos.

**Preguntas probables.**
- **"¿Para qué `mezclar`?"**
  `java.util.Random` sortea mal con semillas parecidas (0, 1, 2…): medimos que solo salían 12 de los 24 órdenes posibles. Revolver los bits (finalizador de SplitMix64) da los 24 de forma pareja y sigue siendo determinista.
- **"¿Un cliente no podría predecir el orden?"**
  Sí, conoce la semilla; pero el orden de turnos no es información secreta (se ve en pantalla al empezar).

---

## 9. Identidad por buzón (nadie juega por otro)

**Decisión.** El `Ejecutor` decide quién es el jugador por el **buzón que envió** el comando (`jugadorPorBuzon`), no por el campo `jugador` del JSON. El `remitente` lo pone el **Puente** con lo que reporta Mensajería, y `Json.agregar` hace que el último valor agregado sea el que se lee, así que un cliente no puede falsificarlo.

**Evidencia.** Prueba: un jugador manda un comando con el nombre del jugador en turno → el servidor lo trata como quien lo envió y lo rechaza (`NO_ES_TU_TURNO`).

**Preguntas probables.**
- **"¿Y si alguien falsifica el buzón?"**
  El buzón lo conoce Mensajería por la conexión, no por el contenido. Seguridad real (autenticación, cifrado) está fuera del alcance del proyecto; lo reconocemos.

---

## 10. El Ejecutor: un comando a la vez, un evento por comando

**Decisión.**
- `recibir` es `synchronized`: los comandos se procesan **uno a la vez**, en orden de llegada.
- Se publica **un evento por comando aceptado** (el comando mismo), no uno por cada notificación del observer.
- El evento se arma **desde cero** (solo campos del juego + secuencia), sin arrastrar campos de transporte.

**Por qué.**
- La `Partida` no es segura entre hilos; serializar en el Ejecutor es lo más simple y suficiente para un juego.
- Un comando puede disparar varios eventos internos (registrar al 4.º jugador → `JUGADOR_REGISTRADO` y `JUEGO_INICIADO`). Si se publicaran todos, la réplica los recibiría dos veces (los que llegan y los que ella misma genera al repetir el comando).

**Preguntas probables.**
- **"¿El Ejecutor consume y publica: no son dos responsabilidades?"**
  Es una sola: procesar un comando y anunciar el resultado (*command handler*). Separarlo arriesgaría que el orden de publicación no coincida con el de ejecución, del que depende la réplica.
- **"¿No es un cuello de botella?"**
  Para 4 jugadores y acciones de un clic, no. Escalar a miles de partidas implicaría un Ejecutor por partida, no paralelizar una.

---

## 11. Un Modelo por pantalla

**Decisión.** Cuatro Modelos por jugador: `ModeloRegistro`, `ModeloLobby`, `ModeloJuego`, `ModeloFinal`.

**Por qué.**
- Es el patrón **Presentation Model**: cada Modelo guarda el estado de **su** pantalla ya listo para mostrar.
- Unirlos daría una "clase dios" de ~820 líneas con cuatro responsabilidades; un cambio en una pantalla tocaría la clase de las otras tres.
- Cada Modelo recibe solo su rol del dominio y cada Vista solo su interfaz de consulta (decisión 12).

**Preguntas probables.**
- **"¿No sería más simple un solo Modelo?"**
  Más simple de conectar, pero peor de mantener y rompe la separación por roles. Lo que se repite entre Modelos (avisar a sus Vistas, manejar la solicitud pendiente) es poco comparado con mezclar cuatro pantallas.
- **"Los Modelos dependen del orden en que se suscriben (`ModeloRegistro` primero). ¿No es frágil?"**
  Decidir quién recibe qué y en qué orden **es la responsabilidad del Ensamblador** (raíz de composición, requisito del proyecto). Está documentado en el código. Es configuración, no un acoplamiento escondido.
- **"Todos los Modelos reciben todos los eventos y filtran. ¿No es ineficiente?"**
  Es el observer del dominio tal cual; cada Modelo ignora en una línea lo que no es de su pantalla. A esta escala no hay costo medible.

---

## 12. Interfaces de rol separadas (Consulta / Acciones)

**Decisión.** El dominio expone `IRegistro*`, `ILobby*`, `IJuego*` (cada una en Consulta y Acciones) e `IFinalConsulta`. Cada Modelo recibe solo las de su pantalla, separadas.

**Por qué.**
- **Segregación de interfaces:** cada Modelo ve lo mínimo.
- **Es lo que hace posible EDA sin tocar los Modelos:** en el jugador, las **Acciones** las implementa el `Emisor` y las **Consultas** la réplica. El Modelo no nota la diferencia.

**Preguntas probables.**
- **"¿Por qué separar lectura y escritura si las implementa la misma clase?"**
  En local sí, pero en red **no**: escribir va al Emisor (red) y leer va a la réplica (local). Sin la separación, no se podrían conectar a lugares distintos.

---

## 13. Ensambladores: raíces de composición

**Decisión.** `EnsambladorServidor` y `EnsambladorJugador` (más el `Ensamblador` del modo local) crean todos los objetos y los conectan; después no intervienen.

**Por qué.**
- Ninguna clase crea sus dependencias: las recibe por constructor. Eso permite cambiar Partida por Emisor (o la red real por una simulada) **sin tocar las clases**.
- El orden de suscripción, el hilo de Swing y el nombre del servidor se deciden en un solo lugar.

**Preguntas probables.**
- **"¿Por qué no un framework de inyección (Spring)?"**
  Para este tamaño, la composición manual es más clara y no agrega dependencias; el patrón es el mismo.

---

## 14. La Fachada del Dominio

**Decisión.** `FachadaPartida` implementa las mismas interfaces de rol que `Partida` y solo delega. En el jugador, los Modelos consultan la réplica a través de ella.

**Por qué.**
- Establece **una puerta** al componente Dominio, como los demás componentes (`IMensajeria`, `IDirectorioCentral`).
- Prepara el pendiente de traducir a DTO en la capa de aplicación (`Pendiente_Fachada_DTO.md`) sin reconectar nada después.

**Preguntas probables.**
- **"Una fachada que solo delega no aporta nada."**
  Hoy su aporte es el **punto de entrada único**; está pensada para crecer (DTO). Reconocemos que `Partida` todavía implementa las interfaces y que el EDA (`Aplicador`, `Ejecutor`) aún usa `Partida` directamente: el paso siguiente es que todo pase por la fachada.
- **"¿`Partida` ya no es una fachada de `Tablero`, `Votacion`…?"**
  Sí, internamente coordina el dominio. La fachada es la frontera **del componente** hacia afuera; `Partida` es la coordinación **interna**.

---

## 15. Componentes separados: Mensajería, Directorio y Red

**Decisión.** Tres componentes aparte del juego:
- **Red:** transporta bytes por TCP (no sabe de buzones).
- **Mensajería:** entrega mensajes entre **buzones con nombre** (no sabe de juego).
- **Directorio Central:** programa aparte que sabe qué buzones existen y dónde; detecta caídos por ALIVE.

**Por qué.** Cada uno tiene una sola responsabilidad y su propia interfaz pública (fachada + fábrica). El juego solo conoce `IMensajeria`, a través del Puente.

**Preguntas probables.**
- **"¿Por qué el Directorio es un programa aparte y no parte del servidor?"**
  Así lo pide el diseño de Mensajería: cualquier nodo (incluido el servidor) es un buzón más. El servidor del juego puede cambiar sin tocar el Directorio.
- **"Si el Directorio se cae, ¿qué pasa?"**
  Los nodos ya registrados conservan su directorio local, pero no se enteran de altas y bajas nuevas, y si el Directorio se reinicia, los nodos quedan invisibles hasta reiniciarse. Limitación conocida.

---

## 16. JSON propio y mensajes como texto

**Decisión.** Los mensajes del EDA son JSON **planos** (sin anidar), manejados con la clase `Json` propia.

**Por qué.**
- Mensajería exige que el contenido sea JSON válido.
- Los mensajes del juego son pocos campos planos; una librería (Jackson, Gson) sería una dependencia para cuatro operaciones.
- `agregar` pone el campo al principio y `extraer` lee la primera aparición: agregar = **reemplazar**, lo que protege el `remitente`.

**Preguntas probables.**
- **"¿No es frágil un parser propio?"**
  Maneja escapes (`\"`, `\\`, `\n`, `\uXXXX`) y valida la estructura; está probado con nombres que traen comillas. Para objetos anidados sí usaríamos una librería.

---

## 17. Hilos

**Decisión.**
- Los mensajes llegan en el hilo de Mensajería (`Handler`).
- El `Aplicador` ordena en ese hilo (`synchronized`) y **aplica en el hilo de Swing** (`invokeLater`), igual que el `ReceptorRechazos`.
- La réplica, los Modelos y las Vistas **solo se tocan desde el hilo de Swing**.

**Por qué.** Swing no es seguro entre hilos; y como todo se encola en el mismo hilo, los eventos y rechazos llegan a los Modelos **en el orden en que entraron**.

**Preguntas probables.**
- **"¿Por qué el Broker entrega en el mismo hilo y no en uno propio?"**
  Así conserva el orden sin colas extra; el salto a Swing lo hace quien lo necesita.

---

## 18. Preguntas generales

- **"¿Dónde está el EDA en su proyecto, concretamente?"**
  En `eda`, `eda.jugador` y `eda.central`: tópicos, Broker, productores (`Emisor`, `Ejecutor`), consumidores (`Aplicador`, `ReceptorRechazos`, `Ejecutor`) y el Puente. El MVC no sabe que existe: ve interfaces del dominio.
- **"¿Qué patrones usan?"**
  Publish-Subscribe, Event Bus local, Replicación de máquina de estados, registro de eventos con secuencia (base de Event Sourcing), Observer, Presentation Model, Fachada, Raíz de composición, Interfaces de rol (ISP).
- **"¿Qué pasa si se cae el servidor?"**
  Es el punto único de falla: sin él no hay partida. Para un juego de 4 personas es aceptable; replicar la autoridad (elección de líder) excede el proyecto.
- **"¿Qué pasa si se pierde un comando?"**
  El jugador no recibe respuesta y puede intentarlo de nuevo. Mensajería no tiene reintento; agregar reintentos exigiría que el servidor detecte duplicados (se diseñó con `idSolicitud`, no se implementó).
- **"¿Cómo lo probaron?"**
  Prueba de Modelos (65 casos), de semilla, de EDA con red simulada con pérdidas y desorden (34 casos), con **red real TCP** (Directorio + Mensajería + Puente) y del `EnsambladorServidor` real.
- **"¿Escala?"**
  Está pensado para una partida de 2 a 4 jugadores. Varias partidas = un Ejecutor y una Partida por partida.

---

## 19. Limitaciones que conviene reconocer (antes de que las encuentren)

| Limitación | Por qué existe | Cómo se resolvería |
|---|---|---|
| No hay "nueva partida" sin reiniciar el servidor | El Ejecutor maneja una sola Partida | Reiniciar historial, tabla y réplicas con un evento `PARTIDA_CREADA` nuevo |
| No se detectan desconexiones abruptas | Mensajería no avisa bajas al cliente | `IObservadorBuzones` en Mensajería → `Ejecutor.jugadorDesconectado` (ya existe) |
| Registrarse en el primer segundo puede perderse | El directorio local aún no conoce al servidor | Que Mensajería avise cuándo está lista |
| Comando perdido sin reintento | Red hace un solo intento | Reintento con `idSolicitud` + deduplicación en el Ejecutor |
| Bytes inválidos detienen el `ServidorTCP` | Falta un `try/catch` en `EnsambladorGlobal` (Red) | Atrapar la excepción ahí |
| Reinicio del Directorio deja nodos invisibles | Los ALIVE de nombres desconocidos se ignoran | Que el nodo se vuelva a registrar |
| Dos jugadores con mismo nombre **y** avatar al mismo instante | Se confirma por nombre + avatar | Confirmar por buzón de origen |

---

## 20. Orden sugerido para exponer

1. **Arquitectura general:** 4 programas, servidor con autoridad + réplicas (1).
2. **EDA:** comandos, eventos, errores y sus productores/consumidores (2).
3. **Broker local + Puente:** transparencia de ubicación (3, 4).
4. **Consistencia:** secuencia, historial y semilla (5, 8), con la evidencia de la red con pérdidas.
5. **Errores como eventos y confirmación por estado** (6, 7).
6. **Seguridad básica:** identidad por buzón (9).
7. **MVC:** un Modelo por pantalla, interfaces de rol, Ensambladores, Fachada (11–14).
8. **Limitaciones** y cómo se resolverían (19): mostrar que se conocen da más confianza que esconderlas.
