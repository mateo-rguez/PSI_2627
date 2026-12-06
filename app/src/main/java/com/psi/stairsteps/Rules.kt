package com.psi.stairsteps

/**
 * Reglas del juego. Están todas aquí para poder cambiarlas desde la pantalla de torneo
 * y comparar cómo juegan los agentes con distintas reglas.
 *
 * Es un "object": solo existe uno en toda la app, y cualquiera puede leerlo con Rules.stepsToWin, etc.
 */
object Rules {

    /** Escalones necesarios para ganar (en JADE: "score > 19"). */
    var stepsToWin = 20

    /** Máximo de rondas por si nadie llega nunca arriba. */
    var maxRounds = 50

    /** Escalones que bajan los jugadores que acaban en el mismo escalón. */
    var collisionPenalty = 1

    /** Si eliges el mismo número estas rondas seguidas, esa ronda no subes. */
    var repeatLimit = 3

    /** Escalones que se retrocede al activarse una casilla especial. */
    var squareEffect = 3

    /** Casillas trampa: quien termina aquí retrocede squareEffect escalones. */
    var trapSquares = listOf(8, 16)

    /** Casillas anti-líder: si alguien termina aquí, el líder retrocede squareEffect escalones. */
    var leaderSquares = listOf(6, 13)

    /** Vuelve a poner los valores de arriba. */
    fun resetToDefaults() {
        stepsToWin = 20
        maxRounds = 50
        collisionPenalty = 1
        repeatLimit = 3
        squareEffect = 3
        trapSquares = listOf(8, 16)
        leaderSquares = listOf(6, 13)
    }

    /** Texto con las reglas actuales, para mostrarlo en la consola. */
    fun describe(): String {
        return "Gana el primero en llegar a $stepsToWin escalones (máximo $maxRounds rondas)\n" +
            "- Si eliges el mismo número que otro jugador, no subes\n" +
            "- Si acabas en el mismo escalón que otro jugador, bajáis los dos $collisionPenalty\n" +
            "- Si repites número $repeatLimit rondas seguidas, esa ronda no subes\n" +
            "- Trampas (retrocedes $squareEffect): " + trapSquares.joinToString(", ") + "\n" +
            "- Anti-líder (el líder retrocede $squareEffect): " + leaderSquares.joinToString(", ")
    }
}
