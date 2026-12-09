# Cómo jugar Timbiriche en red

> 🎥 **Video de una partida en red (hotspot):** [ver en Google Drive](https://drive.google.com/file/d/1mQd8Uc2Tzn95zsZdjkhsirbxHOJyENM_/view?usp=sharing)

Se juega con **cuatro tipos de programa**, que se abren **en este orden**:

| # | Programa | Proyecto | Clase | Puerto por omisión | Cuántos |
|---|---|---|---|---|---|
| 1 | **Directorio Central** | `Componentes/directorio-central` | `directorio.DirectorioCentralMain` | 5000 | Uno |
| 2 | **Broker** | `Componentes/broker` | `broker.MainBroker` | 5500 | Uno |
| 3 | **Partida** | `Componentes/Timbiriche_Arquisofts_final_final` | `com.mycompany.timbiriche_arquisofts.MainServidor` | 6000 | Uno |
| 4 | **Jugador** | `Componentes/Timbiriche_Arquisofts_final_final` | `com.mycompany.timbiriche_arquisofts.MainJugador` | uno libre | De 2 a 4 |

El Directorio, el Broker y la Partida no tienen ventana: se quedan corriendo en su consola. Cada Jugador abre su ventana.

Ningún nodo sabe dónde está el Broker: todos lo buscan **por nombre** (`BROKER`) en el Directorio. Los tópicos (`COMANDOS`, `EVENTOS`, `ERRORES`) los crea el Broker al arrancar. Una jugada viaja así: **Jugador → Broker → Partida → Broker → Jugadores**.

---

## 1. Requisitos

- **JDK 26** para el juego (su `pom.xml` usa `maven.compiler.release` 26). Red, Mensajería y el Directorio piden 21 o más.
- **Maven**, o el IDE (IntelliJ o NetBeans), que trae el suyo.
- Para jugar en varias computadoras: estar en la **misma red** (mismo Wi-Fi, hotspot, LAN o Tailscale).
- **Internet la primera vez que se compila**, para que Maven descargue las dependencias (por ejemplo **Gson**, que usan el juego y el Broker).

---

## 2. Preparación (una sola vez en cada computadora que vaya a correr algo)

El juego depende de **Mensajería**, y Mensajería depende de **Red**. Hay que **instalarlos** en el repositorio local de Maven (`~/.m2`) **en este orden**. Compilar con el botón "Build" del IDE **no basta**: tiene que ser `install`.

| Paso | Proyecto | IntelliJ | NetBeans | Terminal |
|---|---|---|---|---|
| 1 | `Componentes/Red` (padre de los 3 módulos) | Panel **Maven** → `Red` → *Lifecycle* → **install** | Clic derecho → **Clean and Build** | `mvn -f Componentes/Red/pom.xml install -DskipTests` |
| 2 | `Componentes/mensajeria` | Igual → **install** | **Clean and Build** | `mvn -f Componentes/mensajeria/pom.xml install` |
| 3 | `Componentes/broker` | **Reload** y compilar | **Clean and Build** | `mvn -f Componentes/broker/pom.xml compile` |
| 4 | `Componentes/Timbiriche_Arquisofts_final_final` | **Reload All Maven Projects** y luego compilar | **Reload POM** y **Clean and Build** | `mvn -U -f Componentes/Timbiriche_Arquisofts_final_final/pom.xml compile` |

> Si cambias código de Red o de Mensajería, **repite su `install`** antes de compilar el Broker y el juego; si no, el juego sigue usando la versión anterior.

---

## 3. Jugar en una sola computadora (para probar)

Abre **cada programa en su propia consola o configuración de ejecución**, en este orden, y espera a que el anterior diga que está escuchando.

### Desde terminal (en la carpeta `ProyectoArquitectura`)
```bash
# 1. Directorio Central  → "Directorio Central escuchando en 127.0.0.1:5000"
mvn -f Componentes/directorio-central/pom.xml compile exec:java \
    -Dexec.mainClass=directorio.DirectorioCentralMain \
    -Dexec.args="Componentes/directorio-central/config/directorio.config"

# 2. Broker (otra consola)  → "Broker 'BROKER' escuchando en 127.0.0.1:5500"
mvn -f Componentes/broker/pom.xml compile exec:java \
    -Dexec.mainClass=broker.MainBroker \
    -Dexec.args="Componentes/broker/config/broker.config"

# 3. Partida (otra consola)  → "Partida 'PARTIDA' escuchando en 127.0.0.1:6000"
mvn -f Componentes/Timbiriche_Arquisofts_final_final/pom.xml compile exec:java \
    -Dexec.mainClass=com.mycompany.timbiriche_arquisofts.MainServidor \
    -Dexec.args="Componentes/Timbiriche_Arquisofts_final_final/config/partida.config"

# 4. Un jugador por consola (repetir 2 a 4 veces)
mvn -f Componentes/Timbiriche_Arquisofts_final_final/pom.xml exec:java \
    -Dexec.mainClass=com.mycompany.timbiriche_arquisofts.MainJugador \
    -Dexec.args="Componentes/Timbiriche_Arquisofts_final_final/config/jugador.config"
```
Los archivos `.config` que vienen en el repo (`Componentes/directorio-central/config/`, `Componentes/broker/config/` y `Componentes/Timbiriche_Arquisofts_final_final/config/`) usan la IP genérica `127.0.0.1`, que sirve para jugar en una sola computadora. Para jugar en red, cada quien la cambia **solo en su computadora** (sección 4) y no la sube al repo. El del jugador trae `nodo.puerto=0` (cada jugador busca un puerto libre). Con `mvn -f` hay que pasar la ruta del `.config`, porque Java la busca desde la carpeta donde se lanzó el comando.

### Desde el IDE
Crea una configuración de ejecución (*Run Configuration*) por programa, con la clase principal de la tabla de arriba y **sin argumentos**: si la carpeta de trabajo (*Working directory*) es la del proyecto (`Componentes/directorio-central`, `Componentes/broker` o `Componentes/Timbiriche_Arquisofts_final_final`), se leen solos `config/directorio.config`, `config/broker.config`, `config/partida.config` y `config/jugador.config`. Ejecuta el Directorio, luego el Broker, luego la Partida y luego el Jugador varias veces (en IntelliJ activa *Allow multiple instances* en la configuración del Jugador).

---

## 4. Jugar en varias computadoras

### 4.1 Reparte los papeles
Ejemplo con tres computadoras:

| Computadora | IP (ejemplo) | Corre |
|---|---|---|
| A | `192.168.1.10` | Directorio Central + Broker + Partida + un Jugador |
| B | `192.168.1.11` | Un Jugador |
| C | `192.168.1.12` | Un Jugador |

Averigua la IP de cada una: `ip addr` o `hostname -I` (Linux), `ipconfig` (Windows) o `ipconfig getifaddr en0` (macOS). **La IP depende de la herramienta con la que se conecten**, así que revísenla antes de cada prueba:

| Herramienta | Las IP suelen empezar con | Dónde verla |
|---|---|---|
| Wi-Fi o cable de casa/escuela | `192.168.` o `10.` | La interfaz Wi-Fi o Ethernet (en Linux, `wlo1`/`wlan0` o `eno1`/`eth0`) |
| Hotspot de iPhone | `172.20.10.` (el iPhone es `.1`) | La interfaz Wi-Fi. El iPhone **no** muestra las IP de los conectados: cada quien ve la suya |
| Hotspot de Android | `192.168.` o `10.` (cambia según el teléfono) | La interfaz Wi-Fi |
| Tailscale | `100.` | La interfaz `tailscale0`, o `tailscale ip -4`. No cambia aunque cambies de red |

- **No** uses `127.0.0.1` en red: es la propia computadora y las demás no la alcanzan.
- **No** uses la dirección de **broadcast**: la que en `ip addr` aparece después de `brd` (por ejemplo `172.20.10.15` en el hotspot del iPhone o `x.x.x.255` en muchas redes). No es de ninguna computadora y nadie se podrá conectar.
- Si alguien se desconecta y se vuelve a conectar al hotspot o al Wi-Fi, su IP puede cambiar.

### 4.2 Archivos `.config`
El Directorio lee `directorio.config` con **su** IP y puerto (`directorio.ip`, `directorio.puerto`). Cada nodo (Broker, Partida y Jugador) lee un archivo `.config` con **solo dos datos**: su propia IP y puerto (con los que se registra en el Directorio) y la IP y puerto del Directorio. No sabe nada más de la red, **ni siquiera dónde está el Broker**: a los demás nodos los encuentra **por nombre** a través del Directorio.

```properties
# IP y puerto con los que este nodo se registra en el Directorio (puerto 0 = uno libre)
nodo.ip=192.168.1.11
nodo.puerto=7000
directorio.ip=192.168.1.10
directorio.puerto=5000
```

- `nodo.ip`: la IP de **esa** computadora, como la ven las demás.
- `nodo.puerto`: dónde escucha ese programa.
- `directorio.ip` / `directorio.puerto`: dónde corre el Directorio Central.
- Los comentarios (`#`) van en su **propia línea**: al final de un valor, se vuelven parte del valor.

> En varias computadoras, a cada Jugador **dale un puerto fijo** (por ejemplo `7000`), para poder abrirlo en el firewall. El puerto `0` (automático) solo sirve en una sola máquina.

| Computadora | Programa | Valores |
|---|---|---|
| A | Directorio Central | `directorio.config`: `directorio` = `192.168.1.10:5000` |
| A | Broker | `broker.config`: `nodo` = `192.168.1.10:5500`, `directorio` = `192.168.1.10:5000` |
| A | Partida | `partida.config`: `nodo` = `192.168.1.10:6000`, `directorio` = `192.168.1.10:5000` |
| A | Jugador | `jugador.config`: `nodo` = `192.168.1.10:7000`, `directorio` = `192.168.1.10:5000` |
| B | Jugador | `jugador.config`: `nodo` = `192.168.1.11:7000`, `directorio` = `192.168.1.10:5000` |
| C | Jugador | `jugador.config`: `nodo` = `192.168.1.12:7000`, `directorio` = `192.168.1.10:5000` |

La IP y puerto de `directorio.config` deben ser **los mismos** que `directorio.ip`/`directorio.puerto` en el `.config` de cada nodo. Edita los `.config` de cada computadora y arranca así:
```bash
# En A: Directorio
mvn -f Componentes/directorio-central/pom.xml compile exec:java \
    -Dexec.mainClass=directorio.DirectorioCentralMain \
    -Dexec.args="Componentes/directorio-central/config/directorio.config"

# En A: Broker
mvn -f Componentes/broker/pom.xml compile exec:java \
    -Dexec.mainClass=broker.MainBroker \
    -Dexec.args="Componentes/broker/config/broker.config"

# En A: Partida
mvn -f Componentes/Timbiriche_Arquisofts_final_final/pom.xml compile exec:java \
    -Dexec.mainClass=com.mycompany.timbiriche_arquisofts.MainServidor \
    -Dexec.args="Componentes/Timbiriche_Arquisofts_final_final/config/partida.config"

# En B: Jugador
mvn -f Componentes/Timbiriche_Arquisofts_final_final/pom.xml compile exec:java \
    -Dexec.mainClass=com.mycompany.timbiriche_arquisofts.MainJugador \
    -Dexec.args="Componentes/Timbiriche_Arquisofts_final_final/config/jugador.config"
```
En el IDE, la ruta del `.config` va en **Program arguments** (o déjalo vacío si la carpeta de trabajo es la del proyecto del juego).

### 4.3 Abre los puertos en el firewall
Cada computadora debe aceptar conexiones en **los puertos que usa**: la A en 5000, 5500, 6000 y 7000; B y C en 7000.

- **Fedora:** `sudo firewall-cmd --add-port=5000/tcp --add-port=5500/tcp --add-port=6000/tcp --add-port=7000/tcp`
  (se borra al reiniciar; agrega `--permanent` y luego `sudo firewall-cmd --reload` para dejarlo fijo)
- **Ubuntu:** `sudo ufw allow 5000:7000/tcp`
- **Windows** (PowerShell como administrador):
  `netsh advfirewall firewall add rule name="Timbiriche" dir=in action=allow protocol=TCP localport=5000,5500,6000,7000`

### 4.4 Cada computadora necesita la preparación
Cada computadora que corra un Jugador debe tener el proyecto y haber hecho la **sección 2** (instalar Red y Mensajería y compilar el juego).

---

## 5. Cómo se juega

1. **Registro:** escribe tu nombre, elige avatar y esquema de colores, y entra. Los avatares que ya tomaron otros aparecen ocupados.
2. **Sala de espera:** cada jugador vota **a favor** de empezar. La partida empieza cuando **todos** los presentes (mínimo 2) votaron a favor, o en cuanto entra el **cuarto** jugador. Puedes quitar tu voto o abandonar.
3. **Partida:** en tu turno, haz clic en un punto y luego en uno de los puntos marcados para trazar la línea. Si cierras un cuadro, sumas un punto y vuelves a tirar.
4. **Terminar antes:** "Proponer terminar" abre una votación; termina solo si **todos** votan a favor. Un voto en contra la cancela.
5. **Abandonar:** tus líneas se borran del tablero y la partida sigue con los demás; si queda un solo jugador, termina.
6. **Resultados:** al terminar, cada jugador ve la clasificación final.

Los errores (no es tu turno, nombre repetido, ya votaste…) aparecen en un mensaje en la ventana.

---

## 6. Al terminar

- Cierra las ventanas de los jugadores (al cerrar, cada uno se da de baja del Directorio).
- Detén la Partida, el Broker y el Directorio con **Ctrl+C** en su consola (o el botón *Stop* del IDE).
- **Para jugar otra partida, reinicia la Partida** (el Directorio y el Broker pueden seguir corriendo). El nodo Partida maneja una sola partida.

---

## 7. Problemas comunes

| Síntoma | Causa | Solución |
|---|---|---|
| `Could not find artifact mensajeria:componente-mensajeria` (o `Itson:...`) | Red/Mensajería no están instalados | Sección 2, con `install` y en orden. Luego compila el juego con `-U` |
| Los `import mensajeria...` salen en rojo en el IDE | Igual que arriba, o el IDE no recargó el `pom.xml` | Instalar y luego **Reload** del proyecto Maven |
| En consola aparece `Destinatario desconocido: BROKER` al abrir un jugador o la Partida | Durante el primer segundo, el nodo aún no conoce al Broker | Normal: cuando el Directorio anuncia al `BROKER`, el nodo se vuelve a suscribir solo. Espera un momento antes de registrarte |
| Los jugadores no reciben nada / la Partida no recibe comandos | El Broker no está corriendo, o se arrancó con otro Directorio | Arranca el Broker (paso 2) con el mismo `directorio.ip`/`directorio.puerto` |
| Te registras y no pasa nada | El registro se mandó en ese primer segundo y se perdió | Vuelve a intentarlo |
| `Address already in use` / el puerto está ocupado | Ya hay algo en ese puerto (otra instancia) | Cierra la instancia anterior o usa otro puerto |
| Un jugador de otra computadora nunca se conecta | IP equivocada (`127.0.0.1`), firewall cerrado o distinta red | Revisa `nodo.ip` y `directorio.ip` en su `.config`, el firewall (4.3) y que estén en la misma red |
| Los programas arrancan, pero nadie se registra (en consola: `Network is unreachable`) | En el `.config` quedó la dirección de broadcast (la de `brd` en `ip addr`, por ejemplo `172.20.10.15`) | Pon la IP real de la computadora (sección 4.1) |
| Ayer funcionaba y hoy no conecta | Cambió la IP (otro hotspot, otro Wi-Fi o se reconectó) | Vuelve a revisar la IP de cada uno y los `.config` |
| Mucho texto en la consola (`[ServidorTCP]`, `[Dispatcher]`…) | Lo imprime el componente de Red | Normal |
| Un jugador cerró a la fuerza (o perdió la red) y la partida se quedó esperando su turno | Todavía no se detectan desconexiones abruptas | Reiniciar la Partida. Cerrar la ventana normalmente sí funciona |
| Al terminar no se puede empezar otra partida | El nodo Partida maneja una sola partida | Reinicia la Partida |
| Si se reinicia el Directorio, nadie se ve | Los nodos no se vuelven a registrar solos | Reinicia también el Broker, la Partida y los Jugadores |

---

## 8. Modo local (sin red)

Para probar el juego sin red, en una sola máquina y un solo programa:
```bash
mvn -f Componentes/Timbiriche_Arquisofts_final_final/pom.xml compile exec:java \
    -Dexec.mainClass=com.mycompany.timbiriche_arquisofts.Timbiriche_Arquisofts -Dexec.args="3"
```
Abre 3 ventanas de jugador sobre la misma partida (el número es la cantidad de jugadores).
