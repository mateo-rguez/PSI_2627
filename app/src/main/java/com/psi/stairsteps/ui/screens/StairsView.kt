package com.psi.stairsteps.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.psi.stairsteps.core.model.PlayerId
import com.psi.stairsteps.core.session.MatchPhase
import com.psi.stairsteps.core.session.MatchSnapshot
import com.psi.stairsteps.ui.components.MiiMood
import com.psi.stairsteps.ui.components.drawMii
import com.psi.stairsteps.ui.theme.WiiColors
import com.psi.stairsteps.ui.theme.WiiFont
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin

/**
 * Escalera vista de frente y en perspectiva: los peldaños se estrechan hacia la meta.
 * Cada jugador sube por su "carril". Solo dibuja lo que dice el [MatchSnapshot].
 */
@Composable
fun StairsView(snapshot: MatchSnapshot, hopMs: Int, modifier: Modifier = Modifier) {
    val config = snapshot.state.config
    val target = config.target
    val players = config.playerIds

    // Posición animada de cada jugador (en peldaños, admite fracciones durante el salto).
    val animated = remember(players) {
        players.associateWith { Animatable(snapshot.state.positionOf(it).coerceAtMost(target).toFloat()) }
    }
    players.forEach { p ->
        val goal = snapshot.state.positionOf(p).coerceAtMost(target).toFloat()
        LaunchedEffect(p, goal) {
            val anim = animated.getValue(p)
            if (goal < anim.value) { anim.snapTo(goal); return@LaunchedEffect }
            // Un saltito por peldaño.
            while (anim.value < goal - 0.001f) {
                val next = minOf(floor(anim.value + 1.0001f), goal)
                anim.animateTo(next, tween(hopMs, easing = LinearEasing))
            }
        }
    }

    val wobbleT = rememberInfiniteTransition(label = "wobble")
    val wobble by wobbleT.animateFloat(-1f, 1f, infiniteRepeatable(tween(90), RepeatMode.Reverse), label = "w")
    val shine by wobbleT.animateFloat(0f, 1f, infiniteRepeatable(tween(1_600)), label = "s")

    val measurer = rememberTextMeasurer()
    val result = snapshot.lastResult
    val showChoices = snapshot.phase == MatchPhase.REVEAL || snapshot.phase == MatchPhase.MOVED

    Canvas(modifier) {
        val geo = StairGeometry(size.width, size.height, target)
        drawStairs(geo, measurer, shine)

        // Dibujamos primero los que están más arriba (más lejos) para que los de abajo queden delante.
        players.sortedByDescending { animated.getValue(it).value }.forEach { p ->
            val pos = animated.getValue(p).value
            val lane = p.index
            val frac = pos - floor(pos)
            val feet = geo.feet(pos, lane, config.players)
            val h = geo.avatarHeight(pos)
            val hop = (sin(frac * PI) * h * 0.35f).toFloat()

            val collided = result != null && showChoices && p in result.collided
            val mood = when {
                snapshot.phase == MatchPhase.FINISHED -> if (p in snapshot.state.winners) MiiMood.HAPPY else MiiMood.SAD
                collided -> MiiMood.SAD
                result != null && showChoices && p in result.advanced -> MiiMood.HAPPY
                else -> MiiMood.NORMAL
            }
            val shakeX = if (collided && snapshot.phase == MatchPhase.REVEAL) wobble * h * 0.05f else 0f
            val at = Offset(feet.x + shakeX, feet.y - hop)
            drawMii(at, h, WiiColors.player(p.index), p.index, mood)

            if (result != null && showChoices) {
                val choice = result.choices[p]
                if (choice != null) drawChoiceBubble(measurer, at, h, choice.steps, collided, WiiColors.player(p.index))
            }
        }
    }
}

/** Geometría de la escalera en perspectiva. */
private class StairGeometry(val width: Float, val height: Float, val levels: Int) {
    val top = height * 0.12f
    val bottomPad = height * 0.015f
    val ratio = 0.915f
    private val sum = (1 - ratio.pow(levels + 1)) / (1 - ratio)
    val b0 = (height - top - bottomPad) / sum

    fun band(k: Int): Float = b0 * ratio.pow(k)

    fun yBottom(k: Int): Float {
        var y = height - bottomPad
        for (j in 0 until k) y -= band(j)
        return y
    }

    fun yTop(k: Int): Float = yBottom(k) - band(k)

    fun halfWidth(y: Float): Float {
        val f = ((height - y) / height).coerceIn(0f, 1f)
        return width / 2f * (0.99f - 0.42f * f)
    }

    private fun feetY(k: Int): Float =
        if (k == 0) yTop(0) + band(0) * 0.62f else yTop(k) + band(k) * TREAD * 0.7f

    fun feet(pos: Float, lane: Int, lanes: Int): Offset {
        val lo = floor(pos).toInt().coerceIn(0, levels)
        val hi = ceil(pos).toInt().coerceIn(0, levels)
        val t = pos - lo
        val y = feetY(lo) + (feetY(hi) - feetY(lo)) * t
        val hw = halfWidth(y)
        val laneW = 2 * hw / lanes
        return Offset(width / 2f - hw + laneW * (lane + 0.5f), y)
    }

    fun avatarHeight(pos: Float): Float = b0 * ratio.pow(pos) * 1.35f

    companion object {
        const val TREAD = 0.32f
    }
}

private fun DrawScope.trapezoid(yTop: Float, yBottom: Float, geo: StairGeometry): Path {
    val ht = geo.halfWidth(yTop)
    val hb = geo.halfWidth(yBottom)
    val cx = size.width / 2
    return Path().apply {
        moveTo(cx - ht, yTop); lineTo(cx + ht, yTop)
        lineTo(cx + hb, yBottom); lineTo(cx - hb, yBottom); close()
    }
}

private fun DrawScope.drawStairs(geo: StairGeometry, measurer: TextMeasurer, shine: Float) {
    // Suelo
    val floorTop = geo.yTop(0)
    drawPath(
        trapezoid(floorTop, size.height, geo),
        Brush.verticalGradient(listOf(Color(0xFFE3EAEE), Color(0xFFCBD6DD)), startY = floorTop, endY = size.height),
    )
    for (k in 1..geo.levels) {
        val yt = geo.yTop(k)
        val yb = geo.yBottom(k)
        val tread = yt + geo.band(k) * StairGeometry.TREAD
        val isGoal = k == geo.levels
        // Huella (parte superior, donde se pisa)
        drawPath(
            trapezoid(yt, tread, geo),
            if (isGoal) Brush.verticalGradient(listOf(Color(0xFFFFF3B0), WiiColors.Gold), startY = yt, endY = tread)
            else Brush.verticalGradient(listOf(Color.White, Color(0xFFF3F7F9)), startY = yt, endY = tread),
        )
        // Contrahuella (frente del peldaño)
        drawPath(
            trapezoid(tread, yb, geo),
            if (isGoal) Brush.verticalGradient(listOf(Color(0xFFF7C948), Color(0xFFE0A91B)), startY = tread, endY = yb)
            else Brush.verticalGradient(listOf(Color(0xFFE6EDF1), Color(0xFFD0DAE1)), startY = tread, endY = yb),
        )
        // Borde cian del peldaño
        val hw = geo.halfWidth(tread)
        drawLine(
            if (isGoal) Color.White else WiiColors.CyanLight,
            Offset(size.width / 2 - hw, tread), Offset(size.width / 2 + hw, tread),
            strokeWidth = (geo.band(k) * 0.07f).coerceAtLeast(1.5f),
        )
        // Número del peldaño
        val label = measurer.measure(
            k.toString(),
            TextStyle(fontFamily = WiiFont, fontWeight = FontWeight.ExtraBold, fontSize = (geo.band(k) * 0.42f / density).sp,
                color = if (isGoal) Color.White else Color(0xFFA9B6BF)),
        )
        val midY = (tread + yb) / 2
        drawText(label, topLeft = Offset(size.width / 2 - geo.halfWidth(midY) + 6f, midY - label.size.height / 2f))
    }
    // Brillo que recorre la meta
    val yt = geo.yTop(geo.levels)
    val hw = geo.halfWidth(yt)
    val sx = size.width / 2 - hw + shine * 2 * hw
    drawCircle(Color.White.copy(alpha = 0.6f), geo.band(geo.levels) * 0.18f, Offset(sx, yt + geo.band(geo.levels) * 0.15f))

    drawGoalBanner(geo, measurer)
}

private fun DrawScope.drawGoalBanner(geo: StairGeometry, measurer: TextMeasurer) {
    val bannerH = geo.top * 0.62f
    val bannerW = size.width * 0.5f
    val left = (size.width - bannerW) / 2
    val topY = geo.top * 0.1f
    // Postes
    val poleColor = Color(0xFFB8C4CC)
    val yt = geo.yTop(geo.levels)
    drawLine(poleColor, Offset(left + 6f, topY), Offset(left + 6f, yt + 4f), strokeWidth = 5f)
    drawLine(poleColor, Offset(left + bannerW - 6f, topY), Offset(left + bannerW - 6f, yt + 4f), strokeWidth = 5f)
    // Pancarta
    drawRoundRect(
        Brush.verticalGradient(listOf(WiiColors.CyanLight, WiiColors.Cyan), startY = topY, endY = topY + bannerH),
        Offset(left, topY), Size(bannerW, bannerH), CornerRadius(bannerH / 2),
    )
    drawRoundRect(Color.White, Offset(left, topY), Size(bannerW, bannerH), CornerRadius(bannerH / 2), style = Stroke(4f))
    val text = measurer.measure(
        "META",
        TextStyle(fontFamily = WiiFont, fontWeight = FontWeight.ExtraBold, fontSize = (bannerH * 0.55f / density).sp, color = Color.White, letterSpacing = 3.sp),
    )
    drawText(text, topLeft = Offset(size.width / 2 - text.size.width / 2f, topY + bannerH / 2 - text.size.height / 2f))
}

private fun DrawScope.drawChoiceBubble(
    measurer: TextMeasurer, feet: Offset, avatarH: Float, number: Int, collided: Boolean, color: Color,
) {
    val r = (avatarH * 0.26f).coerceAtLeast(11f * density)
    val c = Offset(feet.x, feet.y - avatarH - r * 1.1f)
    val fill = if (collided) WiiColors.Danger else color
    // Pico del bocadillo
    val tail = Path().apply {
        moveTo(c.x - r * 0.35f, c.y + r * 0.7f); lineTo(c.x + r * 0.35f, c.y + r * 0.7f)
        lineTo(c.x, c.y + r * 1.25f); close()
    }
    drawPath(tail, fill)
    drawCircle(Brush.verticalGradient(listOf(lerp(fill, Color.White, 0.3f), fill), startY = c.y - r, endY = c.y + r), r, c)
    drawCircle(Color.White, r, c, style = Stroke(r * 0.14f))
    val t = measurer.measure(
        number.toString(),
        TextStyle(fontFamily = WiiFont, fontWeight = FontWeight.ExtraBold, fontSize = (r * 1.15f / density).sp, color = Color.White),
    )
    drawText(t, topLeft = Offset(c.x - t.size.width / 2f, c.y - t.size.height / 2f))
    if (collided) {
        val d = r * 0.75f
        drawLine(Color.White, Offset(c.x - d, c.y - d), Offset(c.x + d, c.y + d), strokeWidth = r * 0.18f)
    }
}
