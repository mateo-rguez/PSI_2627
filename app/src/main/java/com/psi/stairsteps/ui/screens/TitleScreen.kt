package com.psi.stairsteps.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.psi.stairsteps.ui.components.BlinkingText
import com.psi.stairsteps.ui.components.WiiBackground
import com.psi.stairsteps.ui.components.WiiClockBar
import com.psi.stairsteps.ui.components.drawMii
import com.psi.stairsteps.ui.theme.WiiColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun TitleScreen(onStart: () -> Unit) {
    WiiBackground(
        Modifier.clickable(remember { MutableInteractionSource() }, indication = null, onClick = onStart)
    ) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.statusBarsPadding().height(56.dp))
            Text(
                "Stair",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 64.sp,
                    shadow = Shadow(WiiColors.CyanDark.copy(alpha = 0.35f), Offset(0f, 6f), 8f),
                ),
                color = WiiColors.Cyan,
            )
            Text(
                "Steps",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 64.sp,
                    shadow = Shadow(Color(0x55000000), Offset(0f, 6f), 8f),
                ),
                color = WiiColors.Text,
                modifier = Modifier.padding(top = 0.dp),
            )
            Text(
                "Elige 1, 3 o 5... ¡pero no coincidas!",
                style = MaterialTheme.typography.bodyLarge,
                color = WiiColors.TextSoft,
                textAlign = TextAlign.Center,
            )
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                TitleStairs(Modifier.size(300.dp, 240.dp))
            }
            BlinkingText("Toca la pantalla para empezar")
            Spacer(Modifier.height(28.dp))
            WiiClockBar()
        }
    }
}

/** Pequeña escalera decorativa con cuatro Mii subiendo. */
@Composable
private fun TitleStairs(modifier: Modifier) {
    val t = rememberInfiniteTransition(label = "title")
    val phase by t.animateFloat(0f, 1f, infiniteRepeatable(tween(2_400)), label = "p")
    Canvas(modifier) {
        val steps = 6
        val w = size.width / (steps + 1)
        val h = size.height * 0.75f / steps
        for (i in 0 until steps) {
            val top = size.height - (i + 1) * h
            drawRoundRect(
                Brush.verticalGradient(listOf(Color.White, Color(0xFFDDE5EA)), startY = top, endY = size.height),
                topLeft = Offset((i + 1) * w, top),
                size = Size(size.width - (i + 1) * w, (i + 1) * h),
                cornerRadius = CornerRadius(10f),
            )
            drawRect(WiiColors.CyanLight, Offset((i + 1) * w, top), Size(w, 4.dp.toPx()))
        }
        WiiColors.Players.forEachIndexed { idx, color ->
            val p = (phase + idx * 0.25f) % 1f
            val pos = p * steps
            val step = pos.toInt()
            val hop = abs(sin((pos - step) * PI)).toFloat()
            val x = (step + 1.5f) * w
            val y = size.height - (step + 1) * h - hop * h * 0.7f
            drawMii(Offset(x, y), h * 1.6f, color, idx, alpha = if (p > 0.92f) (1 - p) / 0.08f else 1f)
        }
    }
}
