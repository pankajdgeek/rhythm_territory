package com.tarksh.rhythm_territory

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tarksh.rhythm_territory.theme.RhythmTheme
import com.tarksh.rhythm_territory.ui.screens.CalibrationScreen
import com.tarksh.rhythm_territory.ui.screens.DailyGateScreen
import com.tarksh.rhythm_territory.ui.screens.GameplayScreen
import com.tarksh.rhythm_territory.ui.screens.HomeScreen
import com.tarksh.rhythm_territory.ui.screens.ResultsScreen

// ===== Screen transitions (X-05) =====

/**
 * Returns the [ContentTransform] for the given screen navigation pair.
 *
 * - Home → Gameplay: fade (entering the arena feel)
 * - Gameplay → Results: slide left (forward progression)
 * - Results → Home: slide right + fade (returning to map)
 * - Home → Calibration: slide up (entering a settings overlay)
 * - Calibration → Home: slide down (dismissing overlay)
 * - All other transitions: crossfade
 */
private fun screenTransition(from: AppScreen, to: AppScreen): ContentTransform {
    val durationMs = 300
    return when {
        // Home → Gameplay: fade in/out
        from == AppScreen.Home && to == AppScreen.Gameplay ->
            fadeIn(animationSpec = tween(durationMs)) togetherWith
            fadeOut(animationSpec = tween(durationMs))

        // Gameplay → Results: slide left (new screen enters from right, old exits left)
        from == AppScreen.Gameplay && to == AppScreen.Results ->
            slideInHorizontally(animationSpec = tween(durationMs)) { it } togetherWith
            slideOutHorizontally(animationSpec = tween(durationMs)) { -it }

        // Results → Home: slide right + fade (back to map)
        from == AppScreen.Results && to == AppScreen.Home ->
            (slideInHorizontally(animationSpec = tween(durationMs)) { -it } +
             fadeIn(animationSpec = tween(durationMs))) togetherWith
            (slideOutHorizontally(animationSpec = tween(durationMs)) { it } +
             fadeOut(animationSpec = tween(durationMs)))

        // Home → Calibration: slide up
        from == AppScreen.Home && to == AppScreen.Calibration ->
            slideInVertically(animationSpec = tween(durationMs)) { it } togetherWith
            slideOutVertically(animationSpec = tween(durationMs)) { -it }

        // Calibration → Home: slide down
        from == AppScreen.Calibration && to == AppScreen.Home ->
            slideInVertically(animationSpec = tween(durationMs)) { -it } togetherWith
            slideOutVertically(animationSpec = tween(durationMs)) { it }

        // Default: crossfade
        else ->
            fadeIn(animationSpec = tween(durationMs)) togetherWith
            fadeOut(animationSpec = tween(durationMs))
    }
}

// ===== Screen enum =====

enum class AppScreen {
    Home,
    Gameplay,
    Results,
    Calibration,
    DailyGate
}

// ===== Root composable =====

@Composable
fun App(
    stateStoreFactory: () -> Any,
    audioEngineFactory: () -> Any
) {
    @Suppress("UNCHECKED_CAST")
    val vm: GameViewModel = viewModel {
        val stateStore = com.tarksh.rhythm_territory.persistence.StateStore(stateStoreFactory())
        val audioEngine = com.tarksh.rhythm_territory.audio.RhythmAudioEngine(audioEngineFactory())
        GameViewModel(stateStore, audioEngine)
    }

    DisposableEffect(Unit) {
        onDispose { vm.saveState() }
    }

    val screen by vm.currentScreen.collectAsState()
    val appState by vm.appState.collectAsState()

    RhythmTheme(playerHue = appState.playerHue) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0A0E1A))
                .padding(WindowInsets.systemBars.asPaddingValues())
        ) {
            // X-05: Screen transitions — slide/fade between screens
            AnimatedContent(
                targetState = screen,
                transitionSpec = {
                    screenTransition(initialState, targetState)
                },
                label = "screen-transition"
            ) { targetScreen ->
                when (targetScreen) {
                    AppScreen.Home        -> HomeScreen(viewModel = vm)
                    AppScreen.Gameplay    -> GameplayScreen(viewModel = vm)
                    AppScreen.Results     -> ResultsScreen(viewModel = vm)
                    AppScreen.Calibration -> CalibrationScreen(audioEngine = vm.audioEngine, viewModel = vm)
                    AppScreen.DailyGate   -> DailyGateScreen(viewModel = vm)
                }
            }
        }
    }
}
