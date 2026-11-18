package com.psi.stairsteps.core.model

/** Los tres números que se pueden elegir cada ronda. */
enum class Choice(val steps: Int) {
    ONE(1), THREE(3), FIVE(5);

    companion object {
        fun fromSteps(steps: Int): Choice =
            entries.firstOrNull { it.steps == steps }
                ?: throw IllegalArgumentException("Elección no válida: $steps")
    }
}

/** Identificador de un jugador (0..players-1). */
@JvmInline
value class PlayerId(val index: Int) {
    override fun toString(): String = "P${index + 1}"
}

/** Parámetros de la partida. */
data class GameConfig(
    val players: Int = 4,
    val target: Int = 12,
) {
    init {
        require(players >= 2) { "Hacen falta al menos 2 jugadores" }
        require(target > 0) { "El objetivo debe ser positivo" }
    }

    val playerIds: List<PlayerId> get() = (0 until players).map(::PlayerId)
}

/** Resultado de resolver una ronda. */
data class RoundResult(
    val round: Int,
    val choices: Map<PlayerId, Choice>,
    /** Jugadores que avanzaron (su número no lo repitió nadie). */
    val advanced: Set<PlayerId>,
    /** Jugadores bloqueados por coincidir con otro. */
    val collided: Set<PlayerId>,
    val positionsBefore: Map<PlayerId, Int>,
    val positionsAfter: Map<PlayerId, Int>,
    /** Jugadores que alcanzan la meta en esta ronda (pueden ser varios). */
    val winners: Set<PlayerId>,
)

/** Estado completo e inmutable de la partida. */
data class GameState(
    val config: GameConfig,
    /** Número de la próxima ronda a jugar (empieza en 1). */
    val round: Int,
    val positions: Map<PlayerId, Int>,
    val history: List<RoundResult>,
    val winners: Set<PlayerId>,
) {
    val isOver: Boolean get() = winners.isNotEmpty()

    fun positionOf(player: PlayerId): Int = positions.getValue(player)

    companion object {
        fun initial(config: GameConfig = GameConfig()): GameState = GameState(
            config = config,
            round = 1,
            positions = config.playerIds.associateWith { 0 },
            history = emptyList(),
            winners = emptySet(),
        )
    }
}

/**
 * Lo que un agente "ve" cuando tiene que decidir: el estado público de la partida
 * más su propia identidad. Todo es información pública (en este juego no hay
 * información oculta salvo la elección simultánea de la ronda actual).
 */
data class GameView(
    val me: PlayerId,
    val state: GameState,
) {
    val config: GameConfig get() = state.config
    val round: Int get() = state.round
    val myPosition: Int get() = state.positionOf(me)
    val stepsToGoal: Int get() = (config.target - myPosition).coerceAtLeast(0)
    val opponents: List<PlayerId> get() = config.playerIds.filter { it != me }
    val history: List<RoundResult> get() = state.history

    /** Historial de elecciones de un jugador concreto, de la primera ronda a la última. */
    fun choicesOf(player: PlayerId): List<Choice> = history.mapNotNull { it.choices[player] }
}
