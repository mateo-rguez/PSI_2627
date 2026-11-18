package com.psi.stairsteps

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.psi.stairsteps.ui.GameViewModel
import com.psi.stairsteps.ui.Screen
import com.psi.stairsteps.ui.screens.GameScreen
import com.psi.stairsteps.ui.screens.SetupScreen
import com.psi.stairsteps.ui.screens.TitleScreen
import com.psi.stairsteps.ui.theme.StairStepsTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            StairStepsTheme {
                StairStepsApp()
            }
        }
    }
}

@Composable
fun StairStepsApp(vm: GameViewModel = viewModel()) {
    val screen by vm.screen.collectAsStateWithLifecycle()
    val slots by vm.slots.collectAsStateWithLifecycle()
    val speed by vm.speed.collectAsStateWithLifecycle()
    val game by vm.game.collectAsStateWithLifecycle()

    BackHandler(enabled = screen != Screen.TITLE) {
        vm.goTo(if (screen == Screen.GAME) Screen.SETUP else Screen.TITLE)
    }

    AnimatedContent(screen, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "screen") { current ->
        when (current) {
            Screen.TITLE -> TitleScreen(onStart = { vm.goTo(Screen.SETUP) })
            Screen.SETUP -> SetupScreen(
                slots = slots,
                speed = speed,
                typeLabel = vm::typeLabel,
                typeDescription = vm::typeDescription,
                onRename = vm::renameSlot,
                onCycleType = vm::cycleSlotType,
                onCycleSpeed = vm::cycleSpeed,
                onBack = { vm.goTo(Screen.TITLE) },
                onPlay = vm::startMatch,
            )
            Screen.GAME -> game?.let { ui ->
                GameScreen(
                    ui = ui,
                    onChoice = vm::submitChoice,
                    onHandoff = vm::confirmHandoff,
                    onCycleSpeed = vm::cycleSpeed,
                    onRematch = vm::startMatch,
                    onMenu = { vm.goTo(Screen.SETUP) },
                )
            }
        }
    }
}
