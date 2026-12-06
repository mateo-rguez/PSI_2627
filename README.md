# StairSteps

Juego de la escalera para 4 agentes. En cada ronda todos eligen a la vez 1, 3 o 5.
Gana el primero en llegar a 20 escalones.

## Reglas

1. **Número único**: solo sube quien haya elegido un número que **nadie más** eligió, y sube ese número de escalones.
   Si coincides de número con alguien, te quedas quieto.
2. **Escalón compartido**: si después de moverte acabas en el mismo escalón que otro jugador, **bajáis los dos 1**.
   Solo cuenta si alguno se ha movido en esa ronda; la salida (0) y la meta no cuentan.
3. **No ser predecible**: si eliges el mismo número 3 rondas seguidas, esa ronda no subes aunque tu número sea único.
4. **Casillas especiales** (se miran justo después de moverse y solo si has cambiado de escalón;
   como el escalón compartido, se miran en el sitio donde caes, así que los efectos no se encadenan):
   - **Trampa** (8 y 16): quien cae retrocede 3.
   - **Anti-líder** (6 y 13): si alguien que no es el líder cae, el líder (o los empatados en cabeza) retrocede 3.

Todos los valores están en `Rules.kt` (`Rules.collisionPenalty`, `Rules.repeatLimit`, `Rules.trapSquares`...)
y se pueden cambiar desde la pantalla de torneo sin tocar el código.

## Agentes (`app/src/main/java/com/psi/stairsteps/agents/`)

Cada agente está entero en su archivo (aunque eso repita algo de código), para que se entienda sin saltar a otros.

| Agente | Archivo | Idea |
|---|---|---|
| Random | `RandomAgent.kt` | Al azar |
| Uno / Tres / Cinco | `OneAgent.kt`... | Siempre el mismo número |
| UnoTresCinco | `OneThreeFiveAgent.kt` | 3, 5, 1, 3, 5, 1... |
| Codicioso | `GreedyAgent.kt` | Siempre 5 (3 si le tocaría repetir demasiado) |
| AntiÚltimo | `AntiLastAgent.kt` | Supone que los rivales repiten y elige el número más alto que quedó libre en la ronda anterior |
| Frecuencias | `FrequencyAgent.kt` | Cuenta qué elige cada rival y elige el número con más ganancia esperada (*fictitious play*) |
| Posicional | `PositionalAgent.kt` | Mira el tablero: busca la meta y las casillas anti-líder, evita las trampas |
| Saboteador | `SaboteurAgent.kt` | Si el líder se escapa, copia su número favorito para chocar con él |
| EXP3 | `Exp3Agent.kt` | **Aprende**: sigue a los demás agentes como "asesores" y da más peso a los que le funcionan |

### EXP3 en una frase

Tiene un equipo de asesores (los agentes de arriba), cada uno con un peso. En cada ronda sortea a cuál
hace caso (los de más peso salen más), mira cuánto ha subido y premia al asesor que eligió. Los pesos se
conservan entre partidas, así que en un torneo va aprendiendo qué funciona contra esos rivales. Es un
*multi-armed bandit*; los detalles están comentados en `Exp3Agent.kt`.

## Torneo

En la app, botón **Torneo**: eliges 4 agentes, el número de partidas (por ejemplo 1000) y las reglas, y al
pulsar **Jugar torneo** salen, para cada agente:
- % de victorias y de empates;
- escalones medios al final;
- colisiones, trampas y golpes anti-líder por partida;
- en EXP3, qué asesores ha acabado prefiriendo.

Los mismos agentes juegan todas las partidas, así que los que aprenden conservan lo aprendido.
El código está en `Tournament.kt` (cálculo) y `TournamentActivity.kt` (pantalla).

## Archivos importantes (`app/src/main/java/com/psi/stairsteps/`)

| Archivo | Qué hace | Equivalente en JADE |
|---|---|---|
| `agents/Agent.kt` | Clase base de todos los agentes | — |
| `agents/RandomAgent.kt` | Agente que elige al azar | `RandomAgent.java` |
| `agents/AgentList.kt` | Lista de agentes que salen en los desplegables | — |
| `Rules.kt` | Reglas configurables | — |
| `Game.kt` | Desarrollo de la partida | `MainAgent.java` |
| `Tournament.kt` | Juega muchas partidas y calcula estadísticas | — |
| `MainActivity.kt` + `res/layout/activity_main.xml` | Pantalla de partida con consola y botones | `GUI.java` |
| `TournamentActivity.kt` + `res/layout/activity_tournament.xml` | Pantalla de torneo | — |
| `app/src/test/.../GameTest.kt`, `AgentsTest.kt` | Tests de las reglas y de los agentes | — |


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
2. Si quieres que aprenda de las rondas anteriores, sobrescribe también
   `onRoundResult(myIndex, choices, steps, scores)` y guarda lo que te interese.
3. En `agents/AgentList.kt`, añade su nombre a `AGENT_TYPES` y una línea en `createAgent()`:
   ```kotlin
   "MiAgente" -> MiAgente(name)
   ```
   Así aparecerá en los desplegables de las dos pantallas (partida y torneo).

## Ejecutar

- App: botón ▶ de Android Studio.
- Tests: `./gradlew :app:testDebugUnitTest`
