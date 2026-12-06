package com.psi.stairsteps.agents

/*
 * Lista de todos los agentes que se pueden elegir en la app.
 * La usan la pantalla de partida y la del torneo.
 *
 * Para añadir un agente nuevo: pon su nombre en AGENT_TYPES y una línea en createAgent().
 */

/** Tipos de agente que salen en los desplegables. */
val AGENT_TYPES = listOf(
    "Random",
    "Uno",
    "Tres",
    "Cinco",
    "UnoTresCinco",
    "Codicioso",
    "AntiÚltimo",
    "Frecuencias",
    "Posicional",
    "Saboteador",
    "EXP3",
    "QLearning",
)

/** Crea un agente a partir del tipo elegido en el desplegable. */
fun createAgent(type: String, name: String): Agent {
    return when (type) {
        "Uno" -> OneAgent(name)
        "Tres" -> ThreeAgent(name)
        "Cinco" -> FiveAgent(name)
        "UnoTresCinco" -> OneThreeFiveAgent(name)
        "Codicioso" -> GreedyAgent(name)
        "AntiÚltimo" -> AntiLastAgent(name)
        "Frecuencias" -> FrequencyAgent(name)
        "Posicional" -> PositionalAgent(name)
        "Saboteador" -> SaboteurAgent(name)
        "EXP3" -> Exp3Agent(name)
        "QLearning" -> QLearningAgent(name)
        else -> RandomAgent(name)
    }
}
