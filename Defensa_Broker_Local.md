# Defensa: ¿por qué el nodo jugador también tiene un Broker?

**Pregunta del profesor:** si ya existe un Broker en el nodo central, ¿hace falta otro en el nodo jugador?

**Respuesta corta:** sí. El Broker del central **no** reparte mensajes entre nodos; es local, igual que el del jugador. Cada nodo tiene su propio **bus de eventos local**, y lo que viaja entre nodos lo llevan **Mensajería y el Directorio**, a través del `PuenteMensajeria`. Las dos mitades son simétricas: no hay un Broker "del sistema" y otro sobrante.

---

## 1. Aclaración: qué hace cada pieza

```
 NODO JUGADOR                                              NODO CENTRAL
 ┌──────────────────────────────┐                          ┌──────────────────────────────┐
 │ Modelo → Emisor              │                          │            Ejecutor → Partida│
 │            │ publica         │                          │ consume ↑      │ publica     │
 │            ▼ COMANDOS        │                          │ COMANDOS       ▼ EVENTOS     │
 │        [Broker local]        │                          │        [Broker local]        │
 │            │                 │                          │                │             │
 │            ▼                 │     Mensajería + Red     │                ▼             │
 │   PuenteMensajeria  ◄────────┼──────────────────────────┼────►  PuenteMensajeria       │
 │            │ publica         │      (entre nodos)       │                              │
 │            ▼ EVENTOS         │                          │                              │
 │        [Broker local]        │                          │                              │
 │            ▼                 │                          │                              │
 │   Aplicador → Partida réplica│                          │                              │
 └──────────────────────────────┘                          └──────────────────────────────┘
```

| Pieza | Alcance | Responsabilidad |
|---|---|---|
| `Broker` | Dentro de un nodo | Entregar cada evento a los componentes suscritos a su tópico |
| `PuenteMensajeria` | Frontera del nodo | Traducir entre tópicos (EDA) y destinatarios (Mensajería) |
| Mensajería + Directorio | Entre nodos | Transporte: buzones, direcciones, ALIVE |

---

## 2. Argumentos

### 2.1 Los componentes no saben si el otro lado es local o remoto
- El `Emisor` publica en `COMANDOS` **sin saber** que el `Ejecutor` está en otra computadora.
- El `Aplicador` recibe `EVENTOS` **sin saber** que llegaron por TCP.

Consecuencias:
- Si cambia la Red o la Mensajería, **solo cambia el Puente**.
- Se pueden conectar los dos Brokers directamente, sin Mensajería, y **probar el juego completo en un solo proceso**.

### 2.2 El Puente no conoce a sus consumidores
Sin Broker, el Puente tendría que tener referencias directas al `Aplicador`, a quien maneje los errores y a quien maneje las desconexiones. Cada consumidor nuevo obligaría a **modificar el Puente**.

Con el Broker, el Puente solo lee el tópico del mensaje y publica:

```java
publisher.publicar(Topicos.valueOf(Json.extraer(json, "topico")), json);
```

### 2.3 Es el mismo código en los dos nodos
`Broker`, `PuenteMensajeria`, `Json` y `Topicos` son **idénticos** en el jugador y en el central. Lo único que cambia es lo que suscribe cada Ensamblador:

```java
// Nodo jugador
broker.suscribir(Topicos.COMANDOS, puente);
broker.suscribir(Topicos.EVENTOS,  aplicador);
broker.suscribir(Topicos.ERRORES,  aplicador);

// Nodo central
broker.suscribir(Topicos.COMANDOS, ejecutor);
broker.suscribir(Topicos.EVENTOS,  puente);
broker.suscribir(Topicos.ERRORES,  puente);
```

### 2.4 Cada pieza se prueba de forma aislada
Para probar el `Aplicador` basta publicar un evento en un Broker local, sin levantar red ni servidor.

### 2.5 Se extiende sin modificar lo existente (ejemplo: chat)
Si se agrega un chat (otro MVC + Dominio):

| Se **agrega** | Se **modifica** | **No se toca** |
|---|---|---|
| MVC + Dominio del chat, su Emisor y su Aplicador | `Topicos` (+`CHAT`) y unas líneas del Ensamblador | Emisor, Aplicador, Puente y Broker del juego; MVC + Dominio del juego; Mensajería; Red |

> Formulación precisa: **"sin modificar ningún componente existente, solo agregando"**. No decir "sin tocar nada", porque el enum y el Ensamblador sí cambian.

---

## 3. Objeciones probables y respuesta

**"Hoy cada tópico tiene un solo consumidor; el Broker es indirección de más."**
Es cierto que hoy hay pocos consumidores. Pero la alternativa no es "nada": sería un `switch` dentro del Puente que llame a cada consumidor, que es un broker hecho a mano y fijo en el código. El Broker local es una clase de unas 20 líneas y elimina ese acoplamiento.

**"¿No es generalidad especulativa?"**
No, porque los argumentos 2.1 a 2.4 se cumplen **hoy**, con el juego tal como está. El chat es solo un ejemplo adicional de extensión.

**"¿Qué pasa si un consumidor lanza una excepción?"**
El Broker entrega en el mismo hilo, así que la excepción subiría hasta quien publicó. Por eso el Broker debe envolver cada entrega en `try/catch`, para que un consumidor con fallas no afecte a los demás ni al publicador.

**"¿Por qué no un único Broker en el central al que se conecten todos?"**
Eso es, en la práctica, lo que ya ocurre: todo el tráfico entre nodos pasa por el central (topología estrella). La diferencia es que el transporte lo resuelve Mensajería, y el Broker local de cada nodo resuelve la entrega interna. Mezclar ambas cosas en un solo Broker remoto obligaría a los componentes a conocer la red.

---

## 4. Orden sugerido para la exposición
1. Aclarar que los dos Brokers son locales y que Mensajería conecta los nodos (sección 1).
2. Los componentes no saben si el otro lado es local o remoto (2.1).
3. El Puente no conoce a sus consumidores (2.2).
4. El mismo código sirve en los dos nodos (2.3).
5. El chat como ejemplo de extensión sin modificar lo existente (2.5).
