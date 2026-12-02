# Cómo jugar Timbiriche en red

Se juega con **tres tipos de programa**, que se abren **en este orden**:

| # | Programa | Proyecto | Clase | Puerto por omisión | Cuántos |
|---|---|---|---|---|---|
| 1 | **Directorio Central** | `Componentes/directorio-central` | `directorio.DirectorioCentralMain` | 5000 | Uno |
| 2 | **Servidor** | `Componentes/Timbiriche_Arquisofts_final_final` | `com.mycompany.timbiriche_arquisofts.MainServidor` | 6000 | Uno |
| 3 | **Jugador** | `Componentes/Timbiriche_Arquisofts_final_final` | `com.mycompany.timbiriche_arquisofts.MainJugador` | uno libre | De 2 a 4 |

El Directorio y el Servidor no tienen ventana: se quedan corriendo en su consola. Cada Jugador abre su ventana.

---

## 1. Requisitos

- **JDK 26** para el juego (su `pom.xml` usa `maven.compiler.release` 26). Red, Mensajería y el Directorio piden 21 o más.
- **Maven**, o el IDE (IntelliJ o NetBeans), que trae el suyo.
- Para jugar en varias computadoras: estar en la **misma red** (mismo Wi-Fi o LAN).

---

## 2. Preparación (una sola vez en cada computadora que vaya a correr algo)

El juego depende de **Mensajería**, y Mensajería depende de **Red**. Hay que **instalarlos** en el repositorio local de Maven (`~/.m2`) **en este orden**. Compilar con el botón "Build" del IDE **no basta**: tiene que ser `install`.

| Paso | Proyecto | IntelliJ | NetBeans | Terminal |
|---|---|---|---|---|
| 1 | `Componentes/Red` (padre de los 3 módulos) | Panel **Maven** → `Red` → *Lifecycle* → **install** | Clic derecho → **Clean and Build** | `mvn -f Componentes/Red/pom.xml install -DskipTests` |
| 2 | `Componentes/mensajeria` | Igual → **install** | **Clean and Build** | `mvn -f Componentes/mensajeria/pom.xml install` |
| 3 | `Componentes/Timbiriche_Arquisofts_final_final` | **Reload All Maven Projects** y luego compilar | **Reload POM** y **Clean and Build** | `mvn -U -f Componentes/Timbiriche_Arquisofts_final_final/pom.xml compile` |

> Si cambias código de Red o de Mensajería, **repite su `install`** antes de compilar el juego; si no, el juego sigue usando la versión anterior.

---

## 3. Jugar en una sola computadora (para probar)

Abre **cada programa en su propia consola o configuración de ejecución**, en este orden, y espera a que el anterior diga que está escuchando.

### Desde terminal (en la carpeta `ProyectoArquitectura`)
```bash
# 1. Directorio Central  → "Directorio Central escuchando en 127.0.0.1:5000"
mvn -f Componentes/directorio-central/pom.xml compile exec:java \
    -Dexec.mainClass=directorio.DirectorioCentralMain

# 2. Servidor (otra consola)  → "Servidor 'SERVIDOR' escuchando en 127.0.0.1:6000"
mvn -f Componentes/Timbiriche_Arquisofts_final_final/pom.xml compile exec:java \
    -Dexec.mainClass=com.mycompany.timbiriche_arquisofts.MainServidor

# 3. Un jugador por consola (repetir 2 a 4 veces)
mvn -f Componentes/Timbiriche_Arquisofts_final_final/pom.xml exec:java \
    -Dexec.mainClass=com.mycompany.timbiriche_arquisofts.MainJugador
```
Sin argumentos, todo usa `127.0.0.1` y cada jugador busca un puerto libre.

### Desde el IDE
Crea una configuración de ejecución (*Run Configuration*) por programa, con la clase principal de la tabla de arriba y **sin argumentos**. Ejecuta el Directorio, luego el Servidor y luego el Jugador varias veces (en IntelliJ activa *Allow multiple instances* en la configuración del Jugador).

---

## 4. Jugar en varias computadoras

### 4.1 Reparte los papeles
Ejemplo con tres computadoras:

| Computadora | IP (ejemplo) | Corre |
|---|---|---|
| A | `192.168.1.10` | Directorio Central + Servidor + un Jugador |
| B | `192.168.1.11` | Un Jugador |
| C | `192.168.1.12` | Un Jugador |

Averigua la IP de cada una: `ip addr` (Linux), `ipconfig` (Windows) o `ifconfig` (macOS). Usa la de la red local (suele empezar con `192.168.` o `10.`), **no** `127.0.0.1`.

### 4.2 Argumentos
Los tres programas reciben: **`[ipLocal] [puerto] [ipDirectorio] [puertoDirectorio]`**

- `ipLocal`: la IP de **esa** computadora, como la ven las demás.
- `puerto`: dónde escucha ese programa.
- `ipDirectorio` / `puertoDirectorio`: dónde corre el Directorio Central.

> En varias computadoras, a cada Jugador **dale un puerto fijo** (por ejemplo `7000`), para poder abrirlo en el firewall. El puerto automático solo sirve en una sola máquina.

| Computadora | Programa | Argumentos |
|---|---|---|
| A | Directorio Central | `192.168.1.10 5000` |
| A | Servidor | `192.168.1.10 6000 192.168.1.10 5000` |
| A | Jugador | `192.168.1.10 7000 192.168.1.10 5000` |
| B | Jugador | `192.168.1.11 7000 192.168.1.10 5000` |
| C | Jugador | `192.168.1.12 7000 192.168.1.10 5000` |

Con terminal se pasan así:
```bash
# En A: Directorio
mvn -f Componentes/directorio-central/pom.xml compile exec:java \
    -Dexec.mainClass=directorio.DirectorioCentralMain -Dexec.args="192.168.1.10 5000"

# En A: Servidor
mvn -f Componentes/Timbiriche_Arquisofts_final_final/pom.xml compile exec:java \
    -Dexec.mainClass=com.mycompany.timbiriche_arquisofts.MainServidor \
    -Dexec.args="192.168.1.10 6000 192.168.1.10 5000"

# En B: Jugador
mvn -f Componentes/Timbiriche_Arquisofts_final_final/pom.xml compile exec:java \
    -Dexec.mainClass=com.mycompany.timbiriche_arquisofts.MainJugador \
    -Dexec.args="192.168.1.11 7000 192.168.1.10 5000"
```
En el IDE, los mismos valores van en el campo **Program arguments** de cada configuración.

### 4.3 Abre los puertos en el firewall
Cada computadora debe aceptar conexiones en **los puertos que usa**: la A en 5000, 6000 y 7000; B y C en 7000.

- **Fedora:** `sudo firewall-cmd --add-port=5000/tcp --add-port=6000/tcp --add-port=7000/tcp`
  (se borra al reiniciar; agrega `--permanent` y luego `sudo firewall-cmd --reload` para dejarlo fijo)
- **Ubuntu:** `sudo ufw allow 5000:7000/tcp`
- **Windows** (PowerShell como administrador):
  `netsh advfirewall firewall add rule name="Timbiriche" dir=in action=allow protocol=TCP localport=5000,6000,7000`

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
- Detén el Servidor y el Directorio con **Ctrl+C** en su consola (o el botón *Stop* del IDE).
- **Para jugar otra partida, reinicia el Servidor** (el Directorio puede seguir corriendo). El servidor maneja una sola partida.

---

## 7. Problemas comunes

| Síntoma | Causa | Solución |
|---|---|---|
| `Could not find artifact mensajeria:componente-mensajeria` (o `Itson:...`) | Red/Mensajería no están instalados | Sección 2, con `install` y en orden. Luego compila el juego con `-U` |
| Los `import mensajeria...` salen en rojo en el IDE | Igual que arriba, o el IDE no recargó el `pom.xml` | Instalar y luego **Reload** del proyecto Maven |
| En consola aparece `Destinatario desconocido: SERVIDOR` al abrir un jugador | Durante el primer segundo, el jugador aún no conoce al servidor | Normal; se corrige solo. Espera un momento antes de registrarte |
| Te registras y no pasa nada | El registro se mandó en ese primer segundo y se perdió | Vuelve a intentarlo |
| `Address already in use` / el puerto está ocupado | Ya hay algo en ese puerto (otra instancia) | Cierra la instancia anterior o usa otro puerto |
| Un jugador de otra computadora nunca se conecta | IP equivocada (`127.0.0.1`), firewall cerrado o distinta red | Revisa `ipLocal`, `ipDirectorio`, el firewall (4.3) y que estén en la misma red |
| Mucho texto en la consola (`[ServidorTCP]`, `[Dispatcher]`…) | Lo imprime el componente de Red | Normal |
| Un jugador cerró a la fuerza (o perdió la red) y la partida se quedó esperando su turno | Todavía no se detectan desconexiones abruptas | Reiniciar el Servidor. Cerrar la ventana normalmente sí funciona |
| Al terminar no se puede empezar otra partida | El servidor maneja una sola partida | Reinicia el Servidor |
| Si se reinicia el Directorio, nadie se ve | Los nodos no se vuelven a registrar solos | Reinicia también el Servidor y los Jugadores |

---

## 8. Modo local (sin red)

Para probar el juego sin red, en una sola máquina y un solo programa:
```bash
mvn -f Componentes/Timbiriche_Arquisofts_final_final/pom.xml compile exec:java \
    -Dexec.mainClass=com.mycompany.timbiriche_arquisofts.Timbiriche_Arquisofts -Dexec.args="3"
```
Abre 3 ventanas de jugador sobre la misma partida (el número es la cantidad de jugadores).
