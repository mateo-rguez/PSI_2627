package com.psi.stairsteps

import com.psi.stairsteps.agents.Agent

/**
 * Torneo: juega numGames partidas seguidas con los mismos agentes y devuelve un informe con estadísticas.
 *
 * Los agentes son LOS MISMOS objetos en todas las partidas: así los que aprenden (como EXP3 o QLearning)
 * conservan lo aprendido de una partida a la siguiente.
 *
 * Si trainingGames > 0, primero se juegan esas partidas para que los agentes aprendan (no cuentan
 * para las estadísticas) y después se apaga el aprendizaje y se juegan las numGames de evaluación.
 * Así se mide lo aprendido de forma justa. Con trainingGames = 0 aprenden durante todo el torneo.
 */
fun playTournament(players: List<Agent>, numGames: Int, trainingGames: Int = 0): String {
    val game = Game(players)

    // Fase de entrenamiento: solo jugar y aprender
    if (trainingGames > 0) {
        for (player in players) {
            player.setTraining(true)
        }
        for (gameNumber in 1..trainingGames) {
            game.reset()
            while (!game.isOver()) {
                game.playRound()
            }
        }
        // Fase de evaluación: sin aprender
        for (player in players) {
            player.setTraining(false)
        }
    }

    // Contadores por jugador
    val wins = MutableList(players.size) { 0 }        // partidas ganadas en solitario
    val ties = MutableList(players.size) { 0 }        // partidas en las que empató en cabeza
    val totalSteps = MutableList(players.size) { 0 }  // suma de escalones al final de cada partida
    val totalNumberMatches = MutableList(players.size) { 0 }
    val totalCollisions = MutableList(players.size) { 0 }
    val totalTraps = MutableList(players.size) { 0 }
    val totalLeaderHits = MutableList(players.size) { 0 }
    var totalRounds = 0
    var gamesWithoutGoal = 0 // partidas que acabaron por llegar al máximo de rondas

    for (gameNumber in 1..numGames) {
        game.reset()
        while (!game.isOver()) {
            game.playRound()
        }

        // Quién ha ganado esta partida
        val best = game.scores.max()
        val numberOfWinners = game.scores.count { it == best }
        for (i in players.indices) {
            if (game.scores[i] == best) {
                if (numberOfWinners == 1) {
                    wins[i]++
                } else {
                    ties[i]++
                }
            }
            totalSteps[i] += game.scores[i]
            totalNumberMatches[i] += game.numberMatches[i]
            totalCollisions[i] += game.collisions[i]
            totalTraps[i] += game.trapsFallen[i]
            totalLeaderHits[i] += game.leaderHits[i]
        }
        totalRounds += game.round
        if (best < Rules.stepsToWin) {
            gamesWithoutGoal++
        }
    }

    // Informe
    var text = "===== RESULTADOS DEL TORNEO ($numGames partidas) =====\n"
    if (trainingGames > 0) {
        text += "(Antes se jugaron $trainingGames partidas de entrenamiento, que no cuentan aquí;\n" +
            " durante estas $numGames partidas los agentes no aprenden.)\n"
    }
    text += "Rondas por partida (media): ${oneDecimal(totalRounds.toDouble() / numGames)}\n"
    text += "Partidas que acabaron sin que nadie llegara a la meta: $gamesWithoutGoal\n"
    for (i in players.indices) {
        text += "\n${players[i].name}\n"
        text += "   Victorias: ${wins[i]} (${oneDecimal(wins[i] * 100.0 / numGames)} %)" +
            "   Empates: ${ties[i]} (${oneDecimal(ties[i] * 100.0 / numGames)} %)\n"
        text += "   Escalones al final (media): ${oneDecimal(totalSteps[i].toDouble() / numGames)}\n"
        text += "   Por partida (media): números repetidos con otro ${oneDecimal(totalNumberMatches[i].toDouble() / numGames)}" +
            ", escalón compartido ${oneDecimal(totalCollisions[i].toDouble() / numGames)}" +
            ", trampas ${oneDecimal(totalTraps[i].toDouble() / numGames)}" +
            ", golpes anti-líder ${oneDecimal(totalLeaderHits[i].toDouble() / numGames)}\n"
        val summary = players[i].summary()
        if (summary.isNotEmpty()) {
            text += summary + "\n"
        }
    }
    return text
}

/** Redondea a un decimal para que el informe se lea bien: 12.3456 -> "12.3". */
private fun oneDecimal(value: Double): String {
    return String.format(java.util.Locale.US, "%.1f", value)
}
