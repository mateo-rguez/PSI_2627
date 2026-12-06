package com.psi.stairsteps.agents

/** Agente que elige siempre 3. */
class ThreeAgent(name: String) : Agent(name) {

    override fun chooseNumber(myIndex: Int, scores: List<Int>): Int {
        return 3
    }
}