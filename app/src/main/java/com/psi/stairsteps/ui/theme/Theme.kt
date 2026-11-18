package com.psi.stairsteps.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.psi.stairsteps.R

/** Paleta inspirada en el menú de Wii (blancos, grises suaves y azul cian). */
object WiiColors {
    val Background = Color(0xFFF7F9FA)
    val Stripe = Color(0xFFECF1F4)
    val Panel = Color(0xFFFFFFFF)
    val PanelEdge = Color(0xFFD9E2E8)
    val Cyan = Color(0xFF34BEED)
    val CyanLight = Color(0xFF8FDDF7)
    val CyanDark = Color(0xFF1597C9)
    val Text = Color(0xFF4A4F55)
    val TextSoft = Color(0xFF8A939B)
    val Footer = Color(0xFFDCE2E6)
    val Gold = Color(0xFFFFC92E)
    val Danger = Color(0xFFE5484D)
    val Skin = Color(0xFFFFDDB8)

    /** Colores de jugador al estilo Wii Party: azul, rojo, verde y amarillo. */
    val Players = listOf(
        Color(0xFF2F8FEF),
        Color(0xFFEF4A4A),
        Color(0xFF3CC45A),
        Color(0xFFF5B90F),
    )

    fun player(index: Int): Color = Players[index % Players.size]
}

val WiiFont = FontFamily(
    Font(R.font.mplus_rounded_medium, FontWeight.Medium),
    Font(R.font.mplus_rounded_bold, FontWeight.Bold),
    Font(R.font.mplus_rounded_extrabold, FontWeight.ExtraBold),
)

private val base = TextStyle(fontFamily = WiiFont, color = WiiColors.Text)

private val WiiTypography = Typography(
    displayLarge = base.copy(fontWeight = FontWeight.ExtraBold, fontSize = 48.sp, letterSpacing = (-1).sp),
    headlineLarge = base.copy(fontWeight = FontWeight.ExtraBold, fontSize = 32.sp),
    headlineMedium = base.copy(fontWeight = FontWeight.ExtraBold, fontSize = 26.sp),
    titleLarge = base.copy(fontWeight = FontWeight.Bold, fontSize = 22.sp),
    titleMedium = base.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp),
    bodyLarge = base.copy(fontWeight = FontWeight.Medium, fontSize = 16.sp),
    bodyMedium = base.copy(fontWeight = FontWeight.Medium, fontSize = 14.sp),
    bodySmall = base.copy(fontWeight = FontWeight.Medium, fontSize = 12.sp, color = WiiColors.TextSoft),
    labelLarge = base.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp),
    labelMedium = base.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
)

@Composable
fun StairStepsTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = WiiColors.Cyan,
            onPrimary = Color.White,
            background = WiiColors.Background,
            surface = WiiColors.Panel,
            onBackground = WiiColors.Text,
            onSurface = WiiColors.Text,
        ),
        typography = WiiTypography,
        content = content,
    )
}
