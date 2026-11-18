package com.psi.stairsteps.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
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
import com.psi.stairsteps.ui.theme.WiiColors

enum class MiiMood { NORMAL, HAPPY, SAD }

private val HairColors = listOf(
    Color(0xFF3B2A20), Color(0xFF6B3E1F), Color(0xFF1E1E24), Color(0xFFB0702E),
)

/** Avatar sencillo inspirado en los Mii, dibujado con Canvas. */
@Composable
fun MiiAvatar(
    color: Color,
    seed: Int,
    modifier: Modifier = Modifier,
    mood: MiiMood = MiiMood.NORMAL,
) {
    Canvas(modifier) {
        drawMii(
            feet = Offset(size.width / 2, size.height),
            height = size.height,
            color = color,
            seed = seed,
            mood = mood,
        )
    }
}

/**
 * Dibuja un Mii con los pies en [feet] y altura total [height].
 * El cuerpo lleva el color del jugador (como la camiseta de los Mii).
 */
fun DrawScope.drawMii(
    feet: Offset,
    height: Float,
    color: Color,
    seed: Int,
    mood: MiiMood = MiiMood.NORMAL,
    alpha: Float = 1f,
) {
    val unit = height / 10f
    val headR = unit * 2.6f
    val headC = Offset(feet.x, feet.y - unit * 10f + headR)
    val bodyW = unit * 4.4f
    val bodyTop = headC.y + headR * 0.75f
    val bodyH = feet.y - bodyTop - unit * 0.9f

    // Sombra en el suelo
    drawOval(
        color = Color.Black.copy(alpha = 0.12f * alpha),
        topLeft = Offset(feet.x - bodyW * 0.6f, feet.y - unit * 0.6f),
        size = Size(bodyW * 1.2f, unit * 1.0f),
    )
    // Piernas
    val legW = unit * 1.1f
    val legColor = lerp(Color(0xFF5A6470), color, 0.15f).copy(alpha = alpha)
    drawRoundRect(legColor, Offset(feet.x - bodyW * 0.32f, feet.y - unit * 2.2f), Size(legW, unit * 2f), CornerRadius(legW / 2))
    drawRoundRect(legColor, Offset(feet.x + bodyW * 0.32f - legW, feet.y - unit * 2.2f), Size(legW, unit * 2f), CornerRadius(legW / 2))
    // Cuerpo (camiseta)
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(lerp(color, Color.White, 0.25f), color),
            startY = bodyTop, endY = bodyTop + bodyH,
        ),
        topLeft = Offset(feet.x - bodyW / 2, bodyTop),
        size = Size(bodyW, bodyH),
        cornerRadius = CornerRadius(bodyW * 0.4f),
        alpha = alpha,
    )
    // Cabeza
    drawCircle(WiiColors.Skin, headR, headC, alpha = alpha)
    drawCircle(Color(0x22000000), headR, headC, style = Stroke(unit * 0.15f), alpha = alpha)
    // Pelo
    val hair = Path().apply {
        moveTo(headC.x - headR * 1.02f, headC.y + headR * 0.05f)
        cubicTo(
            headC.x - headR * 1.1f, headC.y - headR * 1.35f,
            headC.x + headR * 1.1f, headC.y - headR * 1.35f,
            headC.x + headR * 1.02f, headC.y + headR * 0.05f,
        )
        cubicTo(
            headC.x + headR * 0.6f, headC.y - headR * (0.35f + 0.1f * (seed % 3)),
            headC.x - headR * 0.4f, headC.y - headR * 0.55f,
            headC.x - headR * 1.02f, headC.y + headR * 0.05f,
        )
        close()
    }
    drawPath(hair, HairColors[seed % HairColors.size], alpha = alpha)
    // Ojos
    val eyeY = headC.y + headR * 0.1f
    val eyeDx = headR * 0.38f
    val eyeColor = Color(0xFF2B2B2B)
    if (mood == MiiMood.HAPPY) {
        for (s in listOf(-1, 1)) {
            drawArc(
                eyeColor, 200f, 140f, false,
                topLeft = Offset(headC.x + s * eyeDx - unit * 0.45f, eyeY - unit * 0.25f),
                size = Size(unit * 0.9f, unit * 0.7f),
                style = Stroke(unit * 0.22f), alpha = alpha,
            )
        }
    } else {
        for (s in listOf(-1, 1)) {
            drawOval(
                eyeColor,
                topLeft = Offset(headC.x + s * eyeDx - unit * 0.22f, eyeY - unit * 0.38f),
                size = Size(unit * 0.44f, unit * 0.76f), alpha = alpha,
            )
        }
    }
    // Boca
    val mouthW = headR * 0.7f
    val mouthTop = headC.y + headR * 0.42f
    when (mood) {
        MiiMood.SAD -> drawArc(
            eyeColor, 200f, 140f, false,
            topLeft = Offset(headC.x - mouthW / 2, mouthTop + unit * 0.1f),
            size = Size(mouthW, unit * 0.9f),
            style = Stroke(unit * 0.2f), alpha = alpha,
        )
        MiiMood.HAPPY -> drawArc(
            Color(0xFFD9534F), 0f, 180f, true,
            topLeft = Offset(headC.x - mouthW / 2, mouthTop - unit * 0.4f),
            size = Size(mouthW, unit * 1.1f), alpha = alpha,
        )
        MiiMood.NORMAL -> drawArc(
            eyeColor, 20f, 140f, false,
            topLeft = Offset(headC.x - mouthW / 2, mouthTop - unit * 0.5f),
            size = Size(mouthW, unit * 0.8f),
            style = Stroke(unit * 0.2f), alpha = alpha,
        )
    }
    // Mejillas
    if (mood == MiiMood.HAPPY) {
        for (s in listOf(-1, 1)) {
            drawCircle(Color(0x55FF7B7B), unit * 0.4f, Offset(headC.x + s * headR * 0.62f, eyeY + unit * 0.6f), alpha = alpha)
        }
    }
}
