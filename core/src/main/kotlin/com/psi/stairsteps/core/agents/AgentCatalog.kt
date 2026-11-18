package com.psi.stairsteps.core.agents

/**
 * Tipo de agente seleccionable desde la UI y el simulador.
 */
data class AgentType(
    val id: String,
    val displayName: String,
    val description: String,
    val factory: (name: String) -> PlayerAgent,
)

/**
 * Registro de estrategias disponibles.
 *
 * Para añadir un agente nuevo: crea una clase que herede de [PlayerAgent] y añade
 * una línea en [types]. Aparecerá automáticamente en la pantalla de configuración
 * y se podrá usar en el simulador por su `id`.
 */
object AgentCatalog {

    val types: List<AgentType> = listOf(
        AgentType(
            id = "random",
            displayName = "Aleatorio",
            description = "Elige 1, 3 o 5 al azar con la misma probabilidad.",
        ) { name -> RandomAgent(name) },
        // AgentType("greedy", "Codicioso", "…") { name -> GreedyAgent(name) },
    )

    fun byId(id: String): AgentType =
        types.firstOrNull { it.id == id }
            ?: throw IllegalArgumentException("Tipo de agente desconocido: '$id'. Disponibles: ${types.map { it.id }}")
}
