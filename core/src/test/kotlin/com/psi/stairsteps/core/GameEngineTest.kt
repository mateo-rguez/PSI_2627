package com.psi.stairsteps.core

import com.psi.stairsteps.core.engine.GameEngine
import com.psi.stairsteps.core.model.Choice
import com.psi.stairsteps.core.model.Choice.FIVE
import com.psi.stairsteps.core.model.Choice.ONE
import com.psi.stairsteps.core.model.Choice.THREE
import com.psi.stairsteps.core.model.GameState
import com.psi.stairsteps.core.model.PlayerId
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class GameEngineTest {

    private val p = (0..3).map(::PlayerId)
    private fun choices(vararg c: Choice) = p.zip(c.toList()).toMap()
    private fun stateAt(vararg pos: Int) = GameState.initial().copy(positions = p.zip(pos.toList()).toMap())

    @Test
    fun `pareja que coincide no avanza y el resto si`() {
        val r = GameEngine.resolveRound(GameState.initial(), choices(ONE, THREE, FIVE, ONE))
        assertEquals(setOf(p[0], p[3]), r.collided)
        assertEquals(setOf(p[1], p[2]), r.advanced)
        assertEquals(listOf(0, 3, 5, 0), p.map { r.positionsAfter.getValue(it) })
    }

    @Test
    fun `dos parejas bloquean a los cuatro`() {
        val r = GameEngine.resolveRound(GameState.initial(), choices(ONE, ONE, FIVE, FIVE))
        assertTrue(r.advanced.isEmpty())
        assertEquals(p.toSet(), r.collided)
    }

    @Test
    fun `trio coincide y el cuarto avanza`() {
        val r = GameEngine.resolveRound(GameState.initial(), choices(THREE, THREE, THREE, FIVE))
        assertEquals(setOf(p[3]), r.advanced)
        assertEquals(5, r.positionsAfter.getValue(p[3]))
    }

    @Test
    fun `los cuatro iguales nadie avanza`() {
        val r = GameEngine.resolveRound(GameState.initial(), choices(FIVE, FIVE, FIVE, FIVE))
        assertTrue(r.advanced.isEmpty())
    }

    @Test
    fun `llegar a la meta gana aunque se pase`() {
        val s = GameEngine.play(stateAt(10, 0, 0, 0), choices(FIVE, ONE, ONE, ONE))
        assertTrue(s.isOver)
        assertEquals(setOf(p[0]), s.winners)
        assertEquals(15, s.positionOf(p[0]))
    }

    @Test
    fun `varios llegan en la misma ronda y ganan todos`() {
        val s = GameEngine.play(stateAt(11, 9, 7, 0), choices(ONE, THREE, FIVE, ONE))
        // P1 y P4 coinciden con 1 -> P1 no llega. P2 (12) y P3 (12) ganan.
        assertEquals(setOf(p[1], p[2]), s.winners)
    }

    @Test
    fun `no se puede jugar con la partida terminada`() {
        val s = GameEngine.play(stateAt(11, 0, 0, 0), choices(ONE, THREE, FIVE, FIVE))
        assertFailsWith<IllegalStateException> { GameEngine.play(s, choices(ONE, THREE, FIVE, FIVE)) }
    }

    @Test
    fun `faltan elecciones es error`() {
        assertFailsWith<IllegalArgumentException> {
            GameEngine.resolveRound(GameState.initial(), mapOf(p[0] to ONE))
        }
    }

    @Test
    fun `apply avanza ronda y guarda historial`() {
        val s = GameEngine.play(GameState.initial(), choices(ONE, THREE, FIVE, ONE))
        assertEquals(2, s.round)
        assertEquals(1, s.history.size)
    }
}
