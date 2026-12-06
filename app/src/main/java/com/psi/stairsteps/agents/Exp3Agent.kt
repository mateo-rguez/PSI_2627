package com.psi.stairsteps.agents

import com.psi.stairsteps.Rules
import kotlin.math.exp
import kotlin.random.Random

/**
 * Meta-agente EXP3: un agente que APRENDE qué estrategia le funciona mejor contra sus rivales.
 *
 * IDEA (la analogía de los asesores):
 *   - Este agente no tiene una estrategia propia: tiene un "equipo de asesores"
 *     (Codicioso, Anti-último, Frecuencias, Posicional, Saboteador y Aleatorio).
 *   - Cada asesor tiene un PESO. Al principio todos pesan lo mismo.
 *   - En cada ronda sortea qué asesor le aconseja (los que más pesan salen más a menudo)
 *     y juega lo que ese asesor diga.
 *   - Después mira cuánto ha subido. Si le fue bien, le SUBE EL PESO a ese asesor.
 *   - Con el tiempo, los asesores que funcionan contra ESTOS rivales acaban mandando,
 *     pero siempre queda algo de azar (gamma), así que nunca es del todo predecible.
 *
 * El nombre técnico es "multi-armed bandit" (como elegir entre varias máquinas tragaperras),
 * y EXP3 ("Exponential-weight algorithm for Exploration and Exploitation") es la versión
 * pensada para cuando las máquinas cambian en tu contra, como rivales que también se adaptan.
 *
 * Los pesos NO se borran al empezar otra partida: así aprende a lo largo de un torneo.
 */
class Exp3Agent(name: String) : Agent(name) {

    /** Probabilidad de explorar: con un 10 % se reparte por igual entre todos los asesores. */
    private val GAMMA = 0.1

    /** Los asesores. Cada uno es un agente normal que se usa "por dentro". */
    private val advisors = listOf(
        GreedyAgent("Codicioso"),
        AntiLastAgent("AntiÚltimo"),
        FrequencyAgent("Frecuencias"),
        PositionalAgent("Posicional"),
        SaboteurAgent("Saboteador"),
        RandomAgent("Aleatorio"),
    )

    /** Peso de cada asesor (mismo orden que advisors). Empiezan todos en 1. */
    private val weights = MutableList(advisors.size) { 1.0 }

    /** Cuántas veces se ha seguido a cada asesor (para el informe del torneo). */
    private val timesUsed = MutableList(advisors.size) { 0 }

    /** Asesor elegido en esta ronda y la probabilidad que tenía de salir. */
    private var chosenAdvisor = 0
    private var chosenProbability = 1.0

    /** Mi escalón al empezar la ronda, para calcular cuánto he subido o bajado. */
    private var scoreBefore = 0

    /** Si es false, no cambia los pesos (el torneo lo apaga al evaluar). */
    private var training = true

    override fun setTraining(on: Boolean) {
        training = on
    }

    override fun onNewGame() {
        // Reiniciamos a los asesores (su historial de la partida), pero NO los pesos
        for (advisor in advisors) {
            advisor.onNewGame()
        }
    }

    override fun chooseNumber(myIndex: Int, scores: List<Int>): Int {
        scoreBefore = scores[myIndex]

        // 1. Probabilidad de cada asesor: la parte de su peso + un poco de exploración para todos
        val probabilities = calculateProbabilities()

        // 2. Sorteo: tiramos un número entre 0 y 1 y vemos en qué "trozo" cae
        val dice = Random.nextDouble()
        var accumulated = 0.0
        chosenAdvisor = advisors.size - 1
        for (i in advisors.indices) {
            accumulated += probabilities[i]
            if (dice < accumulated) {
                chosenAdvisor = i
                break
            }
        }
        chosenProbability = probabilities[chosenAdvisor]
        timesUsed[chosenAdvisor]++

        // 3. Jugamos lo que diga el asesor elegido
        return advisors[chosenAdvisor].chooseNumber(myIndex, scores)
    }

    override fun onRoundResult(myIndex: Int, choices: List<Int>, steps: List<Int>, scores: List<Int>) {
        // Todos los asesores se enteran de la ronda, para que su historial esté al día
        for (advisor in advisors) {
            advisor.onRoundResult(myIndex, choices, steps, scores)
        }

        if (!training) {
            return // Evaluando: no tocamos los pesos
        }

        // Recompensa entre 0 y 1: 0 = lo peor posible (compartir escalón y además retroceder por una casilla),
        // 1 = lo mejor posible (subir 5)
        val change = scores[myIndex] - scoreBefore
        val worst = -(Rules.collisionPenalty + Rules.squareEffect)
        val best = 5
        var reward = (change - worst).toDouble() / (best - worst)
        reward = reward.coerceIn(0.0, 1.0)

        // Actualizamos SOLO el peso del asesor que hemos seguido.
        // Dividimos entre su probabilidad para que los asesores que salen poco no salgan perjudicados.
        val estimatedReward = reward / chosenProbability
        weights[chosenAdvisor] *= exp(GAMMA * estimatedReward / advisors.size)

        // Para que los números no crezcan sin parar, dividimos todos los pesos entre el mayor
        val maxWeight = weights.max()
        for (i in weights.indices) {
            weights[i] = weights[i] / maxWeight
        }
    }

    /** Probabilidad de elegir a cada asesor: (1 - GAMMA) · peso / suma de pesos + GAMMA / número de asesores. */
    private fun calculateProbabilities(): List<Double> {
        val totalWeight = weights.sum()
        val probabilities = mutableListOf<Double>()
        for (i in advisors.indices) {
            probabilities.add((1 - GAMMA) * weights[i] / totalWeight + GAMMA / advisors.size)
        }
        return probabilities
    }

    /** Para el informe: con qué probabilidad sigue ahora a cada asesor y cuánto lo ha usado. */
    override fun summary(): String {
        val probabilities = calculateProbabilities()
        val totalUsed = maxOf(1, timesUsed.sum())
        var text = "   Asesores de $name (probabilidad actual / % de uso):"
        for (i in advisors.indices) {
            val probability = Math.round(probabilities[i] * 100)
            val used = Math.round(timesUsed[i] * 100.0 / totalUsed)
            text += "\n     ${advisors[i].name}: $probability % / $used %"
        }
        return text
    }

    /** Probabilidad actual de cada asesor (la usan los tests). */
    fun currentProbabilities(): List<Double> {
        return calculateProbabilities()
    }
}
