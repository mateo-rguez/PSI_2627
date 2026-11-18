package com.psi.stairsteps.core

import com.psi.stairsteps.core.agents.AclMessage
import com.psi.stairsteps.core.agents.HumanAgent
import com.psi.stairsteps.core.agents.PlayerAgent
import com.psi.stairsteps.core.agents.RandomAgent
import com.psi.stairsteps.core.model.Choice
import com.psi.stairsteps.core.model.GameView
import com.psi.stairsteps.core.model.PlayerId
import com.psi.stairsteps.core.session.Match
import com.psi.stairsteps.core.sim.simulate
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Test
import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MatchTest {

    private class FixedAgent(name: String, val choice: Choice) : PlayerAgent(name) {
        override suspend fun chooseNumber(view: GameView) = choice
    }

    @Test
    fun `cuatro aleatorios terminan la partida`() = runBlocking {
        withTimeout(5_000) {
            val match = Match(List(4) { RandomAgent("r$it", Random(it)) }, this)
            match.start()
            val final = match.await()
            match.stop()
            assertTrue(final.isOver)
            assertTrue(final.winners.all { final.positionOf(it) >= 12 })
        }
    }

    @Test
    fun `agentes fijos distintos ganan el de 5 en tres rondas`() = runBlocking {
        val match = Match(Choice.entries.map { FixedAgent("f$it", it) } + FixedAgent("dup", Choice.ONE), this)
        match.start()
        val final = match.await()
        match.stop()
        // P1 y P4 eligen 1 siempre -> bloqueados. P3 (5) llega a 15 en la ronda 3.
        assertEquals(setOf(PlayerId(2)), final.winners)
        assertEquals(3, final.history.size)
        assertEquals(0, final.positionOf(PlayerId(0)))
    }

    @Test
    fun `el humano decide a traves de submit`() = runBlocking {
        withTimeout(5_000) {
            val human = HumanAgent("yo")
            val match = Match(listOf(human) + List(3) { RandomAgent("r$it") }, this)
            match.start()
            val driver = launch {
                human.awaitingInput.collect { waiting -> if (waiting) human.submit(Choice.FIVE) }
            }
            match.await()
            driver.cancel()
            match.stop()
            assertTrue(match.snapshot.value.state.history.all { it.choices[PlayerId(0)] == Choice.FIVE })
        }
    }

    @Test
    fun `los agentes pueden enviarse mensajes entre si`() = runBlocking {
        val received = kotlinx.coroutines.CompletableDeferred<AclMessage>()
        class Listener(name: String) : PlayerAgent(name) {
            override suspend fun chooseNumber(view: GameView) = Choice.ONE
            override suspend fun onOtherMessage(msg: AclMessage) { received.complete(msg) }
        }
        val listener = Listener("oyente")
        val match = Match(listOf(listener) + List(3) { RandomAgent("r$it") }, this)
        match.start()
        match.platform.deliver(
            AclMessage(com.psi.stairsteps.core.agents.Performative.INFORM, com.psi.stairsteps.core.agents.AID("r0"), listOf(listener.aid), "voy a sacar un 5")
        )
        assertEquals("voy a sacar un 5", withTimeout(2_000) { received.await() }.content)
        match.stop()
    }

    @Test
    fun `simulador con aleatorios reparte victorias`() = runBlocking {
        val stats = simulate(400, List(4) { "random" })
        assertEquals(400, stats.games)
        stats.wins.forEach { assertTrue(it in 40..200, "victorias fuera de rango: ${stats.wins.toList()}") }
    }
}
