package com.psi.stairsteps.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.psi.stairsteps.core.agents.AgentCatalog
import com.psi.stairsteps.core.agents.HumanAgent
import com.psi.stairsteps.core.agents.PlayerAgent
import com.psi.stairsteps.core.model.Choice
import com.psi.stairsteps.core.model.PlayerId
import com.psi.stairsteps.core.session.Match
import com.psi.stairsteps.core.session.MatchPhase
import com.psi.stairsteps.core.session.MatchSnapshot
import com.psi.stairsteps.core.session.Pacing
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Pantallas de la app. */
enum class Screen { TITLE, SETUP, GAME }

/** Configuración de un asiento. `agentTypeId == null` significa jugador humano. */
data class SlotConfig(val name: String, val agentTypeId: String?) {
    val isHuman: Boolean get() = agentTypeId == null
}

/** Velocidades de juego: pausas entre fases, "tiempo de pensar" de los bots y animación. */
enum class Speed(val label: String, val pacing: Pacing, val thinkMs: LongRange, val hopMs: Int) {
    NORMAL("Normal", Pacing(revealMs = 1_700, moveMs = 1_900), 400L..1_400L, 170),
    FAST("Rápida", Pacing(revealMs = 900, moveMs = 1_000), 100L..400L, 110),
    TURBO("Turbo", Pacing(revealMs = 300, moveMs = 420), 0L..0L, 60),
}

data class PlayerUi(val id: PlayerId, val name: String, val isHuman: Boolean, val typeLabel: String)

data class GameUiState(
    val players: List<PlayerUi>,
    val snapshot: MatchSnapshot,
    /** Humano al que le toca elegir ahora (null si no hay ninguno esperando). */
    val activeHuman: PlayerId?,
    /** Con varios humanos, hay que "pasar el móvil" antes de mostrar los botones. */
    val needsHandoff: Boolean,
    val speed: Speed,
)

/**
 * Único punto de contacto entre la UI y el módulo :core. Crea los agentes según la
 * configuración, arranca la [Match] y traduce sus flujos a estado de UI.
 * Aquí NO hay reglas del juego.
 */
class GameViewModel : ViewModel() {

    private val _screen = MutableStateFlow(Screen.TITLE)
    val screen: StateFlow<Screen> = _screen.asStateFlow()

    private val _slots = MutableStateFlow(
        listOf(
            SlotConfig("Tú", null),
            SlotConfig("Bot Ana", "random"),
            SlotConfig("Bot Leo", "random"),
            SlotConfig("Bot Sara", "random"),
        )
    )
    val slots: StateFlow<List<SlotConfig>> = _slots.asStateFlow()

    private val _speed = MutableStateFlow(Speed.NORMAL)
    val speed: StateFlow<Speed> = _speed.asStateFlow()

    private val _game = MutableStateFlow<GameUiState?>(null)
    val game: StateFlow<GameUiState?> = _game.asStateFlow()

    private var match: Match? = null
    private var matchJob: Job? = null
    /** Humano que ya ha confirmado que tiene el móvil en esta ronda. */
    private val handedTo = MutableStateFlow<Pair<Int, PlayerId>?>(null)

    /** Opciones de tipo de jugador: null = humano, después los del catálogo. */
    val typeOptions: List<String?> = listOf<String?>(null) + AgentCatalog.types.map { it.id }

    fun typeLabel(typeId: String?): String =
        if (typeId == null) "Humano" else AgentCatalog.byId(typeId).displayName

    fun typeDescription(typeId: String?): String =
        if (typeId == null) "Juegas tú pulsando 1, 3 o 5." else AgentCatalog.byId(typeId).description

    // ---- Navegación / configuración ----

    fun goTo(screen: Screen) {
        if (screen != Screen.GAME) stopMatch()
        _screen.value = screen
    }

    fun renameSlot(index: Int, name: String) = _slots.update { list ->
        list.toMutableList().also { it[index] = it[index].copy(name = name.take(12)) }
    }

    fun cycleSlotType(index: Int, delta: Int) = _slots.update { list ->
        val current = typeOptions.indexOf(list[index].agentTypeId)
        val next = typeOptions[Math.floorMod(current + delta, typeOptions.size)]
        list.toMutableList().also { it[index] = it[index].copy(agentTypeId = next) }
    }

    fun cycleSpeed() {
        val next = Speed.entries[(_speed.value.ordinal + 1) % Speed.entries.size]
        _speed.value = next
        match?.let { m ->
            m.pacing = next.pacing
            m.players.filterNot { it.isInteractive }.forEach { it.thinkTimeMs = next.thinkMs }
        }
    }

    // ---- Partida ----

    fun startMatch() {
        stopMatch()
        val speed = _speed.value
        val config = _slots.value
        val agents: List<PlayerAgent> = config.mapIndexed { i, slot ->
            val agentName = "P${i + 1}-${slot.name.ifBlank { "Jugador" }}"
            if (slot.isHuman) {
                HumanAgent(agentName)
            } else {
                AgentCatalog.byId(slot.agentTypeId!!).factory(agentName).apply { thinkTimeMs = speed.thinkMs }
            }
        }
        val players = config.mapIndexed { i, slot ->
            PlayerUi(PlayerId(i), slot.name.ifBlank { "P${i + 1}" }, slot.isHuman, typeLabel(slot.agentTypeId))
        }
        val humans = agents.withIndex().filter { it.value is HumanAgent }
        val multipleHumans = humans.size > 1

        val newMatch = Match(agents, viewModelScope, pacing = speed.pacing)
        match = newMatch
        handedTo.value = null

        val waitingFlows = humans.map { (i, agent) ->
            (agent as HumanAgent).awaitingInput.map { waiting -> i to waiting }
        }
        val waitingSet = if (waitingFlows.isEmpty()) {
            MutableStateFlow(emptySet<Int>())
        } else {
            combine(waitingFlows) { arr -> arr.filter { it.second }.map { it.first }.toSet() }
        }

        matchJob = viewModelScope.launch {
            combine(newMatch.snapshot, waitingSet, handedTo, _speed) { snap, waiting, handed, spd ->
                val active = if (snap.phase == MatchPhase.CHOOSING) {
                    waiting.sorted().map(::PlayerId).firstOrNull { it !in snap.decided }
                } else null
                val handoff = multipleHumans && active != null && handed != (snap.state.round to active)
                GameUiState(players, snap, active, handoff, spd)
            }.collect { _game.value = it }
        }
        newMatch.start()
        _screen.value = Screen.GAME
    }

    /** El humano activo confirma que tiene el móvil (modo varios humanos). */
    fun confirmHandoff() {
        val state = _game.value ?: return
        val active = state.activeHuman ?: return
        handedTo.value = state.snapshot.state.round to active
    }

    fun submitChoice(choice: Choice) {
        val state = _game.value ?: return
        val active = state.activeHuman ?: return
        if (state.needsHandoff) return
        (match?.agentOf(active) as? HumanAgent)?.submit(choice)
    }

    fun stopMatch() {
        matchJob?.cancel()
        matchJob = null
        match?.stop()
        match = null
        _game.value = null
    }

    override fun onCleared() {
        stopMatch()
    }
}
