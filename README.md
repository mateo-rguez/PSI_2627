# StairSteps

Juego de la escalera estilo Wii Party: 4 jugadores eligen en secreto **1, 3 o 5**; si nadie más eligió tu número, avanzas esos escalones. Gana quien llegue al escalón **12** (si llegan varios en la misma ronda, ganan todos).

El objetivo de la práctica son los **agentes**, así que el proyecto separa del todo la lógica de la interfaz.

## Módulos

| Módulo | Qué contiene | Depende de Android |
|---|---|---|
| `:core` | Reglas, plataforma de agentes estilo JADE, agentes, simulador | **No** (Kotlin/JVM puro) |
| `:app` | Interfaz Jetpack Compose con estética Wii | Sí; solo observa `:core` |

```
core/src/main/kotlin/com/psi/stairsteps/core/
├── model/       Choice, GameState, RoundResult, GameView (lo que ve un agente)
├── engine/      GameEngine: reglas como funciones puras
├── agents/      AclMessage, AgentPlatform, Agent, PlayerAgent, RandomAgent, HumanAgent, AgentCatalog
├── session/     GameMaster (agente árbitro), Match (monta una partida), MatchSnapshot
└── sim/         Simulator: muchas partidas sin UI + estadísticas
```

### Capa de agentes (equivalencias con JADE)

| JADE | Aquí |
|---|---|
| `jade.core.Agent`, `setup()`, `takeDown()` | `Agent` (coroutine propia) |
| `ACLMessage`, `MessageTemplate` | `AclMessage`, `MessageTemplate` |
| `AID` | `AID` |
| Contenedor + DF (páginas amarillas) | `AgentPlatform` (`registerService` / `search`) |
| Sniffer | `AgentPlatform.traffic` (flujo con todos los mensajes) |

Protocolo de cada ronda: el árbitro manda **CFP** con un `ChooseRequest(GameView)` a cada jugador → cada jugador responde **PROPOSE** con `ChoiceProposal(choice)` → el árbitro resuelve y manda **INFORM** con `RoundInfo` a todos. Al final, **INFORM** con `GameOverInfo`.

## Añadir un agente nuevo

1. Crea una clase en `core/.../agents/`:

   ```kotlin
   class GreedyAgent(name: String) : PlayerAgent(name) {
       override suspend fun chooseNumber(view: GameView): Choice {
           // view.myPosition, view.stepsToGoal, view.history, view.choicesOf(otro)...
           return Choice.FIVE
       }
       override suspend fun onRoundResult(result: RoundResult, state: GameState) { /* aprender */ }
       override suspend fun onOtherMessage(msg: AclMessage) { /* mensajes de otros agentes */ }
   }
   ```

2. Regístrala en `AgentCatalog.types` con un `id`. Aparecerá sola en la pantalla de configuración de la app y se podrá usar en el simulador.

## Comandos

```bash
./gradlew :core:test                                   # tests de reglas y partidas
./gradlew :core:run --args="1000 random random random random"   # simular 1000 partidas
./gradlew :app:installDebug                            # instalar la app
```

Fuente: M PLUS Rounded 1c (SIL OFL, ver `docs/FONT_LICENSE_OFL.txt`), reducida a caracteres latinos.
