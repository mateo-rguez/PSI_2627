package com.psi.stairsteps.agents

/** Agente que elige 1, 3. */
class ThreeAgent(name: String) : Agent(name) {

    override fun chooseNumber(): Int {
        return 3
    }
}