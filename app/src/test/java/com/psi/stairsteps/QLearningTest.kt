package com.psi.stairsteps

import com.psi.stairsteps.agents.FiveAgent
import com.psi.stairsteps.agents.OneAgent
import com.psi.stairsteps.agents.OneThreeFiveAgent
import com.psi.stairsteps.agents.QLearningAgent
import com.psi.stairsteps.agents.RandomAgent
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Tests del agente Q-learning. */
class QLearningTest {

    @Before
    fun resetRules() {
        Rules.resetToDefaults()
    }

    @Test
    fun laFormulaActualizaLaTabla() {
        val agent = QLearningAgent("Q")
        // Fin de partida (sin situación siguiente): Q = 0 + 0.1 · (10 - 0) = 1
        agent.updateQ("s", 2, 10.0, null)
        assertEquals(1.0, agent.qTable["s"]!![2], 0.0001)

        // Con situación siguiente: Q = 0 + 0.1 · (5 + 0.9 · 20 - 0) = 2.3
        agent.qTable["t"] = doubleArrayOf(20.0, 0.0, 0.0)
        agent.updateQ("u", 0, 5.0, "t")
        assertEquals(2.3, agent.qTable["u"]!![0], 0.0001)
    }

    @Test
    fun guardarYCargarDejaLaMismaTabla() {
        val agent = QLearningAgent("Q")
        agent.qTable["cerca|-|normal-malo-gana|3"] = doubleArrayOf(1.5, -2.0, 8.25)
        agent.gamesTrained = 42

        val copy = QLearningAgent("Copia")
        copy.loadFromText(agent.tableToText())
        assertEquals(42, copy.gamesTrained)
        assertArrayEquals(doubleArrayOf(1.5, -2.0, 8.25), copy.qTable["cerca|-|normal-malo-gana|3"], 0.0001)
    }

    @Test
    fun sinEntrenarNoCambiaLaTabla() {
        val agent = QLearningAgent("Q")
        playTournament(listOf(agent, RandomAgent("R1"), RandomAgent("R2"), RandomAgent("R3")), 200)
        val before = agent.tableToText()

        agent.setTraining(false)
        playTournament(listOf(agent, RandomAgent("R1"), RandomAgent("R2"), RandomAgent("R3")), 200)
        assertEquals(before, agent.tableToText())
    }

    @Test
    fun aprendeAGanarARivalesSencillos() {
        val agent = QLearningAgent("Q")
        val players = listOf(agent, OneThreeFiveAgent("UnoTresCinco"), OneAgent("Uno"), FiveAgent("Cinco"))
        playTournament(players, 1, 3000) // Entrenamiento

        // Evaluación sin aprender: contamos victorias en 300 partidas
        val game = Game(players)
        var wins = 0
        for (i in 1..300) {
            game.reset()
            while (!game.isOver()) {
                game.playRound()
            }
            if (game.scores[0] == game.scores.max()) {
                wins++
            }
        }
        assertTrue("Solo ha ganado $wins de 300", wins > 240)
    }
}
