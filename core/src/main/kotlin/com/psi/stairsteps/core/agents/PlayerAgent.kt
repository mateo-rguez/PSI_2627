package com.psi.stairsteps.core.agents

import com.psi.stairsteps.core.model.Choice
import com.psi.stairsteps.core.model.GameState
import com.psi.stairsteps.core.model.GameView
import com.psi.stairsteps.core.model.RoundResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlin.random.Random

/**
 * Base para cualquier jugador (humano o IA).
 *
 * Para crear una estrategia nueva basta con heredar e implementar [chooseNumber].
 * Opcionalmente se pueden sobrescribir [onRoundResult], [onGameOver] y
 * [onOtherMessage] (este último para comunicación entre agentes: negociar, mentir...).
 */
abstract class PlayerAgent(name: String) : Agent(name) {

    /** `true` si la decisión la toma una persona (la UI lo usa para mostrar los botones). */
    open val isInteractive: Boolean = false

    /**
     * Retardo artificial antes de responder, solo para que en la UI parezca que los bots
     * "piensan". En simulaciones se deja a 0.
     */
    @Volatile
    var thinkTimeMs: LongRange = 0L..0L

    /** Decide qué número jugar esta ronda. */
    abstract suspend fun chooseNumber(view: GameView): Choice

    /** Se llama al final de cada ronda con lo que eligió cada jugador. */
    open suspend fun onRoundResult(result: RoundResult, state: GameState) {}

    /** Se llama cuando termina la partida. */
    open suspend fun onGameOver(state: GameState) {}

    /** Mensajes que no forman parte del protocolo del juego (p. ej. de otros jugadores). */
    open suspend fun onOtherMessage(msg: AclMessage) {}

    override suspend fun setup() {
        platform.registerService(GameProtocol.PLAYER_SERVICE, aid)
    }

    final override suspend fun run() {
        while (true) {
            val msg = receive()
            val content = msg.content
            when {
                msg.performative == Performative.CFP && content is ChooseRequest -> {
                    val choice = safeChoose(content.view)
                    if (!isInteractive && thinkTimeMs.last > 0) delay(Random.nextLong(thinkTimeMs.first, thinkTimeMs.last + 1))
                    send(msg.createReply(aid, Performative.PROPOSE, ChoiceProposal(choice)))
                }
                msg.performative == Performative.INFORM && content is RoundInfo ->
                    onRoundResult(content.result, content.state)
                msg.performative == Performative.INFORM && content is GameOverInfo ->
                    onGameOver(content.state)
                else -> onOtherMessage(msg)
            }
        }
    }

    /** Si la estrategia lanza una excepción, jugamos al azar para no colgar la partida. */
    private suspend fun safeChoose(view: GameView): Choice = try {
        chooseNumber(view)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        System.err.println("[$name] error en chooseNumber, se juega al azar: $e")
        Choice.entries.random()
    }
}
