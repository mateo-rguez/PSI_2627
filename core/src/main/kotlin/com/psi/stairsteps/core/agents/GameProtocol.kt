package com.psi.stairsteps.core.agents

import com.psi.stairsteps.core.model.Choice
import com.psi.stairsteps.core.model.GameState
import com.psi.stairsteps.core.model.GameView
import com.psi.stairsteps.core.model.RoundResult

/**
 * Protocolo entre el árbitro ([com.psi.stairsteps.core.session.GameMaster]) y los jugadores:
 *
 * ```
 * Árbitro ──CFP(ChooseRequest)──────▶ Jugador      (una por ronda)
 * Árbitro ◀──PROPOSE(ChoiceProposal)── Jugador
 * Árbitro ──INFORM(RoundInfo)───────▶ todos        (tras resolver la ronda)
 * Árbitro ──INFORM(GameOverInfo)────▶ todos        (al acabar)
 * ```
 */
object GameProtocol {
    const val NAME = "stair-steps"
    const val REFEREE_SERVICE = "stair-steps-referee"
    const val PLAYER_SERVICE = "stair-steps-player"

    fun roundConversation(round: Int) = "round-$round"
}

data class ChooseRequest(val view: GameView)
data class ChoiceProposal(val choice: Choice)
data class RoundInfo(val result: RoundResult, val state: GameState)
data class GameOverInfo(val state: GameState)
