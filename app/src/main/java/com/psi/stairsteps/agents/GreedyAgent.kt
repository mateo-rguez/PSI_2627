package com.psi.stairsteps.agents

import com.psi.stairsteps.Rules

/**
 * Agente CODICIOSO (agresivo): siempre quiere subir lo máximo, así que elige 5.
 *
 * Lo único que vigila es la regla de no repetir: si elegir 5 otra vez hiciera que
 * esa ronda no subiera (por repetirlo demasiadas veces seguidas), elige 3.
 *
 * Es fácil de leer para los rivales: quien lo descubra evitará el 5.
 */
class GreedyAgent(name: String) : Agent(name) {

    /** Números que he elegido yo en esta partida, en orden. */
    private val myChoices = mutableListOf<Int>()

    override fun onNewGame() {
        myChoices.clear()
    }

    override fun chooseNumber(myIndex: Int, scores: List<Int>): Int {
        if (wouldRepeatTooMuch(5)) {
            return 3
        }
        return 5
    }

    override fun onRoundResult(myIndex: Int, choices: List<Int>, steps: List<Int>, scores: List<Int>) {
        myChoices.add(choices[myIndex])
    }

    /** true si elegir este número sería repetirlo Rules.repeatLimit veces seguidas (y esa ronda no subiría). */
    private fun wouldRepeatTooMuch(number: Int): Boolean {
        val lastChoices = myChoices.takeLast(Rules.repeatLimit - 1)
        return lastChoices.size == Rules.repeatLimit - 1 && lastChoices.all { it == number }
    }
}
