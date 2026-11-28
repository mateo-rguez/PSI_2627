package com.psi.stairsteps

import org.junit.Assert.assertEquals
import org.junit.Test

/** Tests de la regla del juego. Se ejecutan en el ordenador, sin móvil. */
class GameTest {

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
}
