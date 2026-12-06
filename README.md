# StairSteps

Juego de la escalera para 4 agentes. En cada ronda todos eligen a la vez 1, 3 o 5.
Solo sube quien haya elegido un número que **nadie más** eligió, y sube ese número de escalones.
Gana el primero en llegar a 20 escalones.

## Archivos importantes (`app/src/main/java/com/psi/stairsteps/`)

| Archivo | Qué hace | Equivalente en JADE |
|---|---|---|
| `agents/Agent.kt` | Clase base de todos los agentes | — |
| `agents/RandomAgent.kt` | Agente que elige al azar | `RandomAgent.java` |
| `Game.kt` | Reglas y desarrollo de la partida | `MainAgent.java` |
| `MainActivity.kt` + `res/layout/activity_main.xml` | Pantalla con consola y botones | `GUI.java` |
| `app/src/test/.../GameTest.kt` | Tests de la regla | — |

Las constantes `STEPS_TO_WIN` y `MAX_ROUNDS` están al principio de `Game.kt`.

## Cómo añadir un agente nuevo

1. Crea `agents/MiAgente.kt`:
   ```kotlin
   class MiAgente(name: String) : Agent(name) {
       override fun chooseNumber(): Int {
           return 5 // tu estrategia aquí
       }
   }
   ```
2. Si quieres que aprenda de las rondas anteriores, sobrescribe también
   `onRoundResult(myIndex, choices, steps)` y guarda lo que te interese.
3. En `MainActivity.kt`, añade su nombre a la lista `agentTypes` y una línea en `createAgent()`:
   ```kotlin
   "MiAgente" -> MiAgente(name)
   ```
   Así aparecerá en los desplegables de la app para elegirlo como jugador.

## Ejecutar

- App: botón ▶ de Android Studio.
- Tests: `./gradlew :app:testDebugUnitTest`
