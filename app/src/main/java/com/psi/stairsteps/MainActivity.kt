package com.psi.stairsteps

import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.psi.stairsteps.agents.RandomAgent

/**
 * Pantalla principal (equivale a la GUI de JADE): una consola de logs y unos botones.
 */
class MainActivity : AppCompatActivity() {

    // Los jugadores de la partida. Para probar otro agente, cambia uno de estos.
    private val game = Game(
        listOf(
            RandomAgent("Random1"),
            RandomAgent("Random2"),
            RandomAgent("Random3"),
            RandomAgent("Random4"),
        )
    )

    private lateinit var statusText: TextView
    private lateinit var logText: TextView
    private lateinit var logScroll: ScrollView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        statusText = findViewById(R.id.statusText)
        logText = findViewById(R.id.logText)
        logScroll = findViewById(R.id.logScroll)

        findViewById<Button>(R.id.newGameButton).setOnClickListener { newGame() }
        findViewById<Button>(R.id.playRoundButton).setOnClickListener { playOneRound() }
        findViewById<Button>(R.id.playAllButton).setOnClickListener { playUntilEnd() }

        newGame()
    }

    private fun newGame() {
        game.reset()
        log(
            "===== NUEVA PARTIDA =====\n" +
            "Jugadores: " + game.players.joinToString(", ") { it.name } + "\n" +
            "Gana el primero en llegar a $STEPS_TO_WIN escalones"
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
