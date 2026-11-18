package com.psi.stairsteps.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.psi.stairsteps.core.model.Choice
import com.psi.stairsteps.core.model.PlayerId
import com.psi.stairsteps.core.session.MatchPhase
import com.psi.stairsteps.ui.GameUiState
import com.psi.stairsteps.ui.PlayerUi
import com.psi.stairsteps.ui.components.MiiAvatar
import com.psi.stairsteps.ui.components.MiiMood
import com.psi.stairsteps.ui.components.PlayerTag
import com.psi.stairsteps.ui.components.WiiBackground
import com.psi.stairsteps.ui.components.WiiButton
import com.psi.stairsteps.ui.components.WiiNumberButton
import com.psi.stairsteps.ui.components.WiiPanel
import com.psi.stairsteps.ui.theme.WiiColors
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
fun GameScreen(
    ui: GameUiState,
    onChoice: (Choice) -> Unit,
    onHandoff: () -> Unit,
    onCycleSpeed: () -> Unit,
    onRematch: () -> Unit,
    onMenu: () -> Unit,
) {
    val snap = ui.snapshot
    WiiBackground {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp),
        ) {
            TopBar(ui, onMenu, onCycleSpeed)
            StairsView(
                snapshot = snap,
                hopMs = ui.speed.hopMs,
                modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 4.dp),
            )
            ChoiceCards(ui)
            Spacer(Modifier.height(8.dp))
            ControlPanel(ui, onChoice, onHandoff)
            Spacer(Modifier.height(8.dp))
        }

        // Resultados (con un pequeño retraso para ver el último salto).
        var showResults by remember(snap.state.isOver) { mutableStateOf(false) }
        LaunchedEffect(snap.phase) {
            if (snap.phase == MatchPhase.FINISHED) {
                delay(ui.speed.hopMs * 6L + 300); showResults = true
            }
        }
        AnimatedVisibility(showResults, enter = fadeIn() + scaleIn(initialScale = 0.85f), exit = fadeOut()) {
            ResultsOverlay(ui, onRematch, onMenu)
        }
    }
}

@Composable
private fun TopBar(ui: GameUiState, onMenu: () -> Unit, onCycleSpeed: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WiiButton("Menú", onMenu, height = 40.dp, textStyle = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.weight(1f))
        Box(
            Modifier
                .shadow(4.dp, RoundedCornerShape(50))
                .clip(RoundedCornerShape(50))
                .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFE6ECEF))))
                .border(2.dp, WiiColors.CyanLight, RoundedCornerShape(50))
                .padding(horizontal = 18.dp, vertical = 6.dp)
        ) {
            val round = if (ui.snapshot.phase == MatchPhase.CHOOSING) ui.snapshot.state.round
            else ui.snapshot.lastResult?.round ?: ui.snapshot.state.round
            Text("Ronda $round", style = MaterialTheme.typography.titleMedium, color = WiiColors.CyanDark)
        }
        Spacer(Modifier.weight(1f))
        WiiButton(ui.speed.label, onCycleSpeed, height = 40.dp, textStyle = MaterialTheme.typography.labelMedium)
    }
}

// ---------- Cartas con la elección de cada jugador ----------

@Composable
private fun ChoiceCards(ui: GameUiState) {
    val snap = ui.snapshot
    val revealed = snap.phase != MatchPhase.CHOOSING && snap.lastResult != null
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ui.players.forEach { p ->
            val result = snap.lastResult
            ChoiceCard(
                player = p,
                position = snap.state.positionOf(p.id).coerceAtMost(snap.state.config.target),
                decided = p.id in snap.decided,
                revealed = revealed,
                number = result?.choices?.get(p.id)?.steps,
                collided = revealed && result != null && p.id in result.collided,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ChoiceCard(
    player: PlayerUi,
    position: Int,
    decided: Boolean,
    revealed: Boolean,
    number: Int?,
    collided: Boolean,
    modifier: Modifier,
) {
    val color = WiiColors.player(player.id.index)
    val rotation by animateFloatAsState(if (revealed) 180f else 0f, tween(450), label = "flip")
    val shape = RoundedCornerShape(14.dp)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(72.dp)
                .graphicsLayer {
                    rotationY = rotation
                    cameraDistance = 14 * density
                }
                .shadow(4.dp, shape)
                .clip(shape)
                .background(
                    if (rotation <= 90f) Brush.verticalGradient(listOf(lerp(color, Color.White, 0.35f), color))
                    else Brush.verticalGradient(listOf(Color.White, if (collided) Color(0xFFFFD9DA) else Color(0xFFEFF4F7)))
                )
                .border(3.dp, if (rotation > 90f && collided) WiiColors.Danger else Color.White, shape),
            contentAlignment = Alignment.Center,
        ) {
            if (rotation <= 90f) {
                Text(
                    if (decided) "✓" else "?",
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White,
                )
            } else {
                Box(Modifier.graphicsLayer { rotationY = 180f }, contentAlignment = Alignment.Center) {
                    Text(
                        number?.toString() ?: "-",
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 40.sp),
                        color = if (collided) WiiColors.Danger else lerp(color, WiiColors.Text, 0.3f),
                    )
                    if (collided) {
                        Text("✕", style = MaterialTheme.typography.headlineMedium, color = WiiColors.Danger.copy(alpha = 0.55f))
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            player.name,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text("$position / 12", style = MaterialTheme.typography.bodySmall)
    }
}

// ---------- Panel inferior: botones o mensajes ----------

@Composable
private fun ControlPanel(ui: GameUiState, onChoice: (Choice) -> Unit, onHandoff: () -> Unit) {
    val snap = ui.snapshot
    val nameOf = { id: PlayerId -> ui.players[id.index].name }
    WiiPanel(Modifier.fillMaxWidth().height(176.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            val active = ui.activeHuman
            when {
                active != null && ui.needsHandoff -> {
                    val color = WiiColors.player(active.index)
                    Text("Pasa el móvil a", style = MaterialTheme.typography.bodyLarge, color = WiiColors.TextSoft)
                    Text(nameOf(active), style = MaterialTheme.typography.headlineMedium, color = color)
                    Spacer(Modifier.height(10.dp))
                    WiiButton("¡Estoy listo!", onHandoff, primary = true)
                }
                active != null -> {
                    val color = WiiColors.player(active.index)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PlayerTag("P${active.index + 1}", color)
                        Spacer(Modifier.width(8.dp))
                        Text("${nameOf(active)}, ¡elige!", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        Choice.entries.forEach { c ->
                            WiiNumberButton(c.steps, color, { onChoice(c) }, size = 92.dp)
                        }
                    }
                }
                snap.phase == MatchPhase.CHOOSING -> {
                    val pending = ui.players.count { it.id !in snap.decided }
                    ThinkingDots()
                    Text(
                        if (pending == 0) "¡Todos listos!" else "Esperando a que elijan... ($pending)",
                        style = MaterialTheme.typography.titleMedium,
                        color = WiiColors.TextSoft,
                    )
                }
                snap.phase == MatchPhase.REVEAL || snap.phase == MatchPhase.MOVED -> {
                    val r = snap.lastResult!!
                    if (r.collided.isEmpty()) {
                        Text("¡Nadie ha coincidido!", style = MaterialTheme.typography.headlineMedium, color = WiiColors.CyanDark)
                    } else {
                        Text("¡Coincidencia!", style = MaterialTheme.typography.headlineMedium, color = WiiColors.Danger)
                        Text(
                            r.collided.sortedBy { it.index }.joinToString(", ") { nameOf(it) } + " no avanza" +
                                (if (r.collided.size > 1) "n" else ""),
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center,
                        )
                    }
                    if (r.advanced.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            r.advanced.sortedBy { it.index }.joinToString("   ") { "${nameOf(it)} +${r.choices.getValue(it).steps}" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = WiiColors.TextSoft,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                else -> Text("¡Fin de la partida!", style = MaterialTheme.typography.headlineMedium, color = WiiColors.CyanDark)
            }
        }
    }
}

@Composable
private fun ThinkingDots() {
    val t = rememberInfiniteTransition(label = "dots")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
        repeat(3) { i ->
            val y by t.animateFloat(0f, 1f, infiniteRepeatable(tween(500, delayMillis = i * 120), RepeatMode.Reverse), label = "d$i")
            Box(
                Modifier
                    .offset(y = (-6 * y).dp)
                    .size(12.dp)
                    .clip(RoundedCornerShape(50))
                    .background(WiiColors.Players[i + 1].copy(alpha = 0.8f))
            )
        }
    }
}

// ---------- Resultados ----------

@Composable
private fun ResultsOverlay(ui: GameUiState, onRematch: () -> Unit, onMenu: () -> Unit) {
    val state = ui.snapshot.state
    val winners = state.winners.sortedBy { it.index }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.White.copy(alpha = 0.72f))
            .clickable(remember { MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center,
    ) {
        Confetti(Modifier.fillMaxSize())
        WiiPanel(Modifier.padding(24.dp).fillMaxWidth(), borderColor = WiiColors.Gold) {
            Text(
                if (winners.size == 1) "¡Gana ${ui.players[winners[0].index].name}!" else "¡Victoria compartida!",
                style = MaterialTheme.typography.headlineLarge,
                color = WiiColors.CyanDark,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            val t = rememberInfiniteTransition(label = "bounce")
            val bounce by t.animateFloat(0f, 1f, infiniteRepeatable(tween(420), RepeatMode.Reverse), label = "b")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)) {
                winners.forEach { w ->
                    MiiAvatar(
                        WiiColors.player(w.index), w.index,
                        Modifier.size(56.dp, 76.dp).offset(y = (-10 * bounce).dp),
                        mood = MiiMood.HAPPY,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("Clasificación · ${state.history.size} rondas", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(4.dp))
            ui.players.sortedByDescending { state.positionOf(it.id) }.forEach { p ->
                val color = WiiColors.player(p.id.index)
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    PlayerTag("P${p.id.index + 1}", color)
                    Spacer(Modifier.width(8.dp))
                    Text(p.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(p.typeLabel, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "${state.positionOf(p.id).coerceAtMost(state.config.target)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (p.id in state.winners) WiiColors.Gold else WiiColors.TextSoft,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                WiiButton("Menú", onMenu, Modifier.weight(1f))
                WiiButton("Revancha", onRematch, Modifier.weight(1f), primary = true)
            }
        }
    }
}

@Composable
private fun Confetti(modifier: Modifier) {
    val pieces = remember {
        val rnd = Random(7)
        List(70) { floatArrayOf(rnd.nextFloat(), rnd.nextFloat(), 0.5f + rnd.nextFloat(), rnd.nextFloat() * 360f, rnd.nextInt(4).toFloat()) }
    }
    val t = rememberInfiniteTransition(label = "confetti")
    val time by t.animateFloat(0f, 1f, infiniteRepeatable(tween(4_000, easing = androidx.compose.animation.core.LinearEasing)), label = "t")
    val colors = WiiColors.Players + WiiColors.Gold
    Canvas(modifier) {
        pieces.forEach { (x0, y0, speed, rot, c) ->
            val y = ((y0 + time * speed) % 1f) * size.height
            val x = x0 * size.width + kotlin.math.sin((time * 6.28f * speed) + rot) * 18f
            val w = 7.dp.toPx(); val h = 12.dp.toPx()
            drawContext.canvas.save()
            drawContext.transform.rotate(rot + time * 720f * speed, Offset(x, y))
            drawRect(colors[c.toInt() % colors.size], Offset(x - w / 2, y - h / 2), Size(w, h))
            drawContext.canvas.restore()
        }
    }
}
