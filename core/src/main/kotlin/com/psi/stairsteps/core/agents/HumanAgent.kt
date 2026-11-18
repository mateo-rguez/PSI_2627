package com.psi.stairsteps.core.agents

import com.psi.stairsteps.core.model.Choice
import com.psi.stairsteps.core.model.GameView
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Jugador controlado por una persona. El núcleo no sabe nada de la interfaz:
 * la UI observa [awaitingInput] y llama a [submit] cuando el usuario pulsa un botón.
 */
class HumanAgent(name: String) : PlayerAgent(name) {

    override val isInteractive: Boolean = true

    private val pending = MutableStateFlow<CompletableDeferred<Choice>?>(null)
    private val _awaitingInput = MutableStateFlow(false)
    val awaitingInput: StateFlow<Boolean> = _awaitingInput.asStateFlow()

    override suspend fun chooseNumber(view: GameView): Choice {
        val deferred = CompletableDeferred<Choice>()
        pending.value = deferred
        _awaitingInput.value = true
        try {
            return deferred.await()
        } finally {
            _awaitingInput.value = false
            pending.value = null
        }
    }

    /** Devuelve `false` si no se estaba esperando ninguna elección. */
    fun submit(choice: Choice): Boolean = pending.value?.complete(choice) ?: false
}
