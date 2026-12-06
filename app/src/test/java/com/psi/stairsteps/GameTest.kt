package com.psi.stairsteps

import com.psi.stairsteps.agents.FiveAgent
import com.psi.stairsteps.agents.OneAgent
import com.psi.stairsteps.agents.ThreeAgent
import org.junit.Assert.assertEquals
import org.junit.Test

/** Tests de las reglas del juego. Se ejecutan en el ordenador, sin móvil. */
class GameTest {

    // ----- Regla básica: solo sube quien elige un número único; si coincides, bajas 1 -----

    @Test
    fun todosDistintosExceptoUnaPareja() {
        assertEquals(listOf(-1, -1, 3, 5), calculateSteps(listOf(1, 1, 3, 5)))
    }

    @Test
    fun todosIgualesTodosBajan() {
        assertEquals(listOf(-1, -1, -1, -1), calculateSteps(listOf(5, 5, 5, 5)))
    }

    @Test
    fun dosParejasTodosBajan() {
        assertEquals(listOf(-1, -1, -1, -1), calculateSteps(listOf(1, 3, 3, 1)))
    }

    @Test
    fun soloUnoEsUnico() {
        assertEquals(listOf(-1, 1, -1, -1), calculateSteps(listOf(3, 1, 3, 3)))
    }

    // ----- Partidas con agentes fijos (Uno siempre elige 1, Tres siempre 3, Cinco siempre 5) -----

    @Test
    fun nadieBajaDeCero() {
        val game = Game(listOf(OneAgent("A"), OneAgent("B")))
        game.reset()
        game.playRound()
        assertEquals(listOf(0, 0), game.scores)
    }

    @Test
    fun repetirTresVecesSeguidasNoSube() {
        val game = Game(listOf(OneAgent("Uno"), ThreeAgent("Tres")))
        game.reset()
        game.playRound() // Uno 1, Tres 3
        game.playRound() // Uno 2, Tres 6 (casilla anti-líder, pero Tres es el líder: no pasa nada)
        assertEquals(listOf(2, 6), game.scores)
        game.playRound() // 3.ª vez seguida con el mismo número: ninguno sube
        assertEquals(listOf(2, 6), game.scores)
    }

    @Test
    fun trampaHaceRetroceder() {
        val game = Game(listOf(OneAgent("Uno"), ThreeAgent("Tres"), FiveAgent("Cinco")))
        game.reset()
        game.scores[0] = 7 // Uno llega a 8, que es trampa
        game.playRound()
        assertEquals(listOf(8 - SQUARE_EFFECT, 3, 5), game.scores)
    }

    @Test
    fun casillaAntiLiderHaceRetrocederAlLider() {
        val game = Game(listOf(OneAgent("Uno"), ThreeAgent("Tres"), FiveAgent("Cinco")))
        game.reset()
        game.scores[0] = 5 // Uno llega a 6, casilla anti-líder
        game.scores[2] = 9 // Cinco llega a 14 y es el líder
        game.playRound()
        assertEquals(listOf(6, 3, 14 - SQUARE_EFFECT), game.scores)
    }

    @Test
    fun casillaAntiLiderNoAfectaSiCaeElPropioLider() {
        val game = Game(listOf(OneAgent("Uno"), ThreeAgent("Tres")))
        game.reset()
        game.scores[1] = 10 // Tres llega a 13 (anti-líder) siendo el líder
        game.playRound()
        assertEquals(listOf(1, 13), game.scores)
    }
}
