# StairSteps

Juego de la escalera para 4 agentes inteligentes, hecho como app Android en Kotlin.

En cada ronda los 4 jugadores eligen **a la vez y sin ver a los demás** un número: 1, 3 o 5.
Gana el primero que llegue al escalón 20. La gracia está en que no basta con elegir bien:
hay que **adivinar qué van a hacer los demás**. Por eso es un buen terreno para probar agentes
que aprenden, y en este proyecto hemos ido de agentes al azar hasta agentes que aprenden solos
jugando miles de partidas.

---

## Reglas

1. **Número único.** Solo sube quien elige un número que **nadie más** ha elegido, y sube ese número
   de escalones. Si coincides de número con alguien, te quedas quieto.
2. **Escalón compartido.** Si después de moverte acabas en el mismo escalón que otro jugador,
   **bajáis los dos 1**. Solo cuenta si alguno se ha movido en esa ronda. La salida (0) y la meta no cuentan.
3. **No ser predecible.** Si eliges el mismo número 3 rondas seguidas, esa ronda no subes aunque tu
   número sea único. Tu número sigue contando para que los demás coincidan contigo.
4. **Casillas especiales:**
   - **Trampa** (escalones 8 y 16): quien cae retrocede 3.
   - **Anti-líder** (escalones 6 y 13): si alguien que no va primero cae aquí, el líder retrocede 3
     (si hay empate en cabeza, retroceden todos los empatados).

El escalón compartido y las casillas se miran en el sitio donde caes al moverte, y se aplican una sola
vez: **no se encadenan**. Si bajas a una trampa por compartir escalón, no pasa nada más.

Todas las cifras (escalones para ganar, rondas máximas, bajada por escalón compartido, repeticiones,
retroceso y posición de las casillas) están en `Rules.kt` y se pueden cambiar desde la pantalla de torneo.

La idea que une todas las reglas es **"leer al rival y no ser predecible"**: quien juega siempre igual
acaba coincidiendo con los demás o castigado por repetir, y quien mejor adivina a los demás es quien avanza.

---

## Cómo ha ido evolucionando el juego

**1. La base.** Partimos de un prototipo en JADE y lo pasamos a Android. Solo había un tipo de agente
(Random), la regla del número único y una pantalla con una consola donde se ve lo que pasa en cada ronda.

**2. Los primeros agentes.** Añadimos agentes muy simples (Uno, Tres, Cinco, UnoTresCinco) y unos
desplegables para elegir quién juega en cada puesto.

**3. Más profundidad.** El juego básico se quedaba corto: con 3 números hay muy poco que pensar. Le dimos
vueltas a muchas ideas (energía, eventos aleatorios, equipos, subastas, apuestas...) y nos quedamos con
pocas que encajaran entre sí, para que el juego siguiera siendo fácil de entender:
- castigar las coincidencias,
- las **casillas especiales** (la casilla anti-líder fue idea de uno de nosotros),
- la regla de **no repetir**, para castigar a quien es predecible.

Descartamos meter muchas reglas a la vez porque luego es muy difícil equilibrar el juego y entrenar a los agentes.

**4. Estrategias, EXP3 y torneos.** Hicimos estrategias con ideas distintas, nuestro primer agente que
aprende (EXP3) y una pantalla de **torneo** para jugar cientos o miles de partidas y sacar estadísticas.

**5. Arreglar el equilibrio gracias a los datos.** Al principio, coincidir de número hacía **bajar** un escalón.
Con los torneos vimos que eso rompía el juego: con 4 jugadores y solo 3 números **siempre coinciden al menos dos**,
así que había unas 35 coincidencias por partida, en el 75-90 % de las partidas nadie llegaba a la meta
antes de la ronda 50, y los agentes que no usan el azar se quedaban atascados para siempre.
Lo cambiamos por la regla del **escalón compartido**: coincidir de número solo te deja quieto, y lo que
hace bajar es acabar en el mismo escalón que otro. Con eso:
- las partidas duran unas 24-29 rondas,
- casi siempre alguien llega a la meta,
- y aparece una dimensión nueva: además del número, importa **dónde caes respecto a los demás**.

**6. Q-learning y MARL.** Añadimos un agente que aprende desde cero con aprendizaje por refuerzo, guarda
lo aprendido en el móvil, y un modo de torneo que separa **entrenar** de **evaluar** para medir de forma justa.

---

## Agentes y estrategias

Están en `app/src/main/java/com/psi/stairsteps/agents/`. Cada agente está entero en su propio archivo.

### Agentes sencillos (sirven de referencia y de rivales fáciles)

| Agente | Qué hace |
|---|---|
| **Random** | Elige al azar. Es el listón: con 4 jugadores, ganar más del 25 % es jugar mejor que el azar. |
| **Uno / Tres / Cinco** | Siempre el mismo número. Son muy fáciles de leer y la regla de no repetir los hunde. |
| **UnoTresCinco** | Va rotando 3, 5, 1, 3, 5, 1... Parece variado, pero es totalmente previsible. |

### Estrategias con una idea detrás

| Agente | Idea |
|---|---|
| **Codicioso** | Agresivo: siempre quiere el 5. Si le tocaría repetirlo por tercera vez, elige 3. |
| **AntiÚltimo** | Supone que cada rival va a repetir lo de la ronda anterior y elige el número más alto que quedó libre. Es la forma más simple de "adivinar al rival" (*mejor respuesta a la última jugada*). |
| **Frecuencias** | Cuenta qué ha elegido cada rival durante la partida y calcula, para cada número, la probabilidad de que quede libre y el riesgo de acabar en el mismo escalón que alguien. Elige el número con más ganancia esperada. En teoría de juegos esto se llama ***fictitious play***. |
| **Posicional** | No mira a los rivales, mira el **tablero**: va a por la meta, busca las casillas anti-líder si no va primero, evita las trampas y los escalones donde está o puede caer un rival. |
| **Saboteador** | Si el líder se escapa (le saca 6 o más), copia el número que más usa el líder para coincidir con él y que no suba. No le hace ganar mucho, pero cambia quién gana y da partidas más interesantes. |

### Agentes que aprenden

| Agente | Idea |
|---|---|
| **EXP3** | Aprende **a qué estrategia hacer caso** según los rivales que tiene delante. |
| **QLearning** | Aprende **desde cero** qué número le conviene en cada situación, solo a base de jugar. |

---

## EXP3: aprender a qué estrategia hacer caso

Investigando cómo hacer que un agente eligiera entre varias estrategias según cómo jueguen los rivales,
dimos con los ***multi-armed bandits*** y, en concreto, con el algoritmo **EXP3**
(*Exponential-weight algorithm for Exploration and Exploitation*).

El nombre viene de las tragaperras ("bandidos de un brazo"): tienes varias máquinas, no sabes cuál da más
premio, y tienes que repartir tus jugadas entre **probar** máquinas (explorar) y **usar la que mejor va**
(aprovechar). EXP3 es la versión pensada para cuando las máquinas pueden cambiar en tu contra, como
pasa con rivales que también se adaptan.

**Cómo lo usamos.** EXP3 no tiene estrategia propia: tiene un **equipo de asesores** (Codicioso, AntiÚltimo,
Frecuencias, Posicional, Saboteador y Aleatorio), cada uno con un **peso** que empieza en 1.

En cada ronda:
1. **Calcula la probabilidad de cada asesor**: el 90 % se reparte según los pesos y el 10 % a partes iguales.
   Así ningún asesor desaparece del todo y siempre sigue explorando.
2. **Sortea** qué asesor le aconseja y juega lo que ese asesor diga.
3. Al acabar la ronda, **mira cuánto ha subido o bajado** y lo convierte en una nota entre 0 y 1.
4. **Sube el peso** del asesor que siguió según esa nota: `peso × e^(0,1 · nota / probabilidad / 6)`.
   Se divide entre la probabilidad para no perjudicar a los asesores que salen poco.

Todos los asesores ven el resultado de cada ronda, para que su historial esté al día cuando les toque.
Los pesos se conservan de una partida a otra dentro de un torneo, así que va aprendiendo qué funciona
**contra esos rivales concretos**. En el informe del torneo se ve a qué asesores ha acabado haciendo caso.

**Lo que hemos visto:** contra rivales previsibles gana casi siempre (alrededor del 98 %), y **el mismo agente
elige asesores distintos según la mesa**. Su punto débil es que aprende por los escalones de cada ronda, no
por ganar la partida, y contra buenas estrategias se queda corto. Eso nos llevó al Q-learning.

---

## Q-learning: aprender desde cero

El agente lleva una **tabla Q**: para cada **situación** de la partida guarda cuánto vale elegir 1, 3 o 5.
Al principio todo vale 0: no sabe nada.

**La situación** se resume en cuatro datos (en total, unas 1300 combinaciones posibles):
- a qué distancia está del líder: es líder / a 5 o menos / a más de 5;
- qué número no puede repetir;
- a dónde le lleva cada número: a la meta, a una casilla anti-líder, a algo malo (trampa o escalón donde
  está o puede caer un rival) o a un escalón normal;
- qué número eligieron más los rivales en la ronda anterior. Esto es lo que le permite "leer al rival".

**En cada ronda:**
1. Mira en qué situación está y elige el número con más valor en la tabla. A veces elige al azar para
   **explorar**: al principio el 30 % de las veces, y baja hasta el 5 % según entrena.
2. Recibe una **recompensa**: los escalones que ha subido o bajado, más **+10 si gana** la partida o **−5 si gana otro**.
   El premio final hace que aprenda a ganar, no solo a sumar escalones.
3. Corrige la tabla con la fórmula de Q-learning:

   `Q[situación, número] += 0,1 · (recompensa + 0,9 · mejor Q de la situación siguiente − Q[situación, número])`

   Es decir, lo que creía que valía esa jugada se acerca un poco a lo que ha valido de verdad,
   más lo que espera conseguir a partir de ahí.

**Lo aprendido se guarda en el móvil.** Al acabar un torneo se guarda la tabla del primer QLearning de la mesa,
y cualquier QLearning de una partida o torneo posterior empieza con ella. En la partida normal solo juega,
sin seguir aprendiendo. El botón **Olvidar lo aprendido** lo borra todo.

### MARL: varios agentes aprendiendo a la vez

Si ponemos varios QLearning en la misma mesa, cada uno con su propia tabla y aprendiendo a la vez, tenemos
**MARL** (*Multi-Agent Reinforcement Learning*) en su forma más sencilla, el ***Independent Q-Learning***.

Lo difícil es que **cada agente es parte del entorno de los demás**: mientras uno aprende, los otros cambian,
y lo que funcionaba deja de funcionar.

Un resultado curioso: con 4 QLearning entrenados y evaluados sin azar, dos se reparten las victorias y los
otros dos **no ganan nunca**, porque sus elecciones se bloquean siempre igual. Es una lección típica de MARL:
en juegos en los que todos eligen a la vez, ser predecible se paga, y lo óptimo suele ser mezclar jugadas al azar.

---

## Torneos y estadísticas

Desde la pantalla principal, botón **Torneo**. Se eligen los 4 agentes, el número de partidas (hasta 10.000)
y las reglas. Para cada agente salen:
- el % de victorias y de empates;
- los escalones medios al final;
- por partida: cuántas veces coincidió de número, cuántas compartió escalón, cuántas cayó en trampas y
  cuántos golpes anti-líder recibió;
- en EXP3, a qué asesores ha acabado haciendo caso; en QLearning, cuántas situaciones conoce y cuánto ha entrenado.

Los mismos agentes juegan todas las partidas, así que los que aprenden conservan lo aprendido.

**Entrenar y luego evaluar.** Si ponemos *Partidas de entrenamiento* mayor que 0, primero se juegan esas
partidas aprendiendo, y después el *Número de partidas* con el aprendizaje apagado. Las estadísticas
salen solo de esta segunda parte, que es la forma justa de medir lo aprendido. Con 0, los agentes aprenden
durante todo el torneo.

### Algunos resultados que hemos medido

Con las reglas por defecto y 1000-2000 partidas por torneo (los números cambian un poco en cada ejecución):

| Mesa | Resultado |
|---|---|
| 4 Random | Unos 25 % cada uno, como debe ser |
| Codicioso, AntiÚltimo, Frecuencias, Posicional | Frecuencias gana alrededor del 75 % y AntiÚltimo el 0 % |
| EXP3 contra UnoTresCinco, Uno y Cinco | EXP3 gana alrededor del 98 % |
| QLearning (1 partida de entrenamiento) contra EXP3, Frecuencias y Posicional | QLearning gana alrededor del 11 %: aún no sabe nada |
| La misma mesa tras 5000 partidas de entrenamiento | QLearning gana alrededor del 75 %, EXP3 un 5 % |
| QLearning entrenado contra 3 Random | QLearning gana alrededor del 53 % |

---

## Cómo enseñar la inteligencia de la app (unos 10 minutos)

**Antes de empezar:** en la pantalla de torneo, pulsar **Restaurar reglas** y **Olvidar lo aprendido**.
Conviene ensayarlo una vez. Mientras se juega un torneo largo, no tocar la pantalla hasta que salgan los resultados.

1. **El juego.** Partida normal con 4 Random y "Jugar ronda" varias veces. Explicar las reglas sobre la consola.
   La idea clave es que no basta con elegir bien: hay que adivinar a los demás.
2. **El listón del azar.** Torneo con 4 Random y 1000 partidas: unos 25 % cada uno. Ganar más que eso es jugar mejor que el azar.
3. **Estrategias pensadas a mano.** Torneo con Codicioso, AntiÚltimo, Frecuencias y Posicional (1000 partidas).
   Frecuencias gana alrededor del 75 %: modelar al rival funciona.
4. **EXP3 se adapta.** Dos torneos de 1000 partidas:
   - EXP3 contra UnoTresCinco, Uno y Cinco: gana casi siempre.
   - EXP3 contra Posicional, AntiÚltimo y Saboteador.

   Señalar en el informe que **en cada mesa hace caso a asesores distintos**.
5. **Q-learning aprende desde cero.** Mesa: QLearning, EXP3, Frecuencias y Posicional, con 1000 partidas de evaluación.
   - **Antes:** *Partidas de entrenamiento* = 1. QLearning gana alrededor del 11 %.
   - **Después:** *Partidas de entrenamiento* = 5000. QLearning gana alrededor del 75 %.

   Mismas reglas y mismos rivales: lo único que ha cambiado es la experiencia.
6. **Lo aprendido se queda.**
   - Torneo de QLearning contra 3 Random, sin entrenamiento: gana alrededor del 53 %, aunque nunca había jugado contra ellos.
   - Partida normal con QLearning y 3 Random, ronda a ronda, viendo cómo evita compartir escalón y va a por la meta.
7. **MARL (al final, porque sobrescribe lo aprendido).** Pulsar **Olvidar lo aprendido** y jugar un torneo con
   4 QLearning, 5000 de entrenamiento y 1000 de evaluación. Comentar el bloqueo entre agentes deterministas.

La progresión que se ve es:
**azar → reglas fijas → modelar al rival (Frecuencias) → elegir estrategia según los rivales (EXP3) →
aprender sin reglas escritas (Q-learning) → varios aprendiendo a la vez (MARL)**.
Y todo medido con cientos de partidas, separando entrenamiento y evaluación, no con una partida suelta.

---

## Archivos importantes (`app/src/main/java/com/psi/stairsteps/`)

| Archivo | Qué hace |
|---|---|
| `Rules.kt` | Todas las reglas configurables |
| `Game.kt` | Desarrollo de una partida, ronda a ronda |
| `Tournament.kt` | Juega muchas partidas y calcula las estadísticas |
| `QTableStorage.kt` | Guarda en el móvil lo aprendido por el QLearning |
| `MainActivity.kt` + `res/layout/activity_main.xml` | Pantalla de partida, con consola |
| `TournamentActivity.kt` + `res/layout/activity_tournament.xml` | Pantalla de torneo |
| `agents/Agent.kt` | Clase base de todos los agentes |
| `agents/AgentList.kt` | Lista de agentes que salen en los desplegables |
| `agents/*Agent.kt` | Un archivo por agente |
| `app/src/test/.../GameTest.kt`, `AgentsTest.kt`, `QLearningTest.kt` | Tests de las reglas y de los agentes |

## Cómo añadir un agente nuevo

1. Crea `agents/MiAgente.kt`:
   ```kotlin
   class MiAgente(name: String) : Agent(name) {
       override fun chooseNumber(myIndex: Int, scores: List<Int>): Int {
           // scores[myIndex] es tu escalón; el resto, los de los rivales
           return 5 // tu estrategia aquí
       }
   }
   ```
2. Si quieres que recuerde lo que pasa, sobrescribe también `onRoundResult(myIndex, choices, steps, scores)`
   y guarda lo que te interese. `onNewGame()` sirve para borrarlo al empezar otra partida.
3. En `agents/AgentList.kt`, añade su nombre a `AGENT_TYPES` y una línea en `createAgent()`:
   ```kotlin
   "MiAgente" -> MiAgente(name)
   ```
   Así aparecerá en los desplegables de las dos pantallas.

## Ejecutar

- App: botón ▶ de Android Studio.
- Tests: `./gradlew :app:testDebugUnitTest`
