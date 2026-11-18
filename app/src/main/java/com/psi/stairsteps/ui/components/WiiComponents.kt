package com.psi.stairsteps.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.psi.stairsteps.ui.theme.WiiColors
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Fondo blanco con las rayas horizontales finas del menú de Wii. */
@Composable
fun WiiBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color.White, WiiColors.Background, Color(0xFFE9EFF3))))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val gap = 5.dp.toPx()
            var y = 0f
            while (y < size.height) {
                drawRect(WiiColors.Stripe.copy(alpha = 0.55f), Offset(0f, y), Size(size.width, gap / 2))
                y += gap
            }
        }
        content()
    }
}

/** Escala al pulsar, con un pequeño rebote. */
@Composable
private fun pressScale(interaction: MutableInteractionSource): Float {
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.4f, stiffness = 600f),
        label = "press",
    )
    return scale
}

/**
 * Botón en forma de píldora, blanco brillante con borde cian (como los del menú Wii).
 * `primary = true` lo pinta en cian.
 */
@Composable
fun WiiButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    enabled: Boolean = true,
    height: Dp = 56.dp,
    textStyle: TextStyle = MaterialTheme.typography.labelLarge,
) {
    val interaction = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    val shape = RoundedCornerShape(50)
    val fill = if (primary) {
        Brush.verticalGradient(listOf(WiiColors.CyanLight, WiiColors.Cyan, WiiColors.CyanDark))
    } else {
        Brush.verticalGradient(listOf(Color.White, Color(0xFFF2F5F7), Color(0xFFDDE4E9)))
    }
    Box(
        modifier
            .scale(pressScale(interaction))
            .alpha(if (enabled) 1f else 0.45f)
            .height(height)
            .shadow(6.dp, shape, ambientColor = WiiColors.Cyan, spotColor = WiiColors.CyanDark)
            .clip(shape)
            .background(fill)
            .border(3.dp, if (primary) Color.White.copy(alpha = 0.7f) else WiiColors.CyanLight, shape)
            .clickable(interaction, indication = null, enabled = enabled) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Gloss(shape)
        Text(text, style = textStyle, color = if (primary) Color.White else WiiColors.Text, textAlign = TextAlign.Center)
    }
}

/** Brillo superior típico de los botones "Aqua/Wii". */
@Composable
private fun BoxScope.Gloss(shape: Shape) {
    Box(
        Modifier
            .matchParentSize()
            .padding(start = 6.dp, end = 6.dp, top = 3.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    0f to Color.White.copy(alpha = 0.55f),
                    0.45f to Color.White.copy(alpha = 0.08f),
                    0.46f to Color.Transparent,
                )
            )
    )
}

/** Botón redondo grande para elegir 1, 3 o 5. */
@Composable
fun WiiNumberButton(
    number: Int,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 88.dp,
) {
    val interaction = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    Box(
        modifier
            .scale(pressScale(interaction))
            .size(size)
            .shadow(10.dp, CircleShape, spotColor = accent)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFEFF3F6), Color(0xFFD5DDE3))))
            .border(5.dp, Brush.verticalGradient(listOf(lerp(accent, Color.White, 0.4f), accent)), CircleShape)
            .clickable(interaction, indication = null) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Gloss(CircleShape)
        Text(
            number.toString(),
            style = MaterialTheme.typography.displayLarge.copy(fontSize = (size.value * 0.5f).sp),
            color = lerp(accent, WiiColors.Text, 0.25f),
        )
    }
}

/** Panel blanco redondeado con borde suave. */
@Composable
fun WiiPanel(
    modifier: Modifier = Modifier,
    borderColor: Color = WiiColors.PanelEdge,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier
            .shadow(8.dp, shape, ambientColor = Color(0x5534BEED), spotColor = Color(0x5534BEED))
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFF8FAFB))))
            .border(2.dp, borderColor, shape)
            .padding(contentPadding),
        content = content,
    )
}

/** Etiqueta tipo "píldora" con color de jugador. */
@Composable
fun PlayerTag(text: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(Brush.verticalGradient(listOf(lerp(color, Color.White, 0.25f), color)))
            .padding(horizontal = 10.dp, vertical = 2.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = Color.White)
    }
}

/** Texto que parpadea suavemente ("Pulsa A"). */
@Composable
fun BlinkingText(text: String, modifier: Modifier = Modifier, style: TextStyle = MaterialTheme.typography.titleLarge) {
    val t = rememberInfiniteTransition(label = "blink")
    val a by t.animateFloat(1f, 0.25f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "a")
    Text(text, modifier.alpha(a), style = style, color = WiiColors.TextSoft)
}

/** Barra inferior con reloj, como la del menú principal de Wii. */
@Composable
fun WiiClockBar(modifier: Modifier = Modifier) {
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date(); delay(1_000)
        }
    }
    val time = remember(now) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(now) }
    val date = remember(now) { SimpleDateFormat("EEE d/M", Locale.forLanguageTag("es")).format(now) }
    Box(
        modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color(0xFFEDF1F3), WiiColors.Footer)))
            .navigationBarsPadding()
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.fillMaxWidth().height(2.dp).align(Alignment.TopCenter).background(WiiColors.CyanLight))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(time, style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Medium), color = WiiColors.TextSoft)
            Text(date, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun SpacedRow(
    modifier: Modifier = Modifier,
    spacing: Dp = 12.dp,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) = Row(modifier, horizontalArrangement = Arrangement.spacedBy(spacing, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically, content = content)
