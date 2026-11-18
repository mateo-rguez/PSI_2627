package com.psi.stairsteps.core.session

import com.psi.stairsteps.core.agents.AgentPlatform
import com.psi.stairsteps.core.agents.PlayerAgent
import com.psi.stairsteps.core.model.GameConfig
import com.psi.stairsteps.core.model.GameState
import com.psi.stairsteps.core.model.PlayerId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

/**
 * Monta una partida: crea la plataforma, registra los jugadores y el árbitro y los arranca.
 *
 * ```kotlin
 * val match = Match(listOf(RandomAgent("a"), RandomAgent("b"), HumanAgent("yo"), RandomAgent("c")), scope)
 * match.start()
 * match.snapshot.collect { ... }   // UI
 * val final = match.await()        // simulador
 * match.stop()
 * ```
 *
 * El jugador en la posición i de [players] es `PlayerId(i)`.
 */
class Match(
    val players: List<PlayerAgent>,
    scope: CoroutineScope,
    val config: GameConfig = GameConfig(players = players.size),
    pacing: Pacing = Pacing.INSTANT,
) {
    val platform = AgentPlatform(scope)

    private val seats = players.mapIndexed { i, agent -> Seat(PlayerId(i), platform.register(agent)) }
    private val master = GameMaster(config, seats, pacing).also { platform.register(it) }

    val snapshot: StateFlow<MatchSnapshot> get() = master.snapshot

    /** Ritmo de la partida; se puede cambiar mientras se juega. */
    var pacing: Pacing
        get() = master.pacing
        set(value) { master.pacing = value }

    fun agentOf(player: PlayerId): PlayerAgent = players[player.index]

    fun start() {
        players.forEach { platform.start(it) }
        platform.start(master)
    }

    suspend fun await(): GameState = master.finalState.await()

    fun stop() = platform.shutdown()
}
