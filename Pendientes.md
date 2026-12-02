# Pendientes

> Estado al 2026-12-01, revisado contra el código del commit "Cambios finales".
> En orden de prioridad. Cada pendiente trae los pasos para resolverlo.

| # | Pendiente | Tipo | Prioridad |
|---|---|---|---|
| 1 | Probar el juego en red con ventanas | Verificación | 🔴 Alta |
| 2 | Jugar otra partida sin reiniciar el servidor | Funcional | 🔴 Alta |
| 3 | Detectar desconexiones abruptas | Funcional | 🔴 Alta |
| 4 | Bytes inválidos detienen el `ServidorTCP` | Robustez (Red) | 🟠 Media |
| 5 | Saber cuándo Mensajería ya está lista | Robustez | 🟠 Media |
| 6 | Que `Partida` deje de implementar las interfaces de rol | Arquitectura | 🟠 Media |
| 7 | Fachada con traducción a DTO | Arquitectura | 🟡 Baja |
| 8 | Limpiar el diagrama `.mdj` | Documentación | 🟡 Baja |
| 9 | Limpiezas menores de código | Limpieza | 🟡 Baja |
| 10 | Reintento de comandos perdidos | Robustez | ⚪ Opcional |
| 11 | Re-registro si se reinicia el Directorio | Robustez | ⚪ Opcional |
| 12 | Empaquetar para repartir | Entrega | ⚪ Opcional |

---

## 1. Probar el juego en red con ventanas 🔴
Todo está probado **sin ventanas** (Modelos, EDA con red simulada y con red real TCP, `EnsambladorServidor`), pero `MainJugador` nunca se ha abierto.

**Pasos** (instrucciones en `Como_Jugar_En_Red.md`):
1. Abrir Directorio → Servidor → 3 jugadores en una máquina.
2. Revisar: registro con nombre repetido (mensaje de error), avatares ocupados, votación del lobby, inicio de la partida con el mismo turno en las 3 ventanas, clic fuera de turno (mensaje), cerrar cuadros, proponer terminar (a favor y en contra), abandonar, pantalla de resultados.
3. Repetir en 2 o 3 computadoras.

---

## 2. Jugar otra partida sin reiniciar el servidor 🔴
Hoy el `Ejecutor` maneja **una sola** `Partida`: al terminar, hay que reiniciar el servidor.

**Pasos:**
1. Decidir el disparador: automático al terminar, o un comando `NUEVA_PARTIDA`.
2. `Ejecutor`: crear una `Partida` nueva (semilla nueva), vaciar historial y `jugadorPorBuzon`, y registrar otra vez `PARTIDA_CREADA` como evento 1 con un identificador de partida.
3. `Aplicador`: al recibir una `PARTIDA_CREADA` de otra partida, reiniciar `esperado` y la réplica (hace falta poder reemplazarla: crear una `Partida` nueva y re-suscribir los Modelos, o un `reiniciar()` en el dominio).
4. Modelos: limpiar la `Session` y volver a la pantalla de registro.
5. Probar dos partidas seguidas.

---

## 3. Detectar desconexiones abruptas 🔴
Si un jugador pierde la red o el programa se cierra a la fuerza, la partida se queda esperando su turno. (Cerrar la ventana normal sí funciona.) El `Ejecutor` ya tiene `jugadorDesconectado(buzon)`; falta que alguien lo llame.

**Pasos:**
1. **Mensajería:** crear `IObservadorBuzones { buzonRegistrado(nombre); buzonDesactivado(nombre); }` en `mensajeria.contratos` y `agregarObservadorBuzones(...)` en `IMensajeria`.
2. **Mensajería:** en el `Administrador`, notificar después de agregar o eliminar en el `DirectorioLocal`.
3. **Juego:** que el nodo central se suscriba (en el `EnsambladorServidor`, o el `PuenteMensajeria` implementando la interfaz) y en `buzonDesactivado` llame a `ejecutor.jugadorDesconectado(buzon)`.
4. Reinstalar Mensajería (`install`) y probar matando un jugador con `kill -9`: el Directorio lo da de baja por falta de ALIVE (~15 s) y la partida sigue sin él.

---

## 4. Bytes inválidos detienen el `ServidorTCP` 🟠
En `Red/Integracion` › `EnsambladorGlobal`, la conversión de bytes a objeto ocurre **antes** del `try/catch` de Mensajería: una conexión con basura (escaneo de puertos, programa equivocado) detiene el hilo del servidor TCP de ese nodo para siempre.

**Pasos:**
1. En `EnsambladorGlobal.ensamblar`, envolver `deserializador.bytesAObjeto(bytes)` y `consumidorMensajes.accept(mensaje)` en `try/catch (RuntimeException e)` y registrar el error.
2. Reinstalar Red y Mensajería (`install`).
3. Probar mandando basura al puerto (`echo hola | nc 127.0.0.1 6000`) y que el servidor siga respondiendo.

> Es código del equipo de Red: coordinarlo con ellos.

---

## 5. Saber cuándo Mensajería ya está lista 🟠
En el primer segundo, el jugador aún no conoce al servidor (`Destinatario desconocido: SERVIDOR`): si se registra en ese momento, el comando se pierde.

**Pasos:**
1. Con el `IObservadorBuzones` del pendiente 3: cuando llegue `buzonRegistrado("SERVIDOR")`, el jugador ya puede enviar.
2. En el `EnsambladorJugador`: mostrar la pantalla de registro (o habilitar su botón) hasta ese momento.

---

## 6. Que `Partida` deje de implementar las interfaces de rol 🟠
Hoy `Partida` **y** `FachadaPartida` implementan las 7 interfaces; cualquiera puede saltarse la fachada.

**Pasos:**
1. `Partida`: quitar `implements ...` y los `@Override` (los métodos quedan como métodos normales).
2. `Ensamblador` (modo local): crear `new FachadaPartida(partida)` y pasarla a los 4 Modelos.
3. Fachada: agregar `suscribir`, `getSemilla` y `fijarSemilla`, y que el `Aplicador` y el `Ejecutor` la usen en vez de `Partida` (idealmente a través de una interfaz `IFachadaPartida`).
4. Con eso, volver los métodos de `Partida` privados al paquete `Dominio`.
5. Correr de nuevo las pruebas.

---

## 7. Fachada con traducción a DTO 🟡
**Idea:** que la fachada traduzca de dominio a DTO, para que los Modelos no conozcan las entidades del dominio (`Jugador`, `Jugada`, `Votacion`…).

**Lo que ya se analizó:**
- La fachada de **acciones** casi no aporta (en el jugador las acciones van al `Emisor`); la de **consultas** sí.
- El problema son los datos que dependen de cada jugador: `esTu` (sale de la `Session`) y el color real (`java.awt.Color`, que depende del esquema que eligió cada uno).
- **Descartado:** que la fachada deje esos campos vacíos y el Modelo los complete (DTO a medio construir, mutables, fáciles de olvidar).
- **Elegido:** la fachada recibe **solo el nombre** como parámetro (`getJugadoresPanel(String nombreLocal)`), así calcula `esTu` sin guardar estado (una fachada por Partida o réplica). El DTO lleva el color **lógico** (`ColorJugador`) y la **Vista** lo convierte a `java.awt.Color` con el esquema de la `Session`.

**Pasos:**
1. Crear interfaces de consulta nuevas (en una capa de aplicación) que devuelvan DTO.
2. Mover a la fachada lo que hoy hace `DTOMapper`, con `nombreLocal` como parámetro.
3. Cambiar los DTO de `java.awt.Color` a `ColorJugador` y que las Vistas conviertan el color.
4. Rehacer sobre DTO (o con métodos de la fachada como `estaRegistrado(nombre, avatar)`, `votoDe(nombre)`, `jugadorEnTurno()`) la lógica de confirmación de los Modelos: `estoyEnLaLista`, `miVoto`, `estoyEnTurno`, `sigoEnLaPartida`, `buscarLocal`.
5. Mantener los DTO inmutables y el orden de suscripción (`ModeloRegistro` primero).
6. Correr de nuevo las pruebas.

---

## 8. Limpiar el diagrama `.mdj` 🟡
La V3 se actualizó desde el código, pero quedaron cosas por borrar a mano en StarUML:
- **Dos clases `PuenteMensajeria`** en `EDA`: dejar una y usarla en los dos diagramas.
- **Relaciones duplicadas** en `Broker`, `Partida`, `Emisor`, `Aplicador`, `Ejecutor`.
- **Generalización** `ReceptorRechazos` → `IConsumer` (sobra; ya está la realización).
- **Miembros que ya no existen:** `PuenteMensajeria.extraerTopico/extraerDestinatario` y `buzonRegistrado/buzonDesactivado`; `Aplicador.seleccionarPunto()`; `Ejecutor.juego/registro/lobby/secuencia` y `rechazar(...)`; `ModeloJuego.partida`; `Partida.Operation1()`.
- **Notas viejas** del diagrama `NodoCentral` (semilla pendiente, `PuenteMensajeriaCentral`, caché de errores).
- **Acomodo:** `Partida`, `ModeloJuego` y `VistaJuego` crecieron y se enciman; `Json` tapa a `TipoEvento`; las clases nuevas están a la derecha, fuera de sus paquetes.

---

## 9. Limpiezas menores de código 🟡
- `mensajeria/juego` (`ClienteMensajeria`, `NodoDemo`): demostración sin uso; borrar (y quitar `mainClass` del `pom.xml` de Mensajería).
- `Dominio.EstadoPartida.VOTANDO`: declarado y sin uso.
- Clases de `modelo` duplicadas entre Mensajería y Directorio Central: moverlas a un módulo compartido (o documentarlo).
- Mensajería y Directorio: renombrar `nombreJugador` a `nombreBuzon` (el buzón ya no es un jugador).
- Agregar `target/` a un `.gitignore` (hoy los compilados entran a git).
- (Cosmético) Nombrar los eventos en pasado (`PUNTO_SELECCIONADO`, `JUGADOR_REGISTRADO`…) para distinguirlos de los comandos.

---

## 10. Reintento de comandos perdidos ⚪
Red hace un solo intento; si se pierde un comando, el jugador no recibe respuesta y debe repetir la acción.

**Pasos:** que el `Emisor` agregue `idSolicitud` y reintente si no hay respuesta en unos segundos; que el `Ejecutor` recuerde la respuesta de cada `idSolicitud` y la reenvíe sin volver a ejecutar.

---

## 11. Re-registro si se reinicia el Directorio ⚪
Si el Directorio Central se reinicia, ignora los ALIVE de nombres que no conoce y los nodos quedan invisibles.

**Pasos:** que el Directorio responda a un ALIVE desconocido pidiendo el registro, o que `PingAlive` vuelva a registrar el buzón si no recibe confirmación.

---

## 12. Empaquetar para repartir ⚪
Hoy cada computadora necesita el proyecto completo e instalar Red y Mensajería.

**Pasos:** generar un jar con dependencias (`maven-shade-plugin` o `maven-assembly-plugin`) para el juego y otro para el Directorio, y correrlos con `java -cp juego.jar com.mycompany.timbiriche_arquisofts.MainJugador ...`.
