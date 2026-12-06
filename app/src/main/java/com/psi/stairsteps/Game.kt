package com.psi.stairsteps

import com.psi.stairsteps.agents.Agent

// Las reglas (escalones para ganar, penalizaciones, casillas...) están en Rules.kt

/**
 * Regla básica: cada jugador sube tantos escalones como el número que eligió,
 * pero SOLO si nadie más eligió ese mismo número. Si coincide con alguien, se queda quieto.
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

    /** Números que ha elegido cada jugador en las rondas anteriores (para la penalización por repetir). */
    val history = List(players.size) { mutableListOf<Int>() }

    /** Estadísticas de la partida, por jugador (las usa el torneo). */
    val numberMatches = MutableList(players.size) { 0 } // veces que eligió el mismo número que otro
    val collisions = MutableList(players.size) { 0 }   // veces que acabó en el mismo escalón que otro
    val trapsFallen = MutableList(players.size) { 0 }  // veces que cayó en una trampa
    val leaderHits = MutableList(players.size) { 0 }   // veces que retrocedió por una casilla anti-líder

    /** Número de rondas jugadas. */
    var round = 0

    /** Empieza una partida nueva desde cero. */
    fun reset() {
        for (i in scores.indices) {
            scores[i] = 0
            history[i].clear()
            numberMatches[i] = 0
            collisions[i] = 0
            trapsFallen[i] = 0
            leaderHits[i] = 0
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

        // 2. Calculamos cuánto sube cada uno (0 si su número coincide con el de otro)
        val steps = calculateSteps(choices).toMutableList()

        // 3. Penalización por repetir: si es la Rules.repeatLimit-ésima vez seguida con el mismo número, no sube
        val repeated = MutableList(players.size) { false }
        for (i in players.indices) {
            val lastChoices = history[i].takeLast(Rules.repeatLimit)
            val allTheSame = lastChoices.size == Rules.repeatLimit && lastChoices.all { it == choices[i] }
            if (allTheSame && steps[i] > 0) {
                steps[i] = 0
                repeated[i] = true
            }
        }

        // 4. Movemos a cada jugador
        val before = scores.toList()
        for (i in players.indices) {
            scores[i] = scores[i] + steps[i]
            if (choices.count { it == choices[i] } > 1) {
                numberMatches[i]++
            }
        }

        // Texto de la ronda, una línea por jugador. Por ejemplo:
        //    Random-1: eligió 5 y sube 5 → va por 12
        //    Random-2: eligió 3, coincide con otro, no sube → va por 7
        for (i in players.indices) {
            text += "\n${players[i].name}: eligió ${choices[i]}"
            if (repeated[i]) {
                text += " por ${Rules.repeatLimit}.ª vez seguida, no sube"
            } else if (steps[i] > 0) {
                text += " y sube ${steps[i]}"
            } else {
                text += ", coincide con otro, no sube"
            }
            text += " → va por ${scores[i]}"
        }

        // Todo lo que viene ahora (escalón compartido y casillas especiales) se mira con la posición
        // justo después de moverse. Así los efectos no se encadenan: si bajas a una trampa, no pasa nada más.
        val afterMove = scores.toList()

        // 5. Escalón compartido: si dos o más acaban en el mismo escalón, bajan todos Rules.collisionPenalty.
        //    Solo cuenta si alguno de ellos se ha movido en esta ronda (si ya estaban juntos y nadie se movió, no pasa nada).
        //    El escalón 0 (la salida) y la meta no cuentan.
        for (i in players.indices) {
            val step = afterMove[i]
            if (step == 0 || step >= Rules.stepsToWin) {
                continue
            }
            var sharesStep = false
            var someoneMoved = afterMove[i] != before[i]
            for (j in players.indices) {
                if (j != i && afterMove[j] == step) {
                    sharesStep = true
                    if (afterMove[j] != before[j]) {
                        someoneMoved = true
                    }
                }
            }
            if (sharesStep && someoneMoved) {
                scores[i] = maxOf(0, scores[i] - Rules.collisionPenalty)
                collisions[i]++
                text += "\n¡${players[i].name} comparte el escalón $step! Baja ${Rules.collisionPenalty} → va por ${scores[i]}"
            }
        }

        // 6. Casillas trampa: quien cae en una retrocede
        for (i in players.indices) {
            if (afterMove[i] != before[i] && afterMove[i] in Rules.trapSquares) {
                scores[i] = maxOf(0, scores[i] - Rules.squareEffect)
                trapsFallen[i]++
                text += "\n¡${players[i].name} cae en una trampa! Retrocede ${Rules.squareEffect} → va por ${scores[i]}"
            }
        }

        // 7. Casillas anti-líder: si alguien que no es el líder cae en una, el líder retrocede
        val best = afterMove.max()
        val landers = mutableListOf<String>()
        for (i in players.indices) {
            if (afterMove[i] != before[i] && afterMove[i] in Rules.leaderSquares && afterMove[i] < best) {
                landers.add(players[i].name)
            }
        }
        if (landers.isNotEmpty()) {
            text += "\n${landers.joinToString(", ")} cae en una casilla anti-líder"
            for (i in players.indices) {
                if (afterMove[i] == best) {
                    scores[i] = maxOf(0, scores[i] - Rules.squareEffect)
                    leaderHits[i]++
                    text += "\n${players[i].name} (líder) retrocede ${Rules.squareEffect} → va por ${scores[i]}"
                }
            }
        }

        // 8. Avisamos a todos los agentes del resultado
        for (i in players.indices) {
            players[i].onRoundResult(i, choices, steps, scores.toList())
        }

        return text
    }

    /** La partida acaba si alguien llega arriba o se alcanza el máximo de rondas. */
    fun isOver(): Boolean {
        return scores.max() >= Rules.stepsToWin || round >= Rules.maxRounds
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
