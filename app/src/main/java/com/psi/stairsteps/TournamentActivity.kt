package com.psi.stairsteps

import android.os.Bundle
import android.util.Log
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.psi.stairsteps.agents.AGENT_TYPES
import com.psi.stairsteps.agents.Agent
import com.psi.stairsteps.agents.QLearningAgent
import com.psi.stairsteps.agents.createAgent

/**
 * Pantalla del torneo: eliges 4 agentes, el número de partidas y las reglas,
 * y al pulsar "Jugar torneo" se juegan todas las partidas y se muestran las estadísticas.
 */
class TournamentActivity : AppCompatActivity() {

    /** Máximo de partidas por torneo, para que el móvil no se quede colgado. */
    private val MAX_GAMES = 10000

    private lateinit var spinners: List<Spinner>
    private lateinit var numGamesInput: EditText
    private lateinit var trainingGamesInput: EditText
    private lateinit var stepsToWinInput: EditText
    private lateinit var maxRoundsInput: EditText
    private lateinit var collisionPenaltyInput: EditText
    private lateinit var repeatLimitInput: EditText
    private lateinit var squareEffectInput: EditText
    private lateinit var trapSquaresInput: EditText
    private lateinit var leaderSquaresInput: EditText
    private lateinit var resultsText: TextView
    private lateinit var pageScroll: ScrollView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tournament)

        spinners = listOf(
            findViewById(R.id.spinner1),
            findViewById(R.id.spinner2),
            findViewById(R.id.spinner3),
            findViewById(R.id.spinner4),
        )
        for (spinner in spinners) {
            spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, AGENT_TYPES)
        }

        numGamesInput = findViewById(R.id.numGamesInput)
        trainingGamesInput = findViewById(R.id.trainingGamesInput)
        stepsToWinInput = findViewById(R.id.stepsToWinInput)
        maxRoundsInput = findViewById(R.id.maxRoundsInput)
        collisionPenaltyInput = findViewById(R.id.collisionPenaltyInput)
        repeatLimitInput = findViewById(R.id.repeatLimitInput)
        squareEffectInput = findViewById(R.id.squareEffectInput)
        trapSquaresInput = findViewById(R.id.trapSquaresInput)
        leaderSquaresInput = findViewById(R.id.leaderSquaresInput)
        resultsText = findViewById(R.id.resultsText)
        pageScroll = findViewById(R.id.pageScroll)

        numGamesInput.setText("1000")
        trainingGamesInput.setText("0")
        showRules()

        findViewById<Button>(R.id.playTournamentButton).setOnClickListener { playTournamentClicked() }
        findViewById<Button>(R.id.resetRulesButton).setOnClickListener {
            Rules.resetToDefaults()
            showRules()
        }
        findViewById<Button>(R.id.forgetButton).setOnClickListener {
            QTableStorage.delete(this)
            showResults("Se ha borrado lo aprendido por el agente QLearning: la próxima vez empezará de cero.")
        }
    }

    /** Rellena los campos con las reglas actuales. */
    private fun showRules() {
        stepsToWinInput.setText(Rules.stepsToWin.toString())
        maxRoundsInput.setText(Rules.maxRounds.toString())
        collisionPenaltyInput.setText(Rules.collisionPenalty.toString())
        repeatLimitInput.setText(Rules.repeatLimit.toString())
        squareEffectInput.setText(Rules.squareEffect.toString())
        trapSquaresInput.setText(Rules.trapSquares.joinToString(","))
        leaderSquaresInput.setText(Rules.leaderSquares.joinToString(","))
    }

    private fun playTournamentClicked() {
        // 1. Leemos los números. toIntOrNull() devuelve null si el texto no es un número.
        val numGames = numGamesInput.text.toString().toIntOrNull()
        val trainingGames = trainingGamesInput.text.toString().toIntOrNull()
        val stepsToWin = stepsToWinInput.text.toString().toIntOrNull()
        val maxRounds = maxRoundsInput.text.toString().toIntOrNull()
        val collisionPenalty = collisionPenaltyInput.text.toString().toIntOrNull()
        val repeatLimit = repeatLimitInput.text.toString().toIntOrNull()
        val squareEffect = squareEffectInput.text.toString().toIntOrNull()

        if (numGames == null || numGames < 1 || numGames > MAX_GAMES) {
            showResults("El número de partidas tiene que estar entre 1 y $MAX_GAMES.")
            return
        }
        if (trainingGames == null || trainingGames < 0 || trainingGames > MAX_GAMES) {
            showResults("Las partidas de entrenamiento tienen que estar entre 0 y $MAX_GAMES.")
            return
        }
        if (stepsToWin == null || stepsToWin < 1 || maxRounds == null || maxRounds < 1 ||
            collisionPenalty == null || repeatLimit == null || repeatLimit < 1 || squareEffect == null
        ) {
            showResults("Revisa las reglas: tienen que ser números enteros (escalones, rondas y repeticiones, como mínimo 1).")
            return
        }

        // 2. Guardamos las reglas (así también se usan en la pantalla de partida normal)
        Rules.stepsToWin = stepsToWin
        Rules.maxRounds = maxRounds
        Rules.collisionPenalty = collisionPenalty
        Rules.repeatLimit = repeatLimit
        Rules.squareEffect = squareEffect
        Rules.trapSquares = readSquares(trapSquaresInput)
        Rules.leaderSquares = readSquares(leaderSquaresInput)
        showRules()

        // 3. Creamos los jugadores. Son los mismos en todas las partidas, para que los que aprenden lo hagan.
        val players = mutableListOf<Agent>()
        for (i in spinners.indices) {
            val type = spinners[i].selectedItem.toString()
            val agent = createAgent(type, type + "-" + (i + 1))
            // Los agentes Q-learning empiezan con lo que se aprendió en torneos anteriores
            if (agent is QLearningAgent) {
                agent.loadFromText(QTableStorage.load(this))
            }
            players.add(agent)
        }

        // 4. Jugamos
        val startTime = System.currentTimeMillis()
        val report = playTournament(players, numGames, trainingGames)
        val seconds = (System.currentTimeMillis() - startTime) / 1000.0

        // 5. Guardamos lo aprendido por el primer agente Q-learning de la mesa (si hay alguno)
        var savedText = ""
        for (player in players) {
            if (player is QLearningAgent) {
                QTableStorage.save(this, player.tableToText())
                savedText = "\nSe ha guardado lo aprendido por ${player.name} " +
                    "(${player.gamesTrained} partidas entrenadas en total)."
                break
            }
        }

        showResults(
            "Jugadores: " + players.joinToString(", ") { it.name } + "\n" +
            Rules.describe() + "\n\n" +
            report + savedText + "\n" +
            "(Tiempo: $seconds s)"
        )
    }

    /** Convierte un texto como "8, 16" en la lista [8, 16]. Lo que no sea un número se ignora. */
    private fun readSquares(input: EditText): List<Int> {
        val squares = mutableListOf<Int>()
        for (part in input.text.toString().split(",")) {
            val number = part.trim().toIntOrNull()
            if (number != null) {
                squares.add(number)
            }
        }
        return squares
    }

    /** Muestra el texto en la consola de resultados y baja hasta ella. */
    private fun showResults(message: String) {
        resultsText.text = message
        Log.d("StairSteps", message) // También sale en el Logcat de Android Studio
        pageScroll.post { pageScroll.smoothScrollTo(0, resultsText.top) }
    }
}
