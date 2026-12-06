package com.psi.stairsteps.agents

/** Agente que elige 1 */
class OneAgent(name: String) : Agent(name) {

    override fun chooseNumber(myIndex: Int, scores: List<Int>): Int {
        return 1
    }
}