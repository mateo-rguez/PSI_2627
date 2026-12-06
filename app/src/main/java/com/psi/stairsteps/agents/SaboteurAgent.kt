package com.psi.stairsteps.agents

import com.psi.stairsteps.Rules

/**
 * Agente SABOTEADOR: cuando el líder se escapa, se sacrifica para frenarlo.
 *
 * Si el líder le saca SABOTAGE_GAP escalones o más, elige el número que más ha usado
 * el líder en esta partida, para coincidir con él: si acierta, ninguno de los dos sube.
 * Si la partida está igualada, juega al azar (sin repetir demasiado).
 *
 * A él no le hace ganar mucho, pero cambia quién gana y hace las partidas más interesantes.
 */
class SaboteurAgent(name: String) : Agent(name) {

    /** Ventaja del líder a partir de la cual empieza a sabotear. */
    private val SABOTAGE_GAP = 6

    /** Lo que eligió cada jugador en cada ronda de esta partida: rounds[ronda][jugador]. */
    private val rounds = mutableListOf<List<Int>>()

    /** Números que he elegido yo en esta partida, en orden. */
    private val myChoices = mutableListOf<Int>()

    override fun onNewGame() {
        rounds.clear()
        myChoices.clear()
    }

    override fun chooseNumber(myIndex: Int, scores: List<Int>): Int {
        // Buscamos al rival que va primero
        var leader = -1
        for (i in scores.indices) {
            if (i != myIndex && (leader == -1 || scores[i] > scores[leader])) {
                leader = i
            }
        }

        // Si se ha escapado y ya sabemos algo de él, copiamos su número favorito para bloquearlo
        if (leader != -1 && rounds.isNotEmpty() && scores[leader] - scores[myIndex] >= SABOTAGE_GAP) {
            var favourite = 1
            var mostTimes = -1
            for (number in OPTIONS) {
                val times = rounds.count { it[leader] == number }
                if (times > mostTimes) {
                    mostTimes = times
                    favourite = number
                }
            }
            return favourite // Aunque lo repita: bloquear al líder sigue funcionando
        }

        // Si no, al azar, pero sin repetir demasiado
        val allowed = OPTIONS.filter { !wouldRepeatTooMuch(it) }
        if (allowed.isEmpty()) {
            return OPTIONS.random()
        }
        return allowed.random()
    }

    override fun onRoundResult(myIndex: Int, choices: List<Int>, steps: List<Int>, scores: List<Int>) {
        rounds.add(choices)
        myChoices.add(choices[myIndex])
    }

    /** true si elegir este número sería repetirlo Rules.repeatLimit veces seguidas (y esa ronda no subiría). */
    private fun wouldRepeatTooMuch(number: Int): Boolean {
        val lastChoices = myChoices.takeLast(Rules.repeatLimit - 1)
        return lastChoices.size == Rules.repeatLimit - 1 && lastChoices.all { it == number }
    }
}
