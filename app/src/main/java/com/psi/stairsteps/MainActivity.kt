package com.psi.stairsteps

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.psi.stairsteps.agents.AGENT_TYPES
import com.psi.stairsteps.agents.Agent
import com.psi.stairsteps.agents.QLearningAgent
import com.psi.stairsteps.agents.createAgent

/**
 * Pantalla principal (equivale a la GUI de JADE): una consola de logs y unos botones.
 */
class MainActivity : AppCompatActivity() {

    // La partida. Se crea de nuevo cada vez que se pulsa "Nueva partida".
    private lateinit var game: Game

    private lateinit var spinners: List<Spinner>
    private lateinit var statusText: TextView
    private lateinit var logText: TextView
    private lateinit var logScroll: ScrollView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        statusText = findViewById(R.id.statusText)
        logText = findViewById(R.id.logText)
        logScroll = findViewById(R.id.logScroll)

        // Los 4 desplegables, uno por jugador, todos con la lista de tipos de agente (está en agents/AgentList.kt)
        spinners = listOf(
            findViewById(R.id.spinner1),
            findViewById(R.id.spinner2),
            findViewById(R.id.spinner3),
            findViewById(R.id.spinner4),
        )
        for (spinner in spinners) {
            spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, AGENT_TYPES)
        }

        findViewById<Button>(R.id.newGameButton).setOnClickListener { newGame() }
        findViewById<Button>(R.id.playRoundButton).setOnClickListener { playOneRound() }
        findViewById<Button>(R.id.playAllButton).setOnClickListener { playUntilEnd() }

        // Abre la pantalla del torneo
        findViewById<Button>(R.id.tournamentButton).setOnClickListener {
            startActivity(Intent(this, TournamentActivity::class.java))
        }

        newGame()
    }

    private fun newGame() {
        // Creamos los jugadores según lo elegido en cada desplegable.
        // El nombre lleva el número de jugador para distinguirlos, por ejemplo "Random-1", "Cinco-2"...
        val players = mutableListOf<Agent>()
        for (i in spinners.indices) {
            val type = spinners[i].selectedItem.toString()
            val agent = createAgent(type, type + "-" + (i + 1))
            // El agente Q-learning llega con lo aprendido en los torneos, y aquí solo juega (no aprende)
            if (agent is QLearningAgent) {
                agent.loadFromText(QTableStorage.load(this))
                agent.setTraining(false)
            }
            players.add(agent)
        }
        game = Game(players)
        game.reset()
        logText.text = "" // Limpiamos la consola: cada partida empieza con la consola vacía
        log(
            "===== NUEVA PARTIDA =====\n" +
            "Jugadores: " + game.players.joinToString(", ") { it.name } + "\n" +
            Rules.describe()
        )
        updateStatus()
    }

    private fun playOneRound() {
        if (game.isOver()) {
            log("La partida ya ha terminado. Pulsa 'Nueva partida'.")
            return
        }
        log(game.playRound())
        updateStatus()
        if (game.isOver()) {
            log(
                "===== FIN DE LA PARTIDA =====\n" +
                "Gana: " + game.winnersText() + "\n" +
                game.scoresText()
            )
        }
    }

    private fun playUntilEnd() {
        if (game.isOver()) {
            log("La partida ya ha terminado. Pulsa 'Nueva partida'.")
            return
        }
        while (!game.isOver()) {
            playOneRound()
        }
    }

    private fun updateStatus() {
        statusText.text = "Ronda ${game.round}\n" + game.scoresText()
    }

    /** Añade un mensaje a la consola, con una línea en blanco después (como logLine en la GUI de JADE). */
    private fun log(message: String) {
        logText.append("$message\n\n")
        Log.d("StairSteps", message) // También sale en el Logcat de Android Studio
        logScroll.post { logScroll.fullScroll(ScrollView.FOCUS_DOWN) }
    }
}
