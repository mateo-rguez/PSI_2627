package com.psi.stairsteps.core.sim

import com.psi.stairsteps.core.agents.AgentCatalog
import com.psi.stairsteps.core.model.GameState
import com.psi.stairsteps.core.model.PlayerId
import com.psi.stairsteps.core.session.Match
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking

/** Estadísticas agregadas de muchas partidas. */
data class SimulationStats(
    val games: Int,
    val agentIds: List<String>,
    /** Victorias por asiento (las victorias compartidas cuentan para todos los ganadores). */
    val wins: IntArray,
    /** Victorias en solitario por asiento. */
    val soloWins: IntArray,
    val totalRounds: Long,
) {
    val averageRounds: Double get() = totalRounds.toDouble() / games

    fun report(): String = buildString {
        appendLine("Partidas: $games   ·   Rondas medias: ${"%.2f".format(averageRounds)}")
        agentIds.forEachIndexed { i, id ->
            val pct = 100.0 * wins[i] / games
            val solo = 100.0 * soloWins[i] / games
            appendLine("  ${PlayerId(i)} [%-10s] victorias %5.1f%%  (en solitario %5.1f%%)".format(id, pct, solo))
        }
    }
}

/** Juega [games] partidas sin interfaz con los agentes indicados por id de [AgentCatalog]. */
suspend fun simulate(games: Int, agentIds: List<String>): SimulationStats {
    val wins = IntArray(agentIds.size)
    val soloWins = IntArray(agentIds.size)
    var rounds = 0L
    repeat(games) { g ->
        val final: GameState = coroutineScope {
            val players = agentIds.mapIndexed { i, id -> AgentCatalog.byId(id).factory("${PlayerId(i)}-$id-g$g") }
            val match = Match(players, this)
            match.start()
            match.await().also { match.stop() }
        }
        rounds += final.history.size
        final.winners.forEach { wins[it.index]++ }
        if (final.winners.size == 1) soloWins[final.winners.first().index]++
    }
    return SimulationStats(games, agentIds, wins, soloWins, rounds)
}

/**
 * Uso: `./gradlew :core:run --args="1000 random random random random"`
 * (por defecto 1000 partidas con 4 agentes aleatorios).
 */
fun main(args: Array<String>) = runBlocking {
    val games = args.getOrNull(0)?.toIntOrNull() ?: 1000
    val ids = args.drop(1).ifEmpty { List(4) { "random" } }
    println("Simulando $games partidas: $ids")
    val start = System.currentTimeMillis()
    val stats = simulate(games, ids)
    print(stats.report())
    println("Tiempo: ${System.currentTimeMillis() - start} ms")
}
