package com.psi.stairsteps

import com.psi.stairsteps.agents.Agent

/** Escalones necesarios para ganar (en JADE: "score > 19"). */
const val STEPS_TO_WIN = 20

/** Máximo de rondas por si nadie llega nunca arriba. */
const val MAX_ROUNDS = 50

/**
 * Regla del juego: cada jugador sube tantos escalones como el número que eligió,
 * pero SOLO si nadie más eligió ese mismo número. Si coincide con alguien, sube 0.
 *
 * Ejemplo: choices = [1, 1, 3, 5]  ->  resultado = [0, 0, 3, 5]
 *
 * (Sustituye a la tabla payoff() del MainAgent de JADE.)
 */
fun calculateSteps(choices: List<Int>): List<Int> {
    val steps = mutableListOf<Int>()
    for (choice in choices) {
        val timesChosen = choices.count { it == choice }
        if (timesChosen == 1) {
            steps.add(choice)
        } else {
            steps.add(0)
        }
    }
    return steps
}

/**
 * Una partida entre varios agentes (equivale al GameManager del MainAgent de JADE).
 */
class Game(val players: List<Agent>) {

    /** Escalón en el que está cada jugador (mismo orden que players). */
    val scores = MutableList(players.size) { 0 }

    /** Número de rondas jugadas. */
    var round = 0

    /** Empieza una partida nueva desde cero. */
    fun reset() {
        for (i in scores.indices) {
            scores[i] = 0
        }
        round = 0
        for (player in players) {
            player.onNewGame()
        }
    }

    /** Juega una ronda y devuelve un texto con lo que ha pasado, para el log. */
    fun playRound(): String {
        round++

        // 1. Cada agente elige su número (todos "a la vez": nadie ve lo que eligen los demás)
        val choices = mutableListOf<Int>()
        for (player in players) {
            var choice = player.chooseNumber()
            if (choice !in Agent.OPTIONS) {
                choice = 1 // Si un agente devuelve algo raro, le ponemos un 1 (como en JADE)
            }
            choices.add(choice)
        }

        // 2. Calculamos cuánto sube cada uno y lo sumamos
        val steps = calculateSteps(choices)
        for (i in players.indices) {
            scores[i] += steps[i]
        }

        // 3. Avisamos a todos los agentes del resultado
        for (i in players.indices) {
            players[i].onRoundResult(i, choices, steps)
        }

        // 4. Texto para el log, una línea por jugador. Por ejemplo:
        //    --- Ronda 3 ---
        //    Random1: eligió 5 y sube 5 → va por 12
        //    Random2: eligió 3, repetido, no sube → va por 8
        var text = "--- Ronda $round ---"
        for (i in players.indices) {
            text += "\n${players[i].name}: eligió ${choices[i]}"
            if (steps[i] > 0) {
                text += " y sube ${steps[i]}"
            } else {
                text += ", repetido, no sube"
            }
            text += " → va por ${scores[i]}"
        }
        return text
    }

    /** La partida acaba si alguien llega arriba o se alcanza el máximo de rondas. */
    fun isOver(): Boolean {
        return scores.max() >= STEPS_TO_WIN || round >= MAX_ROUNDS
    }

    /** Devuelve el nombre del ganador (o ganadores, si hay empate). */
    fun winnersText(): String {
        val best = scores.max()
        val winners = mutableListOf<String>()
        for (i in players.indices) {
            if (scores[i] == best) {
                winners.add(players[i].name)
            }
        }
        return winners.joinToString(", ")
    }

    /** Texto con el escalón de cada jugador, una línea por jugador: "Random1: 7 escalones" */
    fun scoresText(): String {
        val parts = mutableListOf<String>()
        for (i in players.indices) {
            parts.add("${players[i].name}: ${scores[i]} escalones")
        }
        return parts.joinToString("\n")
    }
}
