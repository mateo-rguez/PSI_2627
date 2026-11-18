package com.psi.stairsteps.core.session

import com.psi.stairsteps.core.agents.AID
import com.psi.stairsteps.core.agents.AclMessage
import com.psi.stairsteps.core.agents.Agent
import com.psi.stairsteps.core.agents.ChoiceProposal
import com.psi.stairsteps.core.agents.ChooseRequest
import com.psi.stairsteps.core.agents.GameOverInfo
import com.psi.stairsteps.core.agents.GameProtocol
import com.psi.stairsteps.core.agents.MessageTemplate
import com.psi.stairsteps.core.agents.Performative
import com.psi.stairsteps.core.agents.RoundInfo
import com.psi.stairsteps.core.engine.GameEngine
import com.psi.stairsteps.core.model.Choice
import com.psi.stairsteps.core.model.GameConfig
import com.psi.stairsteps.core.model.GameState
import com.psi.stairsteps.core.model.GameView
import com.psi.stairsteps.core.model.PlayerId
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Asiento: qué agente juega como qué jugador. */
data class Seat(val player: PlayerId, val aid: AID)

/**
 * Agente árbitro. Dirige la partida mediante mensajes ACL (ver [GameProtocol])
 * y publica el estado en [snapshot] para quien quiera observarlo (la UI).
 */
class GameMaster(
    private val config: GameConfig,
    private val seats: List<Seat>,
    pacing: Pacing = Pacing.INSTANT,
    name: String = "arbitro",
) : Agent(name) {

    init {
        require(seats.size == config.players) { "Hay ${seats.size} asientos para ${config.players} jugadores" }
    }

    private val _snapshot = MutableStateFlow(MatchSnapshot(GameState.initial(config), MatchPhase.CHOOSING))
    val snapshot: StateFlow<MatchSnapshot> = _snapshot.asStateFlow()

    val finalState = CompletableDeferred<GameState>()

    /** Se puede cambiar en plena partida (p. ej. botón de velocidad de la UI). */
    @Volatile
    var pacing: Pacing = pacing

    private val playerByAid = seats.associate { it.aid to it.player }
    private val everyone = seats.map { it.aid }

    override suspend fun setup() {
        platform.registerService(GameProtocol.REFEREE_SERVICE, aid)
    }

    override suspend fun run() {
        var state = GameState.initial(config)
        while (!state.isOver) {
            _snapshot.value = MatchSnapshot(state, MatchPhase.CHOOSING, lastResult = state.history.lastOrNull())

            val choices = collectChoices(state)

            val result = GameEngine.resolveRound(state, choices)
            _snapshot.value = MatchSnapshot(state, MatchPhase.REVEAL, choices.keys, result)
            delay(pacing.revealMs)

            state = GameEngine.apply(state, result)
            _snapshot.value = MatchSnapshot(state, MatchPhase.MOVED, choices.keys, result)
            send(
                AclMessage(
                    Performative.INFORM, aid, everyone, RoundInfo(result, state),
                    protocol = GameProtocol.NAME, conversationId = GameProtocol.roundConversation(result.round),
                )
            )
            if (!state.isOver) delay(pacing.moveMs)
        }

        _snapshot.value = MatchSnapshot(state, MatchPhase.FINISHED, lastResult = state.history.lastOrNull())
        send(AclMessage(Performative.INFORM, aid, everyone, GameOverInfo(state), protocol = GameProtocol.NAME))
        finalState.complete(state)
    }

    /** Envía un CFP a cada jugador y espera sus PROPOSE. */
    private suspend fun collectChoices(state: GameState): Map<PlayerId, Choice> {
        val conversation = GameProtocol.roundConversation(state.round)
        for (seat in seats) {
            send(
                AclMessage(
                    Performative.CFP, aid, listOf(seat.aid), ChooseRequest(GameView(seat.player, state)),
                    protocol = GameProtocol.NAME, conversationId = conversation,
                    replyWith = "$conversation-${seat.player}",
                )
            )
        }

        val template = MessageTemplate.conversation(conversation) and
            MessageTemplate.performative(Performative.PROPOSE)
        val choices = mutableMapOf<PlayerId, Choice>()
        while (choices.size < seats.size) {
            val msg = receive(template)
            val player = playerByAid[msg.sender] ?: continue
            val proposal = msg.content as? ChoiceProposal
            if (proposal == null) {
                send(msg.createReply(aid, Performative.NOT_UNDERSTOOD))
                continue
            }
            if (player in choices) continue // ignoramos cambios de opinión
            choices[player] = proposal.choice
            _snapshot.update { it.copy(decided = it.decided + player) }
        }
        return choices
    }
}
