package com.psi.stairsteps

import com.psi.stairsteps.agents.Agent

/** Escalones necesarios para ganar (en JADE: "score > 19"). */
const val STEPS_TO_WIN = 20

/** Máximo de rondas por si nadie llega nunca arriba. */
const val MAX_ROUNDS = 50

/** Escalones que baja quien coincide con otro jugador. */
const val COLLISION_PENALTY = 1

/** Si eliges el mismo número estas rondas seguidas, esa ronda no subes. */
const val REPEAT_LIMIT = 3

/** Escalones que se retrocede al activarse una casilla especial. */
const val SQUARE_EFFECT = 3

/** Casillas trampa: quien termina aquí retrocede SQUARE_EFFECT escalones. */
val TRAP_SQUARES = listOf(8, 16)

/** Casillas anti-líder: si alguien termina aquí, el líder retrocede SQUARE_EFFECT escalones. */
val LEADER_SQUARES = listOf(6, 13)

/**
 * Regla básica: cada jugador sube tantos escalones como el número que eligió,
 * pero SOLO si nadie más eligió ese mismo número. Si coincide con alguien, baja COLLISION_PENALTY.
 *
 * Ejemplo: choices = [1, 1, 3, 5]  ->  resultado = [-1, -1, 3, 5]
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
            steps.add(-COLLISION_PENALTY)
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

    /** Números que ha elegido cada jugador en las rondas anteriores (para la penalización por repetir). */
    val history = List(players.size) { mutableListOf<Int>() }

    /** Número de rondas jugadas. */
    var round = 0

    /** Empieza una partida nueva desde cero. */
    fun reset() {
        for (i in scores.indices) {
            scores[i] = 0
            history[i].clear()
        }
        round = 0
        for (player in players) {
            player.onNewGame()
        }
    }

    /** Juega una ronda y devuelve un texto con lo que ha pasado, para el log. */
    fun playRound(): String {
        round++
        var text = "--- Ronda $round ---"

        // 1. Cada agente elige su número (todos "a la vez": nadie ve lo que eligen los demás)
        val choices = mutableListOf<Int>()
        for (i in players.indices) {
            var choice = players[i].chooseNumber(i, scores.toList())
            if (choice !in Agent.OPTIONS) {
                choice = 1 // Si un agente devuelve algo raro, le ponemos un 1 (como en JADE)
            }
            choices.add(choice)
            history[i].add(choice)
        }

        // 2. Calculamos cuánto sube (o baja, si coincide con alguien) cada uno
        val steps = calculateSteps(choices).toMutableList()

        // 3. Penalización por repetir: si es la REPEAT_LIMIT-ésima vez seguida con el mismo número, no sube
        val repeated = MutableList(players.size) { false }
        for (i in players.indices) {
            val lastChoices = history[i].takeLast(REPEAT_LIMIT)
            val allTheSame = lastChoices.size == REPEAT_LIMIT && lastChoices.all { it == choices[i] }
            if (allTheSame && steps[i] > 0) {
                steps[i] = 0
                repeated[i] = true
            }
        }

        // 4. Movemos a cada jugador (nadie baja de 0)
        val before = scores.toList()
        for (i in players.indices) {
            scores[i] = maxOf(0, scores[i] + steps[i])
        }

        // Texto de la ronda, una línea por jugador. Por ejemplo:
        //    Random1: eligió 5 y sube 5 → va por 12
        //    Random2: eligió 3, coincide con otro, baja 1 → va por 7
        for (i in players.indices) {
            text += "\n${players[i].name}: eligió ${choices[i]}"
            if (repeated[i]) {
                text += " por $REPEAT_LIMIT.ª vez seguida, no sube"
            } else if (steps[i] > 0) {
                text += " y sube ${steps[i]}"
            } else {
                text += ", coincide con otro, baja $COLLISION_PENALTY"
            }
            text += " → va por ${scores[i]}"
        }

        // Las casillas especiales se miran con la posición justo después de moverse,
        // y solo para quien ha cambiado de escalón en esta ronda (así no se encadenan).
        val afterMove = scores.toList()

        // 5. Casillas trampa: quien cae en una retrocede
        for (i in players.indices) {
            if (afterMove[i] != before[i] && afterMove[i] in TRAP_SQUARES) {
                scores[i] = maxOf(0, scores[i] - SQUARE_EFFECT)
                text += "\n¡${players[i].name} cae en una trampa! Retrocede $SQUARE_EFFECT → va por ${scores[i]}"
            }
        }

        // 6. Casillas anti-líder: si alguien que no es el líder cae en una, el líder retrocede
        val best = afterMove.max()
        val landers = mutableListOf<String>()
        for (i in players.indices) {
            if (afterMove[i] != before[i] && afterMove[i] in LEADER_SQUARES && afterMove[i] < best) {
                landers.add(players[i].name)
            }
        }
        if (landers.isNotEmpty()) {
            text += "\n${landers.joinToString(", ")} cae en una casilla anti-líder"
            for (i in players.indices) {
                if (afterMove[i] == best) {
                    scores[i] = maxOf(0, scores[i] - SQUARE_EFFECT)
                    text += "\n${players[i].name} (líder) retrocede $SQUARE_EFFECT → va por ${scores[i]}"
                }
            }
        }

        // 7. Avisamos a todos los agentes del resultado
        for (i in players.indices) {
            players[i].onRoundResult(i, choices, steps, scores.toList())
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
