# StairSteps

Juego de la escalera para 4 agentes. En cada ronda todos eligen a la vez 1, 3 o 5.
Gana el primero en llegar a 20 escalones.

## Reglas

1. **Número único**: solo sube quien haya elegido un número que **nadie más** eligió, y sube ese número de escalones.
2. **Colisión**: si coincides con otro jugador, **bajas 1** escalón (nunca por debajo de 0).
3. **No ser predecible**: si eliges el mismo número 3 rondas seguidas, esa ronda no subes aunque tu número sea único.
4. **Casillas especiales** (se miran justo después de moverse y solo si has cambiado de escalón):
   - **Trampa** (8 y 16): quien cae retrocede 3.
   - **Anti-líder** (6 y 13): si alguien que no es el líder cae, el líder (o los empatados en cabeza) retrocede 3.

Todos los valores son constantes al principio de `Game.kt` (`COLLISION_PENALTY`, `REPEAT_LIMIT`,
`TRAP_SQUARES`, `LEADER_SQUARES`, `SQUARE_EFFECT`...) para poder reajustarlos.

## Archivos importantes (`app/src/main/java/com/psi/stairsteps/`)

| Archivo | Qué hace | Equivalente en JADE |
|---|---|---|
| `agents/Agent.kt` | Clase base de todos los agentes | — |
| `agents/RandomAgent.kt` | Agente que elige al azar | `RandomAgent.java` |
| `Game.kt` | Reglas y desarrollo de la partida | `MainAgent.java` |
| `MainActivity.kt` + `res/layout/activity_main.xml` | Pantalla con consola y botones | `GUI.java` |
| `app/src/test/.../GameTest.kt` | Tests de la regla | — |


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
3. En `MainActivity.kt`, añade su nombre a la lista `agentTypes` y una línea en `createAgent()`:
   ```kotlin
   "MiAgente" -> MiAgente(name)
   ```
   Así aparecerá en los desplegables de la app para elegirlo como jugador.

## Ejecutar

- App: botón ▶ de Android Studio.
- Tests: `./gradlew :app:testDebugUnitTest`
