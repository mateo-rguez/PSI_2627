package com.psi.stairsteps

import com.psi.stairsteps.agents.FiveAgent
import com.psi.stairsteps.agents.OneAgent
import com.psi.stairsteps.agents.ThreeAgent
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** Tests de las reglas del juego. Se ejecutan en el ordenador, sin móvil. */
class GameTest {

    /** Antes de cada test dejamos las reglas por defecto (otro test podría haberlas cambiado). */
    @Before
    fun resetRules() {
        Rules.resetToDefaults()
    }

    // ----- Regla básica: solo sube quien elige un número único; si coincides, te quedas quieto -----

    @Test
    fun todosDistintosExceptoUnaPareja() {
        assertEquals(listOf(0, 0, 3, 5), calculateSteps(listOf(1, 1, 3, 5)))
    }

    @Test
    fun todosIgualesNadieSube() {
        assertEquals(listOf(0, 0, 0, 0), calculateSteps(listOf(5, 5, 5, 5)))
    }

    @Test
    fun dosParejasNadieSube() {
        assertEquals(listOf(0, 0, 0, 0), calculateSteps(listOf(1, 3, 3, 1)))
    }

    @Test
    fun soloUnoEsUnico() {
        assertEquals(listOf(0, 1, 0, 0), calculateSteps(listOf(3, 1, 3, 3)))
    }

    // ----- Partidas con agentes fijos (Uno siempre elige 1, Tres siempre 3, Cinco siempre 5) -----

    @Test
    fun coincidirDeNumeroNoSube() {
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
        assertEquals(listOf(8 - Rules.squareEffect, 3, 5), game.scores)
    }

    @Test
    fun casillaAntiLiderHaceRetrocederAlLider() {
        val game = Game(listOf(OneAgent("Uno"), ThreeAgent("Tres"), FiveAgent("Cinco")))
        game.reset()
        game.scores[0] = 5 // Uno llega a 6, casilla anti-líder
        game.scores[2] = 9 // Cinco llega a 14 y es el líder
        game.playRound()
        assertEquals(listOf(6, 3, 14 - Rules.squareEffect), game.scores)
    }

    @Test
    fun casillaAntiLiderNoAfectaSiCaeElPropioLider() {
        val game = Game(listOf(OneAgent("Uno"), ThreeAgent("Tres")))
        game.reset()
        game.scores[1] = 10 // Tres llega a 13 (anti-líder) siendo el líder
        game.playRound()
        assertEquals(listOf(1, 13), game.scores)
    }

    // ----- Escalón compartido: si dos acaban en el mismo escalón, bajan los dos -----

    @Test
    fun escalonCompartidoBajanLosDos() {
        val game = Game(listOf(OneAgent("Uno"), FiveAgent("Cinco")))
        game.reset()
        game.scores[0] = 4 // Uno llega a 5, Cinco también
        game.playRound()
        assertEquals(listOf(4, 4), game.scores)
    }

    @Test
    fun siNadieSeMueveNoSeCastigaEstarJuntos() {
        val game = Game(listOf(OneAgent("A"), OneAgent("B")))
        game.reset()
        game.scores[0] = 5
        game.scores[1] = 5
        game.playRound() // Los dos eligen 1, coinciden y se quedan quietos en el 5
        assertEquals(listOf(5, 5), game.scores)
    }

    @Test
    fun llegarALaMetaALaVezNoBaja() {
        val game = Game(listOf(OneAgent("Uno"), FiveAgent("Cinco")))
        game.reset()
        game.scores[0] = 19
        game.scores[1] = 15
        game.playRound()
        assertEquals(listOf(20, 20), game.scores)
    }

    @Test
    fun sinCadenasBajarAUnaTrampaNoHaceNada() {
        val game = Game(listOf(OneAgent("Uno"), FiveAgent("Cinco")))
        game.reset()
        game.scores[0] = 8 // Uno llega a 9
        game.scores[1] = 4 // Cinco llega a 9: comparten y bajan al 8, que es trampa, pero no se aplica
        game.playRound()
        assertEquals(listOf(8, 8), game.scores)
    }
}
