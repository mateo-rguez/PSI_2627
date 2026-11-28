package com.psi.stairsteps.agents

/**
 * Clase base de todos los agentes (jugadores).
 *
 * En el prototipo JADE cada agente recibía mensajes ("Action", "Results#...", "GameOver#...").
 * Aquí no hacen falta mensajes: el juego llama directamente a estos métodos.
 *
 * Para crear un agente nuevo:
 *   1. Crea un archivo nuevo en esta carpeta, por ejemplo MiAgente.kt
 *   2. Escribe: class MiAgente(name: String) : Agent(name) { ... }
 *   3. Implementa chooseNumber() (y si quieres, onRoundResult para aprender de lo que pasa).
 */
abstract class Agent(val name: String) {

    /** Equivale a responder al mensaje "Action": devuelve 1, 3 o 5. */
    abstract fun chooseNumber(): Int

    /** Se llama al empezar una partida nueva. Útil para reiniciar lo que haya aprendido el agente. */
    open fun onNewGame() {
        // Por defecto no hace nada
    }

    /**
     * Se llama al acabar cada ronda (equivale al mensaje "Results#").
     *
     * @param myIndex posición de este agente en las listas (0, 1, 2 o 3)
     * @param choices número que eligió cada jugador en esta ronda
     * @param steps escalones que subió cada jugador en esta ronda
     */
    open fun onRoundResult(myIndex: Int, choices: List<Int>, steps: List<Int>) {
        // Por defecto no hace nada
    }

    companion object {
        /** Los números que se pueden elegir. */
        val OPTIONS = listOf(1, 3, 5)
    }
}
