package com.psi.stairsteps.agents

import com.psi.stairsteps.Rules

/**
 * Agente ANTI-ÚLTIMO: supone que cada rival va a repetir lo que eligió en la ronda anterior,
 * y elige el número más alto que ningún rival eligió entonces (así, en teoría, nadie coincide con él).
 *
 * Es la forma más sencilla de "modelar al rival": predecir que hará lo mismo que la última vez.
 * En teoría de juegos se llama "mejor respuesta a la última jugada".
 *
 * En la primera ronda (no hay ronda anterior) o si todos los números estaban ocupados, elige al azar.
 */
class AntiLastAgent(name: String) : Agent(name) {

    /** Números que he elegido yo en esta partida, en orden. */
    private val myChoices = mutableListOf<Int>()

    /** Lo que eligió cada jugador en la ronda anterior (vacío si aún no hubo ninguna). */
    private var lastRoundChoices = listOf<Int>()

    override fun onNewGame() {
        myChoices.clear()
        lastRoundChoices = listOf()
    }

    override fun chooseNumber(myIndex: Int, scores: List<Int>): Int {
        if (lastRoundChoices.isNotEmpty()) {
            // Probamos del más alto al más bajo
            for (number in listOf(5, 3, 1)) {
                var someRivalChoseIt = false
                for (i in lastRoundChoices.indices) {
                    if (i != myIndex && lastRoundChoices[i] == number) {
                        someRivalChoseIt = true
                    }
                }
                if (!someRivalChoseIt && !wouldRepeatTooMuch(number)) {
                    return number
                }
            }
        }

        // Si no hay ninguno libre: al azar, pero sin repetir demasiado
        val allowed = OPTIONS.filter { !wouldRepeatTooMuch(it) }
        if (allowed.isEmpty()) {
            return OPTIONS.random()
        }
        return allowed.random()
    }

    override fun onRoundResult(myIndex: Int, choices: List<Int>, steps: List<Int>, scores: List<Int>) {
        myChoices.add(choices[myIndex])
        lastRoundChoices = choices
    }

    /** true si elegir este número sería repetirlo Rules.repeatLimit veces seguidas (y esa ronda no subiría). */
    private fun wouldRepeatTooMuch(number: Int): Boolean {
        val lastChoices = myChoices.takeLast(Rules.repeatLimit - 1)
        return lastChoices.size == Rules.repeatLimit - 1 && lastChoices.all { it == number }
    }
}
