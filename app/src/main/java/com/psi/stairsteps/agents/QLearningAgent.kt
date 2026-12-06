package com.psi.stairsteps.agents

import com.psi.stairsteps.Rules
import kotlin.math.pow
import kotlin.random.Random

/**
 * Agente Q-LEARNING: aprende desde cero qué número le conviene en cada situación,
 * solo a base de jugar (aprendizaje por refuerzo).
 *
 * IDEA:
 *   - Lleva una TABLA Q: para cada "situación" de la partida guarda cuánto vale elegir 1, 3 o 5.
 *     Al principio todo vale 0 (no sabe nada).
 *   - En cada ronda mira en qué situación está y elige el número con más valor en la tabla
 *     (aunque a veces, con probabilidad "épsilon", elige al azar para descubrir cosas nuevas).
 *   - Al acabar la ronda recibe una RECOMPENSA (lo que ha subido o bajado, y un premio grande
 *     al acabar la partida si gana) y corrige la tabla con la fórmula de Q-learning:
 *
 *       Q[situación, número] += ALPHA · (recompensa + GAMMA · mejor Q de la situación siguiente − Q[situación, número])
 *
 *     Es decir: "lo que pensaba que valía" se acerca un poco a "lo que ha valido de verdad
 *     más lo que espero conseguir a partir de ahora".
 *
 * Si hay varios agentes Q-learning en la misma mesa, cada uno con su tabla, aprendiendo a la vez,
 * eso es MARL (multi-agent reinforcement learning) en su versión más sencilla: "Independent Q-Learning".
 *
 * LA SITUACIÓN (estado) se resume en un texto como "cerca|5|malo-normal-gana|3":
 *   1. Distancia al líder: "líder", "cerca" (a 5 o menos) o "lejos"
 *   2. Número que no puedo elegir porque sería repetirlo demasiado: "-", "1", "3" o "5"
 *   3. A dónde me lleva cada número (1, 3 y 5): "gana" (meta), "bueno" (casilla anti-líder),
 *      "malo" (trampa, o escalón donde está o puede caer un rival) o "normal"
 *   4. Número que más eligieron los rivales en la ronda anterior: "-", "1", "3" o "5"
 *      (esto es lo que le permite "leer al rival")
 */
class QLearningAgent(name: String) : Agent(name) {

    /** Velocidad de aprendizaje: cuánto se corrige la tabla en cada ronda (0 = nada, 1 = todo). */
    private val ALPHA = 0.1

    /** Cuánto le importa el futuro frente a la recompensa inmediata (0 = nada, 1 = igual). */
    private val GAMMA = 0.9

    /** Premio al acabar la partida si gana, y castigo si gana otro. */
    private val WIN_REWARD = 10.0
    private val LOSE_REWARD = -5.0

    /**
     * La tabla Q. La clave es la situación (texto) y el valor son 3 números:
     * el valor de elegir 1, el de elegir 3 y el de elegir 5 (en el mismo orden que OPTIONS).
     */
    val qTable = HashMap<String, DoubleArray>()

    /** Partidas que lleva entrenadas (se guarda junto con la tabla). */
    var gamesTrained = 0

    /** Si es false, no explora ni aprende: juega con lo que ya sabe. */
    private var training = true

    // ----- Lo que recuerda durante una partida -----
    private val myChoices = mutableListOf<Int>()     // números que he elegido en esta partida
    private var lastRoundChoices = listOf<Int>()     // lo que eligió cada jugador en la ronda anterior
    private var previousState: String? = null        // situación de la ronda anterior (null = no hay)
    private var previousAction = 0                   // posición en OPTIONS del número que elegí
    private var pendingReward = 0.0                  // recompensa de la ronda anterior, aún sin aprender
    private var scoreBefore = 0                      // mi escalón al empezar la ronda

    override fun setTraining(on: Boolean) {
        training = on
    }

    override fun onNewGame() {
        myChoices.clear()
        lastRoundChoices = listOf()
        previousState = null
        pendingReward = 0.0
    }

    /** Probabilidad de elegir al azar. Empieza en 30 % y baja hasta 5 % a medida que entrena. */
    fun epsilon(): Double {
        return maxOf(0.05, 0.3 * 0.999.pow(gamesTrained))
    }

    override fun chooseNumber(myIndex: Int, scores: List<Int>): Int {
        val state = describeState(myIndex, scores)

        // 1. Aprendemos de la ronda anterior, ahora que ya sabemos a qué situación nos llevó
        if (training && previousState != null) {
            updateQ(previousState!!, previousAction, pendingReward, state)
        }

        // 2. Elegimos: a veces al azar (explorar), y si no, el número con más valor (aprovechar)
        val action: Int
        if (training && Random.nextDouble() < epsilon()) {
            action = Random.nextInt(OPTIONS.size)
        } else {
            action = bestAction(state)
        }

        previousState = state
        previousAction = action
        scoreBefore = scores[myIndex]
        return OPTIONS[action]
    }

    override fun onRoundResult(myIndex: Int, choices: List<Int>, steps: List<Int>, scores: List<Int>) {
        myChoices.add(choices[myIndex])
        lastRoundChoices = choices

        // Recompensa de esta ronda: lo que he subido o bajado (casillas incluidas)
        var reward = (scores[myIndex] - scoreBefore).toDouble()

        // ¿Se ha acabado la partida? (alguien ha llegado a la meta o se han jugado todas las rondas)
        val gameOver = scores.max() >= Rules.stepsToWin || myChoices.size >= Rules.maxRounds
        if (!gameOver) {
            pendingReward = reward // Se aprenderá en la próxima ronda, cuando sepamos la situación siguiente
            return
        }

        // Fin de la partida: premio si voy primero, castigo si no, y aprendemos ya (no hay situación siguiente)
        if (scores[myIndex] == scores.max()) {
            reward += WIN_REWARD
        } else {
            reward += LOSE_REWARD
        }
        if (training && previousState != null) {
            updateQ(previousState!!, previousAction, reward, null)
            gamesTrained++
        }
        previousState = null
    }

    /**
     * La fórmula de Q-learning. Si nextState es null, la partida ha terminado y no hay futuro que sumar.
     */
    fun updateQ(state: String, action: Int, reward: Double, nextState: String?) {
        val values = valuesOf(state)
        var future = 0.0
        if (nextState != null) {
            future = valuesOf(nextState).max()
        }
        values[action] += ALPHA * (reward + GAMMA * future - values[action])
    }

    /** Posición en OPTIONS del número con más valor en esta situación (si empatan, uno de ellos al azar). */
    private fun bestAction(state: String): Int {
        // Solo leemos: si la situación es nueva, todos valen 0 (y no la añadimos a la tabla)
        val values = qTable[state] ?: DoubleArray(OPTIONS.size)
        val best = values.max()
        val bestActions = mutableListOf<Int>()
        for (i in values.indices) {
            if (values[i] == best) {
                bestActions.add(i)
            }
        }
        return bestActions.random()
    }

    /** Los 3 valores de una situación. Si es la primera vez que la vemos, la añadimos a la tabla con ceros. */
    private fun valuesOf(state: String): DoubleArray {
        if (!qTable.containsKey(state)) {
            qTable[state] = DoubleArray(OPTIONS.size)
        }
        return qTable[state]!!
    }

    /** Resume la partida en un texto corto (ver la explicación al principio del archivo). */
    fun describeState(myIndex: Int, scores: List<Int>): String {
        val myScore = scores[myIndex]

        // 1. Distancia al líder
        var bestRival = 0
        for (i in scores.indices) {
            if (i != myIndex && scores[i] > bestRival) {
                bestRival = scores[i]
            }
        }
        val leaderText = if (myScore >= bestRival) {
            "líder"
        } else if (bestRival - myScore <= 5) {
            "cerca"
        } else {
            "lejos"
        }

        // 2. Número que no puedo repetir
        var forbidden = "-"
        val lastChoices = myChoices.takeLast(Rules.repeatLimit - 1)
        if (lastChoices.size == Rules.repeatLimit - 1 && lastChoices.all { it == lastChoices[0] }) {
            forbidden = lastChoices[0].toString()
        }

        // 3. A dónde me lleva cada número
        val destinations = mutableListOf<String>()
        for (number in OPTIONS) {
            val destination = myScore + number
            var text = "normal"
            if (destination >= Rules.stepsToWin) {
                text = "gana"
            } else if (destination in Rules.trapSquares || someRivalCanBeThere(destination, myIndex, scores)) {
                text = "malo"
            } else if (destination in Rules.leaderSquares && destination < bestRival) {
                text = "bueno"
            }
            destinations.add(text)
        }

        // 4. Número favorito de los rivales en la ronda anterior
        var rivalsFavourite = "-"
        if (lastRoundChoices.isNotEmpty()) {
            var mostTimes = 0
            for (number in OPTIONS) {
                var times = 0
                for (i in lastRoundChoices.indices) {
                    if (i != myIndex && lastRoundChoices[i] == number) {
                        times++
                    }
                }
                if (times > mostTimes) {
                    mostTimes = times
                    rivalsFavourite = number.toString()
                }
            }
        }

        return leaderText + "|" + forbidden + "|" + destinations.joinToString("-") + "|" + rivalsFavourite
    }

    /** true si algún rival está en ese escalón o puede llegar a él esta ronda. */
    private fun someRivalCanBeThere(step: Int, myIndex: Int, scores: List<Int>): Boolean {
        for (i in scores.indices) {
            if (i == myIndex) {
                continue
            }
            if (scores[i] == step) {
                return true
            }
            for (number in OPTIONS) {
                if (scores[i] + number == step) {
                    return true
                }
            }
        }
        return false
    }

    // ----- Guardar y cargar la tabla como texto (el archivo lo escribe QTableStorage.kt) -----

    /**
     * Convierte la tabla en texto: la primera línea dice cuántas partidas lleva entrenadas,
     * y luego una línea por situación: "situación;valor de 1;valor de 3;valor de 5".
     */
    fun tableToText(): String {
        var text = "partidas=$gamesTrained\n"
        for ((state, values) in qTable) {
            text += state + ";" + values.joinToString(";") + "\n"
        }
        return text
    }

    /** Lee una tabla guardada con tableToText(). Si el texto está vacío, se queda con la tabla vacía. */
    fun loadFromText(text: String) {
        qTable.clear()
        gamesTrained = 0
        for (line in text.lines()) {
            if (line.startsWith("partidas=")) {
                gamesTrained = line.removePrefix("partidas=").toIntOrNull() ?: 0
            } else if (line.contains(";")) {
                val parts = line.split(";")
                val values = DoubleArray(OPTIONS.size)
                for (i in values.indices) {
                    values[i] = parts[i + 1].toDoubleOrNull() ?: 0.0
                }
                qTable[parts[0]] = values
            }
        }
    }

    /** Para el informe del torneo: cuánto sabe. (Lo que de verdad demuestra si ha aprendido es su % de victorias.) */
    override fun summary(): String {
        return "   Q-learning de $name: conoce ${qTable.size} situaciones, " +
            "$gamesTrained partidas entrenadas, explora un ${Math.round(epsilon() * 100)} %"
    }
}
