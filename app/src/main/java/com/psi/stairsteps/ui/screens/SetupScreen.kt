package com.psi.stairsteps.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.psi.stairsteps.ui.SlotConfig
import com.psi.stairsteps.ui.Speed
import com.psi.stairsteps.ui.components.MiiAvatar
import com.psi.stairsteps.ui.components.PlayerTag
import com.psi.stairsteps.ui.components.WiiBackground
import com.psi.stairsteps.ui.components.WiiButton
import com.psi.stairsteps.ui.components.WiiPanel
import com.psi.stairsteps.ui.theme.WiiColors

@Composable
fun SetupScreen(
    slots: List<SlotConfig>,
    speed: Speed,
    typeLabel: (String?) -> String,
    typeDescription: (String?) -> String,
    onRename: (Int, String) -> Unit,
    onCycleType: (Int, Int) -> Unit,
    onCycleSpeed: () -> Unit,
    onBack: () -> Unit,
    onPlay: () -> Unit,
) {
    WiiBackground {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(16.dp))
            Text("¿Quién juega?", style = MaterialTheme.typography.headlineLarge)
            Text(
                "Toca las flechas para cambiar entre humano y agentes.",
                style = MaterialTheme.typography.bodyMedium,
                color = WiiColors.TextSoft,
            )
            Spacer(Modifier.height(12.dp))
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                slots.forEachIndexed { i, slot ->
                    SlotCard(
                        index = i,
                        slot = slot,
                        typeLabel = typeLabel(slot.agentTypeId),
                        typeDescription = typeDescription(slot.agentTypeId),
                        onRename = { onRename(i, it) },
                        onCycle = { onCycleType(i, it) },
                    )
                }
                Spacer(Modifier.height(4.dp))
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                WiiButton("Atrás", onBack, Modifier.weight(1f))
                WiiButton("Velocidad: ${speed.label}", onCycleSpeed, Modifier.weight(1.6f))
            }
            Spacer(Modifier.height(12.dp))
            WiiButton("¡A jugar!", onPlay, Modifier.fillMaxWidth(), primary = true, height = 64.dp)
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SlotCard(
    index: Int,
    slot: SlotConfig,
    typeLabel: String,
    typeDescription: String,
    onRename: (String) -> Unit,
    onCycle: (Int) -> Unit,
) {
    val color = WiiColors.player(index)
    WiiPanel(Modifier.fillMaxWidth(), borderColor = lerp(color, Color.White, 0.55f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(Color.White, lerp(color, Color.White, 0.8f))))
                    .border(3.dp, color, CircleShape),
                contentAlignment = Alignment.BottomCenter,
            ) {
                MiiAvatar(color, index, Modifier.size(44.dp, 54.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PlayerTag("P${index + 1}", color)
                    Spacer(Modifier.width(8.dp))
                    BasicTextField(
                        value = slot.name,
                        onValueChange = onRename,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.titleMedium.copy(color = WiiColors.Text),
                        cursorBrush = SolidColor(WiiColors.Cyan),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFF1F5F7))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ArrowButton("◀", color) { onCycle(-1) }
                    Text(
                        typeLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (slot.isHuman) color else WiiColors.Text,
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                    ArrowButton("▶", color) { onCycle(1) }
                }
                Text(typeDescription, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

@Composable
private fun ArrowButton(symbol: String, color: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFDDE4E9))))
            .border(2.dp, lerp(color, Color.White, 0.3f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(symbol, style = MaterialTheme.typography.labelMedium, color = color)
    }
}
