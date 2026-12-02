package com.psi.stairsteps.agents

/** Agente que elige 5. */
class FiveAgent(name: String) : Agent(name) {

    override fun chooseNumber(): Int {
        return 5
    }
}