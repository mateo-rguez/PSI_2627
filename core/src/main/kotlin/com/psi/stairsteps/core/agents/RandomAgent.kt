package com.psi.stairsteps.core.agents

import com.psi.stairsteps.core.model.Choice
import com.psi.stairsteps.core.model.GameView
import kotlin.random.Random

/** Estrategia de referencia: elige 1, 3 o 5 de forma uniforme. */
class RandomAgent(name: String, private val random: Random = Random.Default) : PlayerAgent(name) {
    override suspend fun chooseNumber(view: GameView): Choice = Choice.entries.random(random)
}
