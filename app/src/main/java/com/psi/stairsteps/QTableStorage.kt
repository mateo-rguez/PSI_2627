package com.psi.stairsteps

import android.content.Context
import java.io.File

/**
 * Guarda en el móvil lo que ha aprendido el agente Q-learning (su tabla Q, convertida en texto),
 * para que un agente entrenado en el torneo se pueda usar después en cualquier partida.
 *
 * El archivo está en la carpeta privada de la app; se borra al desinstalarla.
 */
object QTableStorage {

    private const val FILE_NAME = "qtable.txt"

    /** Guarda el texto de la tabla (ver QLearningAgent.tableToText()). */
    fun save(context: Context, text: String) {
        File(context.filesDir, FILE_NAME).writeText(text)
    }

    /** Devuelve el texto guardado, o "" si todavía no hay nada guardado. */
    fun load(context: Context): String {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) {
            return ""
        }
        return file.readText()
    }

    /** Borra lo aprendido. */
    fun delete(context: Context) {
        File(context.filesDir, FILE_NAME).delete()
    }
}
