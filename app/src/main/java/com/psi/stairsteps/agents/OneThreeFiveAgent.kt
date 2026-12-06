package com.psi.stairsteps.agents

/** Agente que elige 3, 5 o 1 en orden. */
class OneThreeFiveAgent(name: String) : Agent(name) {

    var number: Int = 1

    override fun chooseNumber(myIndex: Int, scores: List<Int>): Int {
        number = when (number) {
            1 -> 3
            3 -> 5
            else -> 1
        }
        return number
    }
}