package com.psi.stairsteps.agents

/** Agente que elige 1, 3 o 5 completamente al azar. */
class RandomAgent(name: String) : Agent(name) {

    override fun chooseNumber(myIndex: Int, scores: List<Int>): Int {
        return OPTIONS.random()
    }
}
