package com.psi.stairsteps

import com.psi.stairsteps.agents.AntiLastAgent
import com.psi.stairsteps.agents.Exp3Agent
import com.psi.stairsteps.agents.FiveAgent
import com.psi.stairsteps.agents.FrequencyAgent
import com.psi.stairsteps.agents.GreedyAgent
import com.psi.stairsteps.agents.OneAgent
import com.psi.stairsteps.agents.PositionalAgent
import com.psi.stairsteps.agents.RandomAgent
import com.psi.stairsteps.agents.ThreeAgent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Tests de las estrategias de los agentes y del torneo. */
class AgentsTest {

    @Before
    fun resetRules() {
        Rules.resetToDefaults()
    }

    @Test
    fun codiciosoNoRepiteElCincoUnaTerceraVez() {
        val agent = GreedyAgent("Codicioso")
        agent.onNewGame()
        agent.onRoundResult(0, listOf(5, 1), listOf(5, 1), listOf(5, 1))
        agent.onRoundResult(0, listOf(5, 1), listOf(5, 1), listOf(10, 2))
        assertEquals(3, agent.chooseNumber(0, listOf(10, 2)))
    }

    @Test
    fun antiUltimoEligeElMasAltoQueNadieEligio() {
        val agent = AntiLastAgent("AntiÚltimo")
        agent.onNewGame()
        // Los rivales (jugadores 1, 2 y 3) eligieron 5, 1 y 1: el 3 quedó libre
        agent.onRoundResult(0, listOf(3, 5, 1, 1), listOf(3, 5, -1, -1), listOf(3, 5, 0, 0))
        assertEquals(3, agent.chooseNumber(0, listOf(3, 5, 0, 0)))
    }

    @Test
    fun frecuenciasEvitaElNumeroQueTodosUsan() {
        val agent = FrequencyAgent("Frecuencias")
        agent.onNewGame()
        // Los tres rivales eligen siempre 5; yo voy alternando 1 y 3
        for (round in 1..10) {
            val mine = if (round % 2 == 0) 3 else 1
            agent.onRoundResult(0, listOf(mine, 5, 5, 5), listOf(mine, -1, -1, -1), listOf(0, 0, 0, 0))
        }
        assertEquals(3, agent.chooseNumber(0, listOf(0, 0, 0, 0)))
    }

    @Test
    fun posicionalEvitaLaTrampa() {
        val agent = PositionalAgent("Posicional")
        agent.onNewGame()
        // Desde el 3: con 5 caería en la trampa del 8, así que prefiere 3 (llega al 6)
        assertEquals(3, agent.chooseNumber(0, listOf(3, 0, 0, 0)))
    }

    @Test
    fun posicionalCierraLaPartida() {
        val agent = PositionalAgent("Posicional")
        agent.onNewGame()
        // Desde el 19, cualquier número gana; desde el 17, solo 3 y 5. Elige el que gana con más puntos.
        assertEquals(5, agent.chooseNumber(0, listOf(17, 0, 0, 0)))
    }

    @Test
    fun torneoJuegaTodasLasPartidas() {
        val players = listOf(OneAgent("Uno"), ThreeAgent("Tres"), FiveAgent("Cinco"), RandomAgent("Random"))
        val report = playTournament(players, 100)
        assertTrue(report.contains("100 partidas"))
    }

    @Test
    fun exp3AprendeAEvitarAlCodiciosoContraRivalesQueEligenCinco() {
        val exp3 = Exp3Agent("EXP3")
        val players = listOf(exp3, FiveAgent("Cinco-1"), FiveAgent("Cinco-2"), FiveAgent("Cinco-3"))
        playTournament(players, 200)

        // El asesor Codicioso (posición 0) casi siempre elige 5 y coincide con todos: debería acabar
        // con menos probabilidad que al principio (1/6)
        val probabilities = exp3.currentProbabilities()
        assertTrue("Codicioso tiene ${probabilities[0]}", probabilities[0] < 1.0 / 6)
    }
}
