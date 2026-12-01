package com.psi.stairsteps.agents

/** Agente que elige 1, 3 o 5 completamente al azar. */
class OneAgent(name: String) : Agent(name) {

    override fun chooseNumber(): Int {
        return 3
    }
}