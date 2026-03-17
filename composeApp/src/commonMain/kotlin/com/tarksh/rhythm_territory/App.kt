package com.tarksh.rhythm_territory

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel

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

    MaterialTheme {
        when (screen) {
            AppScreen.Home        -> HomeScreenStub(vm)
            AppScreen.Gameplay    -> GameplayScreenStub(vm)
            AppScreen.Results     -> ResultsScreenStub(vm)
            AppScreen.Calibration -> CalibrationScreenStub(vm)
            AppScreen.DailyGate   -> DailyGateScreenStub(vm)
        }
    }
}

// ===== Placeholder composables (replaced in T014-T020) =====

@Composable
private fun HomeScreenStub(vm: GameViewModel) {
    Text("Home")
}

@Composable
private fun GameplayScreenStub(vm: GameViewModel) {
    Text("Gameplay")
}

@Composable
private fun ResultsScreenStub(vm: GameViewModel) {
    Text("Results")
}

@Composable
private fun CalibrationScreenStub(vm: GameViewModel) {
    Text("Calibration")
}

@Composable
private fun DailyGateScreenStub(vm: GameViewModel) {
    Text("DailyGate")
}
