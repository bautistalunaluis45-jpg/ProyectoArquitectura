# Pendiente: fachada entre Partida y los Modelos (traducción a DTO)

> **Estado: PENDIENTE (2026-12-01).** Se retoma después de terminar `eda.central` y los
> Ensambladores, que son los que hacen falta para que el juego corra en red.

---

## 1. La idea

Poner una **fachada** entre `Partida` y los Modelos que:
1. implemente las interfaces de rol (`IJuegoAcciones`, `IJuegoConsulta`, `ILobby*`, `IRegistro*`, `IFinalConsulta`), y
2. haga la **traducción de dominio a DTO**, para que los Modelos reciban DTOs y ya no conozcan las entidades del dominio.

## 2. Situación actual

- `Partida` implementa directamente las 7 interfaces de rol.
- Las interfaces de **consulta** devuelven **entidades del dominio** (`Jugador`, `Jugada`, `Votacion`, `PuntoSeleccionado`…).
- Los Modelos convierten esas entidades a DTO con `Model/DTOMapper`, que importa 9 clases de `Dominio`.
- Algunos Modelos también importan entidades para tomar decisiones (`ModeloJuego` → `Jugador`, `ResultadoVotacion`, `Voto`).

## 3. Análisis

### 3.1 Fachada para las Acciones: casi no aporta
- En el **nodo jugador** las acciones ya no van a la Partida, sino al `Emisor` (`eda.jugador`). Una fachada de acciones ahí no se usaría.
- En el **modo local** y en el **servidor** solo reenviaría las llamadas a `Partida`, sin agregar nada.
- Hoy cada Modelo ya ve solo su rol, gracias a las interfaces separadas.

### 3.2 Fachada para las Consultas (traducción a DTO): sí aporta
- **Valor:** los Modelos dejan de depender de las entidades del dominio. El dominio queda encapsulado detrás de una capa de aplicación. Es una mejora de capas real y defendible.
- **No afecta al EDA:** el `Emisor` y el `Aplicador` quedan igual. La fachada de consultas se pondría encima de la réplica en el jugador, o de la Partida en el modo local.

### 3.3 El problema: los DTO llevan datos de cada jugador
`DTOMapper.toPanelDTO` y `toJugadoresLobbyDTO` reciben datos que no son del dominio:

| Dato | De dónde sale hoy | Tipo |
|---|---|---|
| `esTu` | `Session.getJugadorLocal()` de cada jugador | Dominio (un nombre) |
| Color del jugador | `EsquemaColores.resolver(ColorJugador)` | **Presentación** (`java.awt.Color`) |

Cada jugador ve su propio `esTu` y su propio esquema de colores, así que la fachada no puede armar esos DTO sin esa información.

## 4. Opciones evaluadas para los datos de cada jugador

### Opción A: la fachada deja esos campos vacíos y el Modelo los completa. **Descartada.**
- Los DTO dejarían de ser inmutables (necesitarían *setters*) y existirían a medio construir.
- Nada obliga a completarlos: si un Modelo lo olvida, la Vista muestra `null` sin error de compilación.
- No ahorra trabajo: el Modelo sigue haciendo la parte que depende del jugador, en dos pasos.

### Opción B: pasar en la consulta la información del jugador. **Elegida, pero solo el nombre.**
```java
List<JugadorPanelDTO> getJugadoresPanel(String nombreLocal);
```
- **El nombre sí:** es un dato del dominio. La fachada calcula `esTu` sin conocer la `Session`, y además **no guarda estado**, así que basta **una fachada por Partida o réplica**, compartida por todos los Modelos.
- **Los colores no:** `EsquemaColores` produce `java.awt.Color` (Swing). Pasárselos a la fachada haría depender la capa de aplicación de la presentación.

## 5. Diseño propuesto

| Dato del DTO | Quién lo resuelve |
|---|---|
| Nombre, puntaje, avatar, ¿votó?, ¿en turno? | **Fachada** (datos del dominio) |
| `esTu` | **Fachada**, con `nombreLocal` como parámetro |
| Color | El DTO lleva **`ColorJugador`** (color lógico, del dominio). La conversión a `java.awt.Color` la hace la **Vista** (o el Modelo) con el esquema de la `Session` |

- La fachada **no tiene estado**: una por `Partida` (modo local o servidor) o por réplica (jugador).
- Convertir el color al pintar es MVC correcto: el color en pantalla es decisión de la Vista.

## 6. Lo que habría que cambiar

| Pieza | Cambio |
|---|---|
| Interfaces de consulta (`IRegistroConsulta`, `ILobbyConsulta`, `IJuegoConsulta`, `IFinalConsulta`) | Devolver DTO en lugar de entidades. Lo correcto sería **crear interfaces nuevas** en una capa de aplicación, en lugar de modificar las del dominio |
| Nueva clase fachada | Implementa las interfaces de consulta nuevas y traduce con lo que hoy hace `DTOMapper` |
| DTO (`JugadorPanelDTO`, `JugadorLobbyDTO`, `JugadorFinalDTO`, jugadas, selección) | `java.awt.Color` → `ColorJugador` |
| Vistas que usan el color | Convertir `ColorJugador` con el esquema de la `Session` |
| Los 4 Modelos | Recibir la fachada en vez de las interfaces del dominio; quitar el uso de `DTOMapper` |
| Lógica de confirmación que consulta entidades: `ModeloRegistro.estoyEnLaLista`, `ModeloLobby.miVoto`, `ModeloJuego.estoyEnTurno`, `sigoEnLaPartida` y `buscarLocal` | Rehacerla sobre DTO, o con métodos nuevos de la fachada (`estaRegistrado(nombre, avatar)`, `votoDe(nombre)`, `jugadorEnTurno()`…) |
| Observer | `suscribir(ObserverDominio)` sigue en `Partida`; el Ensamblador sigue suscribiendo los Modelos a ella (o la fachada lo reexpone) |
| Ensamblador | Crear la fachada y pasársela a los Modelos |
| `eda.jugador` | **Sin cambios** (`Emisor`, `Aplicador` y `ReceptorRechazos`) |

## 7. Cuidados al implementarlo

- Volver a correr las pruebas de los Modelos y del EDA (`PruebaRegistroAbandono`, `PruebaEda`, `PruebaEdaRed`). La lógica de confirmación por estado (registro, abandono, solicitudes pendientes) no debe cambiar de comportamiento.
- Mantener los DTO inmutables.
- Mantener el orden de suscripción: `ModeloRegistro` primero.
