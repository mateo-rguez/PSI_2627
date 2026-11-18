package com.psi.stairsteps.core.session

import com.psi.stairsteps.core.model.GameState
import com.psi.stairsteps.core.model.PlayerId
import com.psi.stairsteps.core.model.RoundResult

/** Fase de la ronda actual, pensada para que la UI sepa qué dibujar. */
enum class MatchPhase {
    /** Esperando a que los jugadores elijan. */
    CHOOSING,
    /** Se muestran las elecciones; las posiciones aún no han cambiado. */
    REVEAL,
    /** Las posiciones ya se han actualizado (la UI anima el movimiento). */
    MOVED,
    /** Partida terminada. */
    FINISHED,
}

/**
 * Foto de la partida en un instante. Es lo único que la UI necesita observar.
 */
data class MatchSnapshot(
    val state: GameState,
    val phase: MatchPhase,
    /** Jugadores que ya han enviado su elección en la ronda actual (sin revelar cuál). */
    val decided: Set<PlayerId> = emptySet(),
    /** Resultado de la última ronda resuelta (para revelar/animar). */
    val lastResult: RoundResult? = null,
)

/** Pausas entre fases para que la UI pueda animar. En simulación todo a 0. */
data class Pacing(
    val revealMs: Long = 0,
    val moveMs: Long = 0,
) {
    companion object {
        val INSTANT = Pacing()
    }
}
