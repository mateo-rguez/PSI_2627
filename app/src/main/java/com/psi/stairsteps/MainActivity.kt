package com.psi.stairsteps

import android.os.Bundle
import android.util.Log
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.psi.stairsteps.agents.Agent
import com.psi.stairsteps.agents.FiveAgent
import com.psi.stairsteps.agents.OneAgent
import com.psi.stairsteps.agents.OneThreeFiveAgent
import com.psi.stairsteps.agents.RandomAgent
import com.psi.stairsteps.agents.ThreeAgent

/**
 * Pantalla principal (equivale a la GUI de JADE): una consola de logs y unos botones.
 */
class MainActivity : AppCompatActivity() {

    // Tipos de agente que salen en los desplegables.
    // Para añadir uno nuevo: ponlo aquí y también en createAgent().
    private val agentTypes = listOf("Random", "Uno", "Tres", "Cinco", "UnoTresCinco")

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

        // Los 4 desplegables, uno por jugador, todos con la lista de tipos de agente
        spinners = listOf(
            findViewById(R.id.spinner1),
            findViewById(R.id.spinner2),
            findViewById(R.id.spinner3),
            findViewById(R.id.spinner4),
        )
        for (spinner in spinners) {
            spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, agentTypes)
        }

        findViewById<Button>(R.id.newGameButton).setOnClickListener { newGame() }
        findViewById<Button>(R.id.playRoundButton).setOnClickListener { playOneRound() }
        findViewById<Button>(R.id.playAllButton).setOnClickListener { playUntilEnd() }

        newGame()
    }

    /** Crea un agente a partir del tipo elegido en el desplegable. */
    private fun createAgent(type: String, name: String): Agent {
        return when (type) {
            "Uno" -> OneAgent(name)
            "Tres" -> ThreeAgent(name)
            "Cinco" -> FiveAgent(name)
            "UnoTresCinco" -> OneThreeFiveAgent(name)
            else -> RandomAgent(name)
        }
    }

    private fun newGame() {
        // Creamos los jugadores según lo elegido en cada desplegable.
        // El nombre lleva el número de jugador para distinguirlos, por ejemplo "Random1", "Cinco2"...
        val players = mutableListOf<Agent>()
        for (i in spinners.indices) {
            val type = spinners[i].selectedItem.toString()
            players.add(createAgent(type, type + (i + 1)))
        }
        game = Game(players)
        game.reset()
        log(
            "===== NUEVA PARTIDA =====\n" +
            "Jugadores: " + game.players.joinToString(", ") { it.name } + "\n" +
            "Gana el primero en llegar a $STEPS_TO_WIN escalones\n" +
            "- Si coincides con otro jugador, bajas $COLLISION_PENALTY\n" +
            "- Si repites número $REPEAT_LIMIT rondas seguidas, esa ronda no subes\n" +
            "- Trampas (retrocedes $SQUARE_EFFECT): " + TRAP_SQUARES.joinToString(", ") + "\n" +
            "- Anti-líder (el líder retrocede $SQUARE_EFFECT): " + LEADER_SQUARES.joinToString(", ")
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
