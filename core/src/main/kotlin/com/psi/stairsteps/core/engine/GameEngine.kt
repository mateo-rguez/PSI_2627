package com.psi.stairsteps.core.engine

import com.psi.stairsteps.core.model.Choice
import com.psi.stairsteps.core.model.GameState
import com.psi.stairsteps.core.model.PlayerId
import com.psi.stairsteps.core.model.RoundResult

/**
 * Reglas del juego como funciones puras (sin estado, sin concurrencia).
 *
 * - Cada jugador elige 1, 3 o 5 en secreto.
 * - Si un número lo ha elegido más de un jugador, ninguno de ellos avanza.
 * - Los demás avanzan tantos escalones como el número elegido.
 * - Gana quien llegue (o supere) la meta; si llegan varios en la misma ronda, ganan todos.
 */
object GameEngine {

    fun resolveRound(state: GameState, choices: Map<PlayerId, Choice>): RoundResult {
        check(!state.isOver) { "La partida ya ha terminado" }
        val expected = state.config.playerIds.toSet()
        require(choices.keys == expected) {
            "Faltan o sobran elecciones: esperadas $expected, recibidas ${choices.keys}"
        }

        val counts = choices.values.groupingBy { it }.eachCount()
        val collided = choices.filterValues { counts.getValue(it) > 1 }.keys
        val advanced = choices.keys - collided

        val after = state.positions.mapValues { (player, pos) ->
            if (player in advanced) pos + choices.getValue(player).steps else pos
        }
        val winners = after.filter { (_, pos) -> pos >= state.config.target }.keys

        return RoundResult(
            round = state.round,
            choices = choices,
            advanced = advanced,
            collided = collided,
            positionsBefore = state.positions,
            positionsAfter = after,
            winners = winners,
        )
    }

    fun apply(state: GameState, result: RoundResult): GameState = state.copy(
        round = state.round + 1,
        positions = result.positionsAfter,
        history = state.history + result,
        winners = result.winners,
    )

    /** Atajo: resuelve y aplica en un paso. */
    fun play(state: GameState, choices: Map<PlayerId, Choice>): GameState =
        apply(state, resolveRound(state, choices))
}
