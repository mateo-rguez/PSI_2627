package com.psi.stairsteps.agents

import com.psi.stairsteps.Rules

/**
 * Agente de FRECUENCIAS: cuenta qué número suele elegir cada rival y, con eso,
 * calcula qué número le conviene más.
 *
 * En teoría de juegos esto se llama "fictitious play": suponer que cada rival juega
 * al azar con las mismas proporciones que ha usado hasta ahora, y responder a eso de la mejor forma.
 *
 * Cómo decide, para cada número x (1, 3 o 5):
 *   1. Probabilidad de que un rival elija un número = (veces que lo eligió + 1) / (rondas jugadas + 3)
 *      (el "+1" y el "+3" son para que al principio, sin datos, todo valga 1/3)
 *   2. Probabilidad de que x quede libre = producto de (1 - probabilidad de elegir x) de cada rival
 *   3. Riesgo de compartir escalón = suma, para cada rival, de la probabilidad de que acabe
 *      justo en el escalón al que yo llegaría (porque elige el número que le lleva ahí,
 *      o porque ya está ahí y se queda quieto)
 *   4. Valor esperado = x · P(libre) - penalización · riesgo
 * y elige el número con más valor esperado.
 */
class FrequencyAgent(name: String) : Agent(name) {

    /**
     * Probabilidad aproximada de que un rival se quede quieto en una ronda (porque su número
     * coincidió con el de otro). No la calculamos: es una estimación fija para no complicarlo.
     */
    private val STAY_PROBABILITY = 0.3

    /** Lo que eligió cada jugador en cada ronda de esta partida: rounds[ronda][jugador]. */
    private val rounds = mutableListOf<List<Int>>()

    /** Números que he elegido yo en esta partida, en orden. */
    private val myChoices = mutableListOf<Int>()

    override fun onNewGame() {
        rounds.clear()
        myChoices.clear()
    }

    override fun chooseNumber(myIndex: Int, scores: List<Int>): Int {
        var bestNumber = 1
        var bestValue = -1000.0

        for (number in OPTIONS) {
            if (wouldRepeatTooMuch(number)) {
                continue // Este número no me haría subir, ni lo considero
            }

            val destination = scores[myIndex] + number

            var probabilityFree = 1.0 // Probabilidad de que NINGÚN rival elija este número
            var risk = 0.0            // Riesgo de que algún rival acabe en mi mismo escalón
            for (rival in scores.indices) {
                if (rival == myIndex) {
                    continue
                }
                probabilityFree *= (1 - probabilityOfChoosing(rival, number))

                // ¿Puede el rival acabar en mi escalón de destino? (la meta no cuenta)
                if (destination < Rules.stepsToWin) {
                    for (rivalNumber in OPTIONS) {
                        if (scores[rival] + rivalNumber == destination) {
                            risk += probabilityOfChoosing(rival, rivalNumber)
                        }
                    }
                    if (scores[rival] == destination) {
                        risk += STAY_PROBABILITY
                    }
                }
            }

            val expectedValue = number * probabilityFree - Rules.collisionPenalty * risk
            if (expectedValue > bestValue) {
                bestValue = expectedValue
                bestNumber = number
            }
        }
        return bestNumber
    }

    override fun onRoundResult(myIndex: Int, choices: List<Int>, steps: List<Int>, scores: List<Int>) {
        rounds.add(choices)
        myChoices.add(choices[myIndex])
    }

    /** Probabilidad estimada de que un rival elija un número, según lo que ha elegido hasta ahora. */
    private fun probabilityOfChoosing(rival: Int, number: Int): Double {
        val timesChosen = rounds.count { it[rival] == number }
        return (timesChosen + 1.0) / (rounds.size + OPTIONS.size)
    }

    /** true si elegir este número sería repetirlo Rules.repeatLimit veces seguidas (y esa ronda no subiría). */
    private fun wouldRepeatTooMuch(number: Int): Boolean {
        val lastChoices = myChoices.takeLast(Rules.repeatLimit - 1)
        return lastChoices.size == Rules.repeatLimit - 1 && lastChoices.all { it == number }
    }
}
