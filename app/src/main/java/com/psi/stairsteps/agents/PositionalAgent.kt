package com.psi.stairsteps.agents

import com.psi.stairsteps.Rules

/**
 * Agente POSICIONAL: no mira a los rivales, mira el TABLERO.
 *
 * Para cada número calcula a qué escalón llegaría (suponiendo que nadie coincide con él)
 * y le da puntos:
 *   - Llegar a la meta: +100 (¡ganar es lo más importante!)
 *   - Caer en una trampa: -10
 *   - Caer en una casilla anti-líder sin ser el líder: + lo que retrocede el líder
 *   - Caer donde está un rival, o donde podría caer un rival: - la penalización por cada rival
 *     (si acabamos en el mismo escalón, bajamos los dos)
 *   - Además, siempre suma el propio número (subir más es mejor)
 * y elige el número con más puntos.
 *
 * Ojo: como solo mira el tablero, si dos jugadores están en el mismo sitio querrán el mismo número
 * y ninguno de los dos subirá.
 */
class PositionalAgent(name: String) : Agent(name) {

    /** Números que he elegido yo en esta partida, en orden. */
    private val myChoices = mutableListOf<Int>()

    override fun onNewGame() {
        myChoices.clear()
    }

    override fun chooseNumber(myIndex: Int, scores: List<Int>): Int {
        val myScore = scores[myIndex]

        // Escalón del mejor rival
        var bestRivalScore = 0
        for (i in scores.indices) {
            if (i != myIndex && scores[i] > bestRivalScore) {
                bestRivalScore = scores[i]
            }
        }

        var bestNumber = 1
        var bestPoints = -1000
        for (number in OPTIONS) {
            if (wouldRepeatTooMuch(number)) {
                continue // Este número no me haría subir, ni lo considero
            }

            val destination = myScore + number
            var points = number
            if (destination >= Rules.stepsToWin) {
                points += 100
            } else if (destination in Rules.trapSquares) {
                points -= 10
            } else if (destination in Rules.leaderSquares && destination < bestRivalScore) {
                points += Rules.squareEffect
            }

            // Escalón compartido: restamos por cada rival que esté ahí o pueda llegar ahí
            if (destination < Rules.stepsToWin) {
                for (i in scores.indices) {
                    if (i == myIndex) {
                        continue
                    }
                    if (scores[i] == destination) {
                        points -= Rules.collisionPenalty
                    }
                    for (rivalNumber in OPTIONS) {
                        if (scores[i] + rivalNumber == destination) {
                            points -= Rules.collisionPenalty
                        }
                    }
                }
            }

            if (points > bestPoints) {
                bestPoints = points
                bestNumber = number
            }
        }
        return bestNumber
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
