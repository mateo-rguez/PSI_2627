package com.psi.stairsteps.agents

/** Agente que elige 1, 3 o 5 completamente al azar. */
class OneAgent(name: String) : Agent(name) {

    val number: Int = 1

    override fun chooseNumber(): Int {
        number = when (number) {
            1 -> 3
            3 -> 5
            else -> 1
        }
        return number
    }
}